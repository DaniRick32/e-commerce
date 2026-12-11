package com.ecommerce.server.api;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProtectedApiTest extends ApiIntegrationTestSupport {

    @Test
    void currentUserIsReturnedForValidToken() throws Exception {
        mockMvc
                .perform(get("/api/users/me")
                        .header("Authorization", authorization()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("owner@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void productsRequireAuthentication() throws Exception {
        mockMvc
                .perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void brandsRequireAuthentication() throws Exception {
        mockMvc
                .perform(get("/api/brands"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void currentUserRejectsMissingToken() throws Exception {
        mockMvc
                .perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void currentUserRejectsMalformedToken() throws Exception {
        mockMvc
                .perform(get("/api/users/me")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }
}
