package com.travelassistant.external.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.ExternalInfoDto;

import java.util.List;

public interface ExternalInfoService {
    ExternalInfoDto enrich(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots);
}
