package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.SearchInfoDto;

import java.util.List;

public interface SearchClient {
    SearchInfoDto getSearchInfo(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots);
}
