package com.travelassistant.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminScenicSpotControllerTest {
    private static final String ADMIN_TOKEN = "test-admin-token";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void removedDataManagementEndpointsReturnNotFound() throws Exception {
        mockMvc.perform(get("/api/admin/scenic-spots")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/hotels")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/foods")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminEndpointRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/admin/scenic-spots"))
                .andExpect(status().isUnauthorized());
    }
}
