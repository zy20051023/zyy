package com.travelassistant.user.controller;

import com.travelassistant.user.model.AppUser;
import com.travelassistant.user.model.UserTravelPlan;
import com.travelassistant.user.repository.AppUserRepository;
import com.travelassistant.user.repository.UserTravelPlanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserAdminControllerTest {
    private static final String ADMIN_TOKEN = "test-admin-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private UserTravelPlanRepository userTravelPlanRepository;

    @Test
    void adminCanListUsersWithoutSensitiveFields() throws Exception {
        AppUser user = saveUser("admin_list_user_");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(user.getId().intValue())))
                .andExpect(jsonPath("$[*].username", hasItem(user.getUsername())))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].token").doesNotExist());
    }

    @Test
    void adminCanViewUserDetailWithoutSensitiveFields() throws Exception {
        AppUser user = saveUser("admin_detail_user_");

        mockMvc.perform(get("/api/admin/users/" + user.getId())
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.username").value(user.getUsername()))
                .andExpect(jsonPath("$.displayName").value(user.getDisplayName()))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void adminCanListUserTravelPlans() throws Exception {
        AppUser user = saveUser("admin_plan_user_");
        UserTravelPlan plan = userTravelPlanRepository.save(new UserTravelPlan(
                user,
                "Chengdu admin plan",
                "Chengdu",
                3,
                "{\"title\":\"Chengdu admin plan\",\"city\":\"Chengdu\",\"days\":3}"
        ));

        mockMvc.perform(get("/api/admin/users/" + user.getId() + "/travel-plans")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(plan.getId()))
                .andExpect(jsonPath("$[0].title").value("Chengdu admin plan"))
                .andExpect(jsonPath("$[0].city").value("Chengdu"))
                .andExpect(jsonPath("$[0].days").value(3))
                .andExpect(jsonPath("$[0].plan.title").value("Chengdu admin plan"));
    }

    @Test
    void adminCanDisableAndEnableUser() throws Exception {
        AppUser user = saveUser("admin_status_user_");

        mockMvc.perform(patch("/api/admin/users/" + user.getId() + "/status")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist());

        mockMvc.perform(patch("/api/admin/users/" + user.getId() + "/status")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void adminUsersEndpointRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    private AppUser saveUser(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return appUserRepository.save(new AppUser(prefix + suffix, "pass123456", "Admin Test User", "token-" + suffix));
    }
}
