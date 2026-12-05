package com.aytekaksu.ticketflow.controller;

import com.aytekaksu.ticketflow.config.JwtRoleConverterConfig;
import com.aytekaksu.ticketflow.config.SecurityConfig;
import com.aytekaksu.ticketflow.service.CommentService;
import com.aytekaksu.ticketflow.service.ProductService;
import com.aytekaksu.ticketflow.service.ReportService;
import com.aytekaksu.ticketflow.search.TicketSearchService;
import com.aytekaksu.ticketflow.service.TicketService;
import com.aytekaksu.ticketflow.service.UserService;
import com.aytekaksu.ticketflow.service.WorklogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Arrays;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks the @PreAuthorize rules through the real security chain: the bearer token is decoded,
 * Keycloak's realm_access roles are mapped by JwtRoleConverterConfig and the method security decides.
 * Services are mocked; only who may call which endpoint is tested here.
 */
@WebMvcTest(controllers = {TicketController.class, ReportController.class, ProductController.class, UserController.class})
@Import({SecurityConfig.class, JwtRoleConverterConfig.class})
class EndpointSecurityTest {

    @Autowired private MockMvc mvc;

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private TicketService ticketService;
    @MockitoBean private CommentService commentService;
    @MockitoBean private WorklogService worklogService;
    @MockitoBean private ReportService reportService;
    @MockitoBean private ProductService productService;
    @MockitoBean private UserService userService;
    @MockitoBean private TicketSearchService ticketSearchService;

    /** The test token is just the realm roles joined with "+", e.g. "ITSM_AGENT+ITSM_MANAGER" (commas are not valid in a bearer token). */
    @BeforeEach
    void decodeTokenAsRoles() {
        when(jwtDecoder.decode(anyString())).thenAnswer(inv -> {
            String token = inv.getArgument(0);
            if (token.equals("broken")) throw new BadJwtException("invalid token");
            return Jwt.withTokenValue(token).header("alg", "none").subject("sub-" + token)
                    .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300))
                    .claim("realm_access", Map.of("roles", Arrays.asList(token.split("\\+"))))
                    .build();
        });
    }

    @Test
    void requestWithoutToken_isUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/tickets")).andExpect(status().isUnauthorized());
    }

    @Test
    void searchWithoutToken_isUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/tickets/search").param("q", "printer")).andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithInvalidToken_isUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/tickets").header("Authorization", "Bearer broken"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenWithoutAnyItsmRole_isForbidden() throws Exception {
        mvc.perform(get("/api/v1/tickets").header("Authorization", "Bearer offline_access"))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} {1} as {2} -> {3}")
    @CsvSource({
            // reports: management only
            "GET, /api/v1/reports/summary,               ITSM_USER,    403",
            "GET, /api/v1/reports/summary,               ITSM_AGENT,   403",
            "GET, /api/v1/reports/summary,               ITSM_MANAGER, 200",
            "GET, /api/v1/reports/summary,               ITSM_ADMIN,   200",
            // claiming from the pool: agents only
            "PUT, /api/v1/tickets/t-1/claim,             ITSM_AGENT,   200",
            "PUT, /api/v1/tickets/t-1/claim,             ITSM_USER,    403",
            "PUT, /api/v1/tickets/t-1/claim,             ITSM_MANAGER, 403",
            "PUT, /api/v1/tickets/t-1/claim,             ITSM_AGENT+ITSM_MANAGER, 200",
            // assigning: managers only
            "PUT, /api/v1/tickets/t-1/assign/7,          ITSM_MANAGER, 200",
            "PUT, /api/v1/tickets/t-1/assign/7,          ITSM_AGENT,   403",
            "PUT, /api/v1/tickets/t-1/assign/7,          ITSM_USER,    403",
            // worklogs are internal: hidden from customers
            "GET, /api/v1/tickets/t-1/worklogs,          ITSM_USER,    403",
            "GET, /api/v1/tickets/t-1/worklogs,          ITSM_AGENT,   200",
            // every role can see tickets
            "GET, /api/v1/tickets,                       ITSM_USER,    200",
            // search: every ITSM role (results are filtered per user in the service)
            "GET, /api/v1/tickets/search?q=printer,      ITSM_USER,    200",
            "GET, /api/v1/tickets/search?q=printer,      ITSM_AGENT,   200",
            "GET, /api/v1/tickets/search?q=printer,      offline_access, 403",
            // product changes: admin only
            "DELETE, /api/v1/products/delete/1,          ITSM_ADMIN,   204",
            "DELETE, /api/v1/products/delete/1,          ITSM_MANAGER, 403",
            "DELETE, /api/v1/products/delete/1,          ITSM_USER,    403",
            // user list: management only
            "GET, /api/v1/users,                         ITSM_MANAGER, 200",
            "GET, /api/v1/users,                         ITSM_USER,    403",
    })
    void endpointRoleRules(String method, String path, String roles, int expectedStatus) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path).header("Authorization", "Bearer " + roles))
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest(name = "availability as {0} -> {1}")
    @CsvSource({"ITSM_AGENT, 200", "ITSM_MANAGER, 403", "ITSM_USER, 403"})
    void onlyAgentsCanChangeTheirAvailability(String role, int expectedStatus) throws Exception {
        mvc.perform(request(HttpMethod.PUT, "/api/v1/users/me/availability")
                        .header("Authorization", "Bearer " + role)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"available\":false}"))
                .andExpect(status().is(expectedStatus));
    }
}
