package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.LlmPlanTextDto;

public interface LlmClient {
    LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan);
}
