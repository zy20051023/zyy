package com.travelassistant.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminAuditLogControllerTest {
    private static final String ADMIN_TOKEN = "test-admin-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void auditLogsIncludeAdminApiConfigCreateAndEnableOperations() throws Exception {
        Long configId = createConfig("audit-provider-save");
        mockMvc.perform(patch("/api/admin/external-api-configs/" + configId + "/enable")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .param("keyword", "audit")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].action", hasItem("external_api_config.create")))
                .andExpect(jsonPath("$.content[*].action", hasItem("external_api_config.enable")))
                .andExpect(jsonPath("$.content[*].targetType", hasItem("external_api_config")))
                .andExpect(jsonPath("$.content[*].targetId", hasItem(String.valueOf(configId))))
                .andExpect(jsonPath("$.content[*].operatorRole", everyItem(is("admin"))))
                .andExpect(jsonPath("$.content[*].createdAt", everyItem(notNullValue())));
    }

    @Test
    void auditLogsRejectMissingToken() throws Exception {
        mockMvc.perform(get("/api/admin/audit-logs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void auditLogsSupportKeywordActionTargetTypeAndPagination() throws Exception {
        Long configId = createConfig("audit-filter-api");

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .param("keyword", "audit-filter-api")
                        .param("action", "external_api_config.create")
                        .param("targetType", "external_api_config")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].action").value("external_api_config.create"))
                .andExpect(jsonPath("$.content[0].targetType").value("external_api_config"))
                .andExpect(jsonPath("$.content[0].targetId").value(String.valueOf(configId)))
                .andExpect(jsonPath("$.content[0].operatorRole").value("admin"))
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.totalElements").value(greaterThanOrEqualTo(1)));
    }

    private Long createConfig(String provider) throws Exception {
        String payload = "{"
                + "\"abilityType\":\"audit\","
                + "\"provider\":\"" + provider + "\","
                + "\"displayName\":\"" + provider + "\","
                + "\"enabled\":false,"
                + "\"priority\":10,"
                + "\"remark\":\"audit log test\""
                + "}";

        String response = mockMvc.perform(post("/api/admin/external-api-configs")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }
}
