package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.LlmPlanTextDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class LlmClientFactoryTest {
    @Test
    void mockLlmClientReturnsCandidateBasedTextWithoutLocalModeCopy() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        MockLlmClient client = new MockLlmClient(properties);

        LlmPlanTextDto text = client.polishPlan(request(), plan());

        assertEquals("deepseek", text.getProvider());
        assertTrue(text.getOverview().contains("成都"));
        assertTrue(text.getOverview().contains("候选资源"));
        assertFalse(text.getOverview().contains("本地演示"));
        assertFalse(text.getOverview().contains("Local mock"));
        assertFalse(text.getTips().isEmpty());
        assertTrue(text.getTips().stream().anyMatch(tip -> tip.contains("实时查询")));
        assertFalse(text.getTips().stream().anyMatch(tip -> tip.contains("本地演示")));
        assertTrue(text.isFallback());
    }

    @Test
    void factoryUsesMockClientByDefault() {
        ExternalInfoProperties properties = new ExternalInfoProperties();

        LlmClient client = new LlmClientFactory(properties, mock(ExternalApiRuntimeService.class)).llmClient();

        ManagedLlmClient managed = assertInstanceOf(ManagedLlmClient.class, client);
        assertInstanceOf(MockLlmClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesMockClientWhenCompatibleKeyIsBlank() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmProvider("openai-compatible");
        properties.setLlmApiKey("");

        LlmClient client = new LlmClientFactory(properties, mock(ExternalApiRuntimeService.class)).llmClient();

        ManagedLlmClient managed = assertInstanceOf(ManagedLlmClient.class, client);
        assertInstanceOf(MockLlmClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesOpenAiCompatibleClientWhenProviderAndKeyAreConfigured() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmProvider("openai-compatible");
        properties.setLlmApiKey("test-key");

        LlmClient client = new LlmClientFactory(properties, mock(ExternalApiRuntimeService.class)).llmClient();

        ManagedLlmClient managed = assertInstanceOf(ManagedLlmClient.class, client);
        assertInstanceOf(OpenAiCompatibleLlmClient.class, managed.getFallback());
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
        return request;
    }

    private TravelPlanDto plan() {
        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle("成都3日智能旅行计划");
        plan.setCity("成都");
        plan.setDays(3);
        plan.setOverview("规则生成概览");
        plan.setTips(List.of("规则提示"));
        return plan;
    }
}
