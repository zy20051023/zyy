package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.LlmPlanTextDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiCompatibleLlmClientTest {
    @Test
    void polishPlanPostsChatCompletionAndParsesJsonContent() {
        ExternalInfoProperties properties = properties();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        OpenAiCompatibleLlmClient client = new OpenAiCompatibleLlmClient(properties, restTemplate);

        server.expect(requestTo("https://llm.test/v1/chat/completions"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.model").value("travel-model"))
                .andExpect(jsonPath("$.max_tokens").value(600))
                .andExpect(jsonPath("$.messages[1].content").value(org.hamcrest.Matchers.containsString("成都")))
                .andRespond(withSuccess(chatCompletion(contentJson()), MediaType.APPLICATION_JSON));

        LlmPlanTextDto text = client.polishPlan(request(), plan());

        assertEquals("openai-compatible", text.getProvider());
        assertEquals("这是一份更自然的成都三日慢节奏行程说明。", text.getOverview());
        assertEquals(List.of("提前预约热门景点。", "每天保留午后休息时间。"), text.getTips());
        assertFalse(text.isFallback());
        server.verify();
    }

    @Test
    void polishPlanRejectsMalformedResponse() {
        ExternalInfoProperties properties = properties();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        OpenAiCompatibleLlmClient client = new OpenAiCompatibleLlmClient(properties, restTemplate);

        server.expect(requestTo("https://llm.test/v1/chat/completions"))
                .andRespond(withSuccess("{\"choices\":[]}", MediaType.APPLICATION_JSON));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> client.polishPlan(request(), plan()));

        assertTrue(ex.getMessage().contains("大模型服务返回异常"));
        server.verify();
    }

    private ExternalInfoProperties properties() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmProvider("openai-compatible");
        properties.setLlmApiKey("test-key");
        properties.setLlmEndpoint("https://llm.test/v1/chat/completions");
        properties.setLlmModel("travel-model");
        properties.setLlmMaxTokens(600);
        return properties;
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setDays(3);
        request.setPeopleCount(2);
        request.setPeopleType("情侣");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setTravelStyle("慢节奏");
        request.setScenicPreferences(List.of("历史文化", "美食"));
        request.setFoodPreference("本地特色");
        request.setHotelPreference("舒适型");
        request.setSpecialNeeds("不想走太多路");
        return request;
    }

    private TravelPlanDto plan() {
        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle("成都3日智能旅行计划");
        plan.setCity("成都");
        plan.setDays(3);
        plan.setOverview("规则生成概览");
        plan.setTips(List.of("规则提示"));
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName("宽窄巷子");
        TravelPlanDto.HotelRecommendation hotel = new TravelPlanDto.HotelRecommendation();
        hotel.setName("春熙路舒适酒店");
        TravelPlanDto.FoodRecommendation food = new TravelPlanDto.FoodRecommendation();
        food.setName("担担面");
        plan.setScenicSpots(List.of(spot));
        plan.setHotels(List.of(hotel));
        plan.setFoods(List.of(food));
        return plan;
    }

    private String contentJson() {
        return "{"
                + "\\\"overview\\\":\\\"这是一份更自然的成都三日慢节奏行程说明。\\\","
                + "\\\"tips\\\":[\\\"提前预约热门景点。\\\",\\\"每天保留午后休息时间。\\\"]"
                + "}";
    }

    private String chatCompletion(String content) {
        return "{"
                + "\"choices\":[{\"message\":{\"content\":\"" + content + "\"}}]"
                + "}";
    }
}
