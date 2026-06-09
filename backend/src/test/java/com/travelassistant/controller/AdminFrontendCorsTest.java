package com.travelassistant.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminFrontendCorsTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void adminFrontendCanPreflightAdminLogin() throws Exception {
        expectAdminOriginAllowed("/api/auth/login", "POST");
    }

    @Test
    void adminFrontendCanPreflightLightAdminManagementEndpoints() throws Exception {
        expectAdminOriginAllowed("/api/admin/external-api-configs", "GET");
        expectAdminOriginAllowed("/api/admin/users", "GET");
        expectAdminOriginAllowed("/api/admin/audit-logs", "GET");
    }

    private void expectAdminOriginAllowed(String path, String method) throws Exception {
        mockMvc.perform(options(path)
                        .header("Origin", "http://127.0.0.1:5174")
                        .header("Access-Control-Request-Method", method))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5174"));
    }
}
