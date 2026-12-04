package com.aytekaksu.ticketflow.exception;

import com.aytekaksu.ticketflow.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    @RestController
    static class Boom {
        @GetMapping("/forbidden") void f() { throw new ForbiddenException(); }
        @GetMapping("/denied") void d() { throw new AccessDeniedException("x"); }
        @GetMapping("/notfound") void n() { throw new ResourceNotFoundException("yok"); }
        @GetMapping("/rule") void r() { throw new BusinessRuleViolationException("kural"); }
        @GetMapping("/db") void db() { throw new DataIntegrityViolationException("ERROR: null value in column \"title\" violates not-null constraint"); }
        @GetMapping("/crash") void c() { throw new IllegalStateException("internal secret stack detail"); }
        @GetMapping("/num/{id}") void num(@PathVariable Long id) {}
        record Body(Integer n) {}
        @PostMapping("/json") void json(@RequestBody Body b) {}
    }

    MockMvc mvc;

    @BeforeEach void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new Boom()).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test void forbiddenIs403() throws Exception {
        mvc.perform(get("/forbidden")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ITSM_SEC_4003"))
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test void accessDeniedIs403() throws Exception {
        mvc.perform(get("/denied")).andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ITSM_SEC_4003"));
    }

    @Test void notFoundIs404() throws Exception {
        mvc.perform(get("/notfound")).andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("ITSM_DB_1004"));
    }

    @Test void businessRuleIs409() throws Exception {
        mvc.perform(get("/rule")).andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("ITSM_BIZ_2001"));
    }

    @Test void dbErrorHidesSql() throws Exception {
        mvc.perform(get("/db")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ITSM_DB_1001"))
                .andExpect(content().string(not(containsString("constraint"))));
    }

    @Test void unexpectedErrorIsGeneric500() throws Exception {
        mvc.perform(get("/crash")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("ITSM_SYS_5000"))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test void badPathParamIs400() throws Exception {
        mvc.perform(get("/num/abc")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("ITSM_VAL_1002"));
    }

    @Test void malformedJsonIs400() throws Exception {
        mvc.perform(post("/json").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("ITSM_VAL_1002"));
    }
}
