package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.dto.LlmPlanTextDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class ManagedLlmClientTest {
    @Autowired
    private ExternalApiConfigRepository configRepository;

    @Autowired
    private ExternalApiEndpointRepository endpointRepository;

    @BeforeEach
    void cleanExternalApiConfig() {
        endpointRepository.deleteAll();
        configRepository.deleteAll();
    }

    @Test
    void usesConfiguredGenericLlmEndpointWithBearerTokenAndBodyTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ManagedLlmClient client = new ManagedLlmClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate),
                new FallbackLlmClient());
        createLlmConfig();

        server.expect(requestTo("https://generic-llm.test/chat"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer llm-key"))
                .andExpect(jsonPath("$.model").value("travel-model"))
                .andExpect(jsonPath("$.max_tokens").value("600"))
                .andExpect(jsonPath("$.prompt").value(org.hamcrest.Matchers.containsString("Chengdu")))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"" + contentJson() + "\"}}]}",
                        MediaType.APPLICATION_JSON));

        LlmPlanTextDto text = client.polishPlan(request(), plan());

        assertEquals("generic-llm", text.getProvider());
        assertEquals("这是一份配置中心生成的行程概览。", text.getOverview());
        assertEquals(List.of("提前预约。", "保留休息时间。"), text.getTips());
        assertFalse(text.isFallback());
        server.verify();
    }

    @Test
    void fallsBackWhenNoConfiguredLlmEndpointExists() {
        ManagedLlmClient client = new ManagedLlmClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, new RestTemplate()),
                new FallbackLlmClient());

        LlmPlanTextDto text = client.polishPlan(request(), plan());

        assertEquals("fallback-llm", text.getProvider());
        assertTrue(text.isFallback());
    }

    private void createLlmConfig() {
        ExternalApiConfig config = new ExternalApiConfig();
        config.setAbilityType("llm");
        config.setProvider("generic-llm");
        config.setDisplayName("通用大模型");
        config.setEnabled(true);
        config.setPriority(1);
        ExternalApiConfig savedConfig = configRepository.save(config);

        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(savedConfig);
        endpoint.setEndpointType("chat-completions");
        endpoint.setUrl("https://generic-llm.test/chat");
        endpoint.setMethod("POST");
        endpoint.setAuthType("bearer-token");
        endpoint.setApiKey("llm-key");
        endpoint.setKeyParamName("key");
        endpoint.setRequestTemplate("{\"body\":{\"model\":\"travel-model\",\"max_tokens\":\"600\",\"prompt\":\"{{prompt}}\"}}");
        endpoint.setResponseMapping("{\"contentPath\":\"choices[0].message.content\"}");
        endpoint.setEnabled(true);
        endpointRepository.save(endpoint);
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("Chengdu");
        request.setDays(3);
        request.setPeopleCount(2);
        request.setPeopleType("friends");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setTravelStyle("slow");
        request.setScenicPreferences(List.of("history", "food"));
        request.setFoodPreference("local");
        request.setHotelPreference("comfortable");
        return request;
    }

    private TravelPlanDto plan() {
        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle("Chengdu plan");
        plan.setCity("Chengdu");
        plan.setDays(3);
        plan.setOverview("rule overview");
        plan.setTips(List.of("rule tip"));
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName("SpotA");
        plan.setScenicSpots(List.of(spot));
        plan.setHotels(List.of());
        plan.setFoods(List.of());
        return plan;
    }

    private String contentJson() {
        return "{\\\"overview\\\":\\\"这是一份配置中心生成的行程概览。\\\","
                + "\\\"tips\\\":[\\\"提前预约。\\\",\\\"保留休息时间。\\\"]}";
    }

    private static class FallbackLlmClient implements LlmClient {
        @Override
        public LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan) {
            return new LlmPlanTextDto("fallback-llm", "fallback llm", List.of("fallback"), true);
        }
    }
}
