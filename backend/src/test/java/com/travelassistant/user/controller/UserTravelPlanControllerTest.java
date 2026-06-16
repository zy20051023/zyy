package com.travelassistant.user.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.service.ai.AiTravelPlannerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserTravelPlanControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiTravelPlannerService aiTravelPlannerService;

    @BeforeEach
    void useAiPlanStub() {
        when(aiTravelPlannerService.generate(any(), any())).thenReturn(aiPlan());
    }

    @Test
    void loggedInUserCanSaveListAndFavoriteGeneratedPlan() throws Exception {
        String token = registerAndReturnToken();
        String planJson = generatePlanJson();

        String saveResponse = mockMvc.perform(post("/api/user/travel-plans")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(planJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("成都2日智能旅行计划"))
                .andExpect(jsonPath("$.city").value("成都"))
                .andExpect(jsonPath("$.days").value(2))
                .andExpect(jsonPath("$.favorite").value(false))
                .andExpect(jsonPath("$.plan.title").value("成都2日智能旅行计划"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long savedId = objectMapper.readTree(saveResponse).get("id").asLong();

        mockMvc.perform(get("/api/user/travel-plans")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(savedId))
                .andExpect(jsonPath("$[0].title").value("成都2日智能旅行计划"));

        mockMvc.perform(patch("/api/user/travel-plans/" + savedId + "/favorite")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(true));

        mockMvc.perform(get("/api/user/travel-plans/" + savedId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorite").value(true))
                .andExpect(jsonPath("$.plan.city").value("成都"));
    }

    @Test
    void savePlanRejectsMissingToken() throws Exception {
        mockMvc.perform(post("/api/user/travel-plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(generatePlanJson()))
                .andExpect(status().isUnauthorized());
    }

    private String registerAndReturnToken() throws Exception {
        String username = "plan_user_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String response = mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"pass123456\",\"displayName\":\"行程用户\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    private String generatePlanJson() throws Exception {
        String response = mockMvc.perform(post("/api/travel-plans/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"destinationCity\":\"成都\","
                                + "\"days\":2,"
                                + "\"peopleCount\":2,"
                                + "\"peopleType\":\"情侣\","
                                + "\"budget\":2500,"
                                + "\"arrivalTransport\":\"高铁\","
                                + "\"cityTransport\":\"地铁公交\","
                                + "\"travelStyle\":\"慢节奏\","
                                + "\"scenicPreferences\":[\"历史文化\",\"美食\"],"
                                + "\"foodPreference\":\"本地特色\","
                                + "\"hotelPreference\":\"舒适型\","
                                + "\"specialNeeds\":\"想轻松一点\","
                                + "\"startDate\":\"2026-07-01\""
                                + "}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        JsonNode plan = objectMapper.readTree(response);
        return objectMapper.writeValueAsString(plan);
    }

    private TravelPlanDto aiPlan() {
        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle("成都2日智能旅行计划");
        plan.setCity("成都");
        plan.setDays(2);
        plan.setOverview("AI 已基于成都真实候选地点生成慢节奏行程。");
        plan.setUnderstoodNeeds(List.of("想轻松一点"));
        plan.setPlanningStrategy("慢节奏情侣路线");
        plan.setTips(new java.util.ArrayList<>(List.of("提前预约热门景点。")));
        return plan;
    }
}
