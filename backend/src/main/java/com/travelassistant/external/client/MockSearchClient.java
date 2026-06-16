package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.SearchInfoDto;

import java.util.List;
import java.util.stream.Collectors;

public class MockSearchClient implements SearchClient {
    private final ExternalInfoProperties properties;

    public MockSearchClient(ExternalInfoProperties properties) {
        this.properties = properties;
    }

    @Override
    public SearchInfoDto getSearchInfo(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
        String spotNames = scenicSpots.stream()
                .limit(3)
                .map(TravelPlanDto.ScenicRecommendation::getName)
                .collect(Collectors.joining("、"));
        return new SearchInfoDto(properties.getSearchProvider(), List.of(
                "搜索补全建议：出发前请再次确认 " + spotNames + " 的开放时间、预约要求、临时闭馆和节假日限流信息。"
        ), true);
    }
}
