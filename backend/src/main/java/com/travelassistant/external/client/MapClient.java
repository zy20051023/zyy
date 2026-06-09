package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.MapRouteInfoDto;

import java.util.List;

public interface MapClient {
    MapRouteInfoDto getRoute(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots);
}
