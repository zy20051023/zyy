package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.LlmPlanTextDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class OpenAiCompatibleLlmClient implements LlmClient {
    private final ExternalInfoProperties properties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OpenAiCompatibleLlmClient(ExternalInfoProperties properties) {
        this(properties, new RestTemplate());
    }

    OpenAiCompatibleLlmClient(ExternalInfoProperties properties, RestTemplate restTemplate) {
        this.properties = properties;
        this.restTemplate = restTemplate;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String generateTravelPlan(TravelRequestDto request, String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(properties.getLlmApiKey());
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
                "model", properties.getLlmModel(),
                "max_tokens", properties.getLlmMaxTokens(),
                "messages", List.of(
                        Map.of("role", "system", "content", "你是 AI 旅游规划师，只返回可解析 JSON。"),
                        Map.of("role", "user", "content", prompt)
                )
        );

        Map<String, Object> response = restTemplate.postForObject(
                properties.getLlmEndpoint(),
                new HttpEntity<>(body, headers),
                Map.class
        );
        return extractContent(response);
    }

    @Override
    @SuppressWarnings("unchecked")
    public LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(properties.getLlmApiKey());
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
                "model", properties.getLlmModel(),
                "max_tokens", properties.getLlmMaxTokens(),
                "messages", List.of(
                        Map.of("role", "system", "content", "你是旅行行程文案助手，只返回 JSON。"),
                        Map.of("role", "user", "content", buildPrompt(request, plan))
                )
        );

        Map<String, Object> response = restTemplate.postForObject(
                properties.getLlmEndpoint(),
                new HttpEntity<>(body, headers),
                Map.class
        );
        String content = extractContent(response);
        Map<String, Object> contentJson = parseContent(content);
        String overview = stringValue(contentJson.get("overview"));
        List<String> tips = listValue(contentJson.get("tips"));
        if (overview.isBlank() || tips.isEmpty()) {
            throw new IllegalStateException("大模型服务返回异常：缺少概览或提示");
        }
        return new LlmPlanTextDto("openai-compatible", overview, tips, false);
    }

    private String buildPrompt(TravelRequestDto request, TravelPlanDto plan) {
        String scenicNames = plan.getScenicSpots().stream()
                .limit(5)
                .map(TravelPlanDto.ScenicRecommendation::getName)
                .collect(Collectors.joining("、"));
        String hotelNames = plan.getHotels().stream()
                .limit(3)
                .map(TravelPlanDto.HotelRecommendation::getName)
                .collect(Collectors.joining("、"));
        String foodNames = plan.getFoods().stream()
                .limit(4)
                .map(TravelPlanDto.FoodRecommendation::getName)
                .collect(Collectors.joining("、"));
        return "请基于以下规则行程生成更自然的中文概览和 2-4 条出行提示。"
                + "返回格式必须是 JSON：{\"overview\":\"...\",\"tips\":[\"...\"]}。"
                + "目的地：" + request.getDestinationCity()
                + "；天数：" + request.getDays()
                + "；人数：" + request.getPeopleCount()
                + "；人群：" + request.getPeopleType()
                + "；预算：" + request.getBudget()
                + "；节奏：" + request.getTravelStyle()
                + "；偏好：" + String.join("、", request.getScenicPreferences())
                + "；酒店偏好：" + request.getHotelPreference()
                + "；餐饮偏好：" + request.getFoodPreference()
                + "；特殊需求：" + nullToBlank(request.getSpecialNeeds())
                + "；规则概览：" + plan.getOverview()
                + "；推荐景点：" + scenicNames
                + "；推荐酒店：" + hotelNames
                + "；推荐美食：" + foodNames;
    }

    private String extractContent(Map<String, Object> response) {
        if (response == null) {
            throw new IllegalStateException("大模型服务返回异常：响应为空");
        }
        Object choicesValue = response.get("choices");
        if (!(choicesValue instanceof List) || ((List<?>) choicesValue).isEmpty()) {
            throw new IllegalStateException("大模型服务返回异常：缺少候选内容");
        }
        Object firstChoice = ((List<?>) choicesValue).get(0);
        if (!(firstChoice instanceof Map)) {
            throw new IllegalStateException("大模型服务返回异常：候选内容格式错误");
        }
        Object messageValue = ((Map<?, ?>) firstChoice).get("message");
        if (!(messageValue instanceof Map)) {
            throw new IllegalStateException("大模型服务返回异常：消息格式错误");
        }
        Object content = ((Map<?, ?>) messageValue).get("content");
        if (content == null || String.valueOf(content).isBlank()) {
            throw new IllegalStateException("大模型服务返回异常：内容为空");
        }
        return String.valueOf(content);
    }

    private Map<String, Object> parseContent(String content) {
        try {
            return objectMapper.readValue(content, new TypeReference<>() {
            });
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("大模型服务返回异常：内容不是合法 JSON", ex);
        }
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

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }
}
