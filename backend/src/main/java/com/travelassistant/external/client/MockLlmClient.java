package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.LlmPlanTextDto;

import java.util.List;

public class MockLlmClient implements LlmClient {
    private final ExternalInfoProperties properties;

    public MockLlmClient(ExternalInfoProperties properties) {
        this.properties = properties;
    }

    @Override
    public LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan) {
        String overview = "模拟大模型文案：" + request.getDestinationCity() + request.getDays()
                + "日行程已结合预算、偏好和当前推荐结果做了更自然的说明。";
        List<String> tips = List.of("大模型文案增强当前使用模拟结果；配置真实 API Key 后可生成更个性化的出行说明。");
        return new LlmPlanTextDto(properties.getLlmProvider(), overview, tips, true);
    }
}
