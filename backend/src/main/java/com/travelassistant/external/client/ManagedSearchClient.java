package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.api.util.JsonPathReader;
import com.travelassistant.external.dto.SearchInfoDto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ManagedSearchClient implements SearchClient {
    private final ExternalApiRuntimeService runtimeService;
    private final SearchClient fallback;
    private final JsonPathReader jsonPathReader = new JsonPathReader();

    public ManagedSearchClient(ExternalApiRuntimeService runtimeService, SearchClient fallback) {
        this.runtimeService = runtimeService;
        this.fallback = fallback;
    }

    SearchClient getFallback() {
        return fallback;
    }

    @Override
    public SearchInfoDto getSearchInfo(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
        if (runtimeService.findEndpoint("search", "poi-search").isEmpty()) {
            return fallback.getSearchInfo(request, scenicSpots);
        }
        try {
            List<String> notices = new ArrayList<>();
            String provider = "";
            List<TravelPlanDto.ScenicRecommendation> candidates =
                    scenicSpots == null ? List.of() : scenicSpots.stream().limit(2).collect(Collectors.toList());
            if (candidates.isEmpty()) {
                return fallback.getSearchInfo(request, scenicSpots);
            }
            for (TravelPlanDto.ScenicRecommendation spot : candidates) {
                Map<String, Object> variables = new HashMap<>();
                variables.put("city", request.getDestinationCity());
                variables.put("spotName", spot.getName());
                variables.put("keywords", spot.getName());
                ExternalApiInvocationResult result = runtimeService.invoke("search", "poi-search", variables);
                provider = result.getProvider();
                List<Map<String, Object>> pois = result.readMappingListOfMaps("itemsPath")
                        .orElseGet(() -> result.readMappingListOfMaps("poisPath").orElse(List.of()));
                if (pois.isEmpty()) {
                    notices.add("搜索补全提醒：未检索到“" + spot.getName() + "”的可靠 POI 信息，出发前请手动确认开放时间、预约要求和临时闭馆信息。");
                    continue;
                }
                Map<String, Object> poi = pois.get(0);
                String poiName = readFromItem(result, poi, "namePath", spot.getName());
                String address = readFromItem(result, poi, "addressPath", "地址待确认");
                String businessArea = readFromItem(result, poi, "businessAreaPath", "商圈待确认");
                notices.add("搜索补全：" + poiName + " 位于 " + address + "，周边商圈：" + businessArea
                        + "。开放时间、预约要求和限流信息请以官方渠道为准。");
            }
            return new SearchInfoDto(provider.isBlank() ? "managed-search" : provider, notices, false);
        } catch (RuntimeException ex) {
            return fallback.getSearchInfo(request, scenicSpots);
        }
    }

    private String readFromItem(ExternalApiInvocationResult result, Map<String, Object> item,
                                String mappingKey, String fallbackValue) {
        String path = result.getResponseMapping().get(mappingKey);
        if (path == null || path.isBlank()) {
            return fallbackValue;
        }
        return jsonPathReader.readString(item, path).orElse(fallbackValue);
    }
}
