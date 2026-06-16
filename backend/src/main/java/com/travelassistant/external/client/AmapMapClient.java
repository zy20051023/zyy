package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.MapRouteInfoDto;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

public class AmapMapClient implements MapClient {
    private final ExternalInfoProperties properties;
    private final RestTemplate restTemplate;

    public AmapMapClient(ExternalInfoProperties properties) {
        this(properties, new RestTemplate());
    }

    AmapMapClient(ExternalInfoProperties properties, RestTemplate restTemplate) {
        this.properties = properties;
        this.restTemplate = restTemplate;
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapRouteInfoDto getRoute(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
        if (scenicSpots == null || scenicSpots.size() < 2) {
            throw new IllegalArgumentException("地图路线补全至少需要两个景点");
        }

        TravelPlanDto.ScenicRecommendation originSpot = scenicSpots.get(0);
        TravelPlanDto.ScenicRecommendation destinationSpot = scenicSpots.get(1);
        String origin = geocode(request, originSpot);
        String destination = geocode(request, destinationSpot);

        URI routeUri = UriComponentsBuilder.fromHttpUrl(properties.getMapWalkingEndpoint())
                .queryParam("key", properties.resolveMapApiKey())
                .queryParam("origin", origin)
                .queryParam("destination", destination)
                .build()
                .encode()
                .toUri();
        Map<String, Object> response = restTemplate.getForObject(routeUri, Map.class);
        if (response == null || !"1".equals(String.valueOf(response.get("status")))) {
            throw new IllegalStateException("地图路线服务返回异常");
        }

        Map<String, Object> route = (Map<String, Object>) response.get("route");
        if (route == null) {
            throw new IllegalStateException("地图路线服务缺少 route 数据");
        }
        Object pathsValue = route.get("paths");
        if (!(pathsValue instanceof List) || ((List<?>) pathsValue).isEmpty()) {
            throw new IllegalStateException("地图路线服务缺少 paths 数据");
        }
        Map<String, Object> firstPath = (Map<String, Object>) ((List<?>) pathsValue).get(0);
        String distance = formatDistance(value(firstPath, "distance", "0"));
        String duration = formatDuration(value(firstPath, "duration", "0"));
        String summary = "高德路线建议：" + originSpot.getName() + " -> " + destinationSpot.getName()
                + "，步行距离约 " + distance + "，预计约 " + duration
                + "。后续景点建议结合当天体力和交通拥堵情况灵活调整。";
        return new MapRouteInfoDto("amap", summary, false);
    }

    @SuppressWarnings("unchecked")
    private String geocode(TravelRequestDto request, TravelPlanDto.ScenicRecommendation spot) {
        URI uri = UriComponentsBuilder.fromHttpUrl(properties.getMapGeoEndpoint())
                .queryParam("key", properties.resolveMapApiKey())
                .queryParam("address", queryAddress(spot))
                .queryParam("city", request.getDestinationCity())
                .build()
                .encode()
                .toUri();
        Map<String, Object> response = restTemplate.getForObject(uri, Map.class);
        if (response == null || !"1".equals(String.valueOf(response.get("status")))) {
            throw new IllegalStateException("地图地理编码服务返回异常");
        }
        Object geocodesValue = response.get("geocodes");
        if (!(geocodesValue instanceof List) || ((List<?>) geocodesValue).isEmpty()) {
            throw new IllegalStateException("地图地理编码服务缺少位置数据");
        }
        Map<String, Object> firstGeocode = (Map<String, Object>) ((List<?>) geocodesValue).get(0);
        String location = value(firstGeocode, "location", "");
        if (location.isBlank()) {
            throw new IllegalStateException("地图地理编码服务返回空坐标");
        }
        return location;
    }

    private String queryAddress(TravelPlanDto.ScenicRecommendation spot) {
        if (spot.getAddress() != null && !spot.getAddress().isBlank()) {
            return spot.getAddress();
        }
        return spot.getName();
    }

    private String value(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null || String.valueOf(value).isBlank() ? fallback : String.valueOf(value);
    }

    private String formatDistance(String distanceInMeters) {
        double meters = Double.parseDouble(distanceInMeters);
        if (meters < 1000) {
            return Math.round(meters) + " 米";
        }
        double kilometers = Math.round(meters / 100.0) / 10.0;
        return kilometers + " 公里";
    }

    private String formatDuration(String durationInSeconds) {
        double seconds = Double.parseDouble(durationInSeconds);
        long minutes = Math.max(1, Math.round(seconds / 60.0));
        return minutes + " 分钟";
    }
}
