package com.travelassistant.external.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.dto.LlmPlanTextDto;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ManagedLlmClient implements LlmClient {
    private final ExternalApiRuntimeService runtimeService;
    private final LlmClient fallback;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ManagedLlmClient(ExternalApiRuntimeService runtimeService, LlmClient fallback) {
        this.runtimeService = runtimeService;
        this.fallback = fallback;
    }

    LlmClient getFallback() {
        return fallback;
    }

    @Override
    public String generateTravelPlan(TravelRequestDto request, String prompt) {
        if (runtimeService.findEndpoint("llm", "chat-completions").isEmpty()) {
            return fallback.generateTravelPlan(request, prompt);
        }
        try {
            ExternalApiInvocationResult result = runtimeService.invoke("llm", "chat-completions",
                    Map.of("prompt", prompt));
            return result.readMapping("contentPath")
                    .orElseThrow(() -> new IllegalStateException("大模型服务返回异常：缺少内容"));
        } catch (RuntimeException ex) {
            return fallback.generateTravelPlan(request, prompt);
        }
    }

    @Override
    public LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan) {
        if (runtimeService.findEndpoint("llm", "chat-completions").isEmpty()) {
            return fallback.polishPlan(request, plan);
        }
        try {
            ExternalApiInvocationResult result = runtimeService.invoke("llm", "chat-completions",
                    Map.of("prompt", buildPrompt(request, plan)));
            String content = result.readMapping("contentPath")
                    .orElseThrow(() -> new IllegalStateException("大模型服务返回异常：缺少内容"));
            Map<String, Object> contentJson = objectMapper.readValue(content, new TypeReference<>() {
            });
            String overview = stringValue(contentJson.get("overview"));
            List<String> tips = listValue(contentJson.get("tips"));
            if (overview.isBlank() || tips.isEmpty()) {
                throw new IllegalStateException("大模型服务返回异常：缺少概览或提示");
            }
            return new LlmPlanTextDto(result.getProvider(), overview, tips, false);
        } catch (RuntimeException | JsonProcessingException ex) {
            return fallback.polishPlan(request, plan);
        }
    }

    private String buildPrompt(TravelRequestDto request, TravelPlanDto plan) {
        String scenicNames = plan.getScenicSpots().stream()
                .limit(5)
                .map(TravelPlanDto.ScenicRecommendation::getName)
                .collect(Collectors.joining("、"));
        return "请基于以下行程生成更自然的中文概览和 2-4 条出行提示。"
                + "返回 JSON：{\"overview\":\"...\",\"tips\":[\"...\"]}。"
                + "目的地：" + request.getDestinationCity()
                + "；天数：" + request.getDays()
                + "；人数：" + request.getPeopleCount()
                + "；人群：" + request.getPeopleType()
                + "；预算：" + request.getBudget()
                + "；节奏：" + request.getTravelStyle()
                + "；偏好：" + String.join("、", request.getScenicPreferences())
                + "；规则概览：" + plan.getOverview()
                + "；推荐景点：" + scenicNames;
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private List<String> listValue(Object value) {
        if (!(value instanceof List)) {
            return List.of();
        }
        return ((List<?>) value).stream()
                .map(this::stringValue)
                .filter(text -> !text.isBlank())
                .collect(Collectors.toList());
    }
}
