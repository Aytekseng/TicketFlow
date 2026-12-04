package com.aytekaksu.ticketflow.support;

import com.aytekaksu.ticketflow.entity.Ticket;
import com.aytekaksu.ticketflow.entity.User;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;

public final class Fixtures {
    private Fixtures() {}

    public static User user(long id, User.Role role) {
        return User.builder().id(id).keycloakId("kc-" + id).username("u" + id)
                .fullName("User " + id).email("u" + id + "@test.local").role(role).build();
    }

    public static Ticket ticket(String uuid, User owner, Ticket.Status status, User assignee) {
        return Ticket.builder().id(1L).uuid(uuid).title("t").description("d")
                .priority(Ticket.Priority.HIGH).status(status).createdBy(owner).assignedTo(assignee)
                .worklogs(new ArrayList<>()).build();
    }

    /** Simulates a request whose Keycloak JWT carries the given realm roles. */
    public static void loginWithRoles(String sub, String... roles) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").subject(sub)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        var authorities = Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, authorities));
    }

    public static void logout() { SecurityContextHolder.clearContext(); }
}
