package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.SearchInfoDto;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AmapSearchClient implements SearchClient {
    private final ExternalInfoProperties properties;
    private final RestTemplate restTemplate;

    public AmapSearchClient(ExternalInfoProperties properties) {
        this(properties, new RestTemplate());
    }

    AmapSearchClient(ExternalInfoProperties properties, RestTemplate restTemplate) {
        this.properties = properties;
        this.restTemplate = restTemplate;
    }

    @Override
    @SuppressWarnings("unchecked")
    public SearchInfoDto getSearchInfo(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
        List<String> notices = new ArrayList<>();
        for (TravelPlanDto.ScenicRecommendation spot : scenicSpots.stream().limit(2).collect(Collectors.toList())) {
            URI uri = UriComponentsBuilder.fromHttpUrl(properties.getSearchEndpoint())
                    .queryParam("key", properties.resolveSearchApiKey())
                    .queryParam("keywords", spot.getName())
                    .queryParam("city", request.getDestinationCity())
                    .queryParam("extensions", "all")
                    .build()
                    .encode()
                    .toUri();
            Map<String, Object> response = restTemplate.getForObject(uri, Map.class);
            if (response == null || !"1".equals(String.valueOf(response.get("status")))) {
                throw new IllegalStateException("搜索服务返回异常");
            }
            Object poisValue = response.get("pois");
            if (!(poisValue instanceof List) || ((List<?>) poisValue).isEmpty()) {
                notices.add("搜索补全提醒：未检索到“" + spot.getName() + "”的可靠 POI 信息，出发前请手动确认开放时间、预约要求和临时闭馆信息。");
                continue;
            }
            Map<String, Object> poi = (Map<String, Object>) ((List<?>) poisValue).get(0);
            String poiName = value(poi, "name", spot.getName());
            String address = value(poi, "address", "地址待确认");
            String businessArea = value(poi, "business_area", "商圈待确认");
            notices.add("搜索补全：" + poiName + " 位于 " + address + "，周边商圈：" + businessArea
                    + "。开放时间、预约要求和限流信息请以官方渠道为准。");
        }
        return new SearchInfoDto("amap", notices, false);
    }

    private String value(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null || String.valueOf(value).isBlank() || "[]".equals(String.valueOf(value))
                ? fallback
                : String.valueOf(value);
    }
}
