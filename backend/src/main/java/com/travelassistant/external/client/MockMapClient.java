package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.MapRouteInfoDto;

import java.util.List;
import java.util.stream.Collectors;

public class MockMapClient implements MapClient {
    private final ExternalInfoProperties properties;

    public MockMapClient(ExternalInfoProperties properties) {
        this.properties = properties;
    }

    @Override
    public MapRouteInfoDto getRoute(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
        String spotNames = scenicSpots.stream()
                .limit(4)
                .map(TravelPlanDto.ScenicRecommendation::getName)
                .collect(Collectors.joining("、"));
        String summary = "路线补全建议：已按“" + request.getCityTransport()
                + " + 少走回头路”组织路线。候选核心点包括 " + spotNames + "。";
        return new MapRouteInfoDto(properties.getMapProvider(), summary, true);
    }
}
