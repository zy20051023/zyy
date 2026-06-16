package com.travelassistant.service.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.dto.TravelPlanDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class AiPlanResponseParser {
    private final ObjectMapper objectMapper = new ObjectMapper()
            .enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY);

    public AiPlanResponse parse(String rawContent) {
        if (rawContent == null || rawContent.trim().isEmpty()) {
            throw new AiTravelPlanningException("AI 规划返回为空，请检查大模型配置");
        }
        String json = extractJsonObject(stripJsonFence(rawContent));
        try {
            AiPlanResponse response = objectMapper.readValue(json, AiPlanResponse.class);
            validateBasicShape(response);
            return response;
        } catch (JsonProcessingException ex) {
            try {
                AiPlanResponse response = fromLooseMap(objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
                }));
                validateBasicShape(response);
                return response;
            } catch (RuntimeException | JsonProcessingException fallbackEx) {
                throw new AiTravelPlanningException("AI 规划返回不是合法 JSON，请调整模型提示词或接口映射。返回片段："
                        + preview(rawContent), ex);
            }
        }
    }

    private AiPlanResponse fromLooseMap(Map<String, Object> data) {
        AiPlanResponse response = new AiPlanResponse();
        response.setTitle(text(data.get("title")));
        response.setOverview(text(data.get("overview")));
        response.setUnderstoodNeeds(stringList(data.get("understoodNeeds")));
        response.setPlanningStrategy(text(data.get("planningStrategy")));
        response.setSelectedScenicSpotNames(stringList(data.get("selectedScenicSpotNames")));
        response.setSelectedHotelNames(stringList(data.get("selectedHotelNames")));
        response.setSelectedFoodNames(stringList(data.get("selectedFoodNames")));
        response.setDayPlans(convertList(data.get("dayPlans"), TravelPlanDto.DayPlan.class));
        response.setBudgetItems(convertList(data.get("budgetItems"), TravelPlanDto.BudgetItem.class));
        response.setTips(stringList(data.get("tips")));
        return response;
    }

    private List<String> stringList(Object value) {
        if (value instanceof List) {
            List<String> items = new ArrayList<>();
            for (Object item : (List<?>) value) {
                String text = text(item);
                if (!text.isBlank()) {
                    items.add(text);
                }
            }
            return items;
        }
        String text = text(value);
        return text.isBlank() ? List.of() : List.of(text);
    }

    private <T> List<T> convertList(Object value, Class<T> itemType) {
        if (value instanceof List) {
            List<T> items = new ArrayList<>();
            for (Object item : (List<?>) value) {
                items.add(objectMapper.convertValue(item, itemType));
            }
            return items;
        }
        if (value instanceof Map) {
            return List.of(objectMapper.convertValue(value, itemType));
        }
        return List.of();
    }

    private void validateBasicShape(AiPlanResponse response) {
        if (isBlank(response.getOverview())) {
            throw new AiTravelPlanningException("AI 规划缺少 overview 字段");
        }
        if (isBlank(response.getPlanningStrategy())) {
            throw new AiTravelPlanningException("AI 规划缺少 planningStrategy 字段");
        }
        if (response.getDayPlans() == null || response.getDayPlans().isEmpty()) {
            throw new AiTravelPlanningException("AI 规划缺少 dayPlans 字段");
        }
    }

    private String stripJsonFence(String rawContent) {
        String text = rawContent.trim();
        if (!text.startsWith("```")) {
            return text;
        }
        int firstLineBreak = text.indexOf('\n');
        int lastFence = text.lastIndexOf("```");
        if (firstLineBreak < 0 || lastFence <= firstLineBreak) {
            return text;
        }
        return text.substring(firstLineBreak + 1, lastFence).trim();
    }

    private String extractJsonObject(String rawContent) {
        String text = rawContent.trim();
        if (text.startsWith("{")) {
            return text;
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1).trim();
        }
        return text;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String preview(String value) {
        if (value == null) {
            return "";
        }
        String compact = value.replaceAll("\\s+", " ").trim();
        return compact.length() <= 300 ? compact : compact.substring(0, 300) + "...";
    }
}
