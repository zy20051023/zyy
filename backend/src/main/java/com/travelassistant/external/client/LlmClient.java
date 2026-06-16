package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.LlmPlanTextDto;

public interface LlmClient {
    LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan);

    default String generateTravelPlan(TravelRequestDto request, String prompt) {
        throw new IllegalStateException("当前大模型客户端未提供 AI 行程规划能力");
    }
}
