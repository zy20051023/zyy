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
class AdminSurfaceScopeTest {
    private static final String ADMIN_TOKEN = "test-admin-token";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void cancelledAdminModulesReturnNotFound() throws Exception {
        assertAdminPathNotFound("/api/admin/scenic-spots");
        assertAdminPathNotFound("/api/admin/hotels");
        assertAdminPathNotFound("/api/admin/foods");
        assertAdminPathNotFound("/api/admin/knowledge-documents");
        assertAdminPathNotFound("/api/admin/knowledge-chunks");
        assertAdminPathNotFound("/api/admin/ai-retrieval-configs");
    }

    private void assertAdminPathNotFound(String path) throws Exception {
        mockMvc.perform(get(path)
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isNotFound());
    }
}
