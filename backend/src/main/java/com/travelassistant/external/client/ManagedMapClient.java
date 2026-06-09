package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.dto.MapRouteInfoDto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManagedMapClient implements MapClient {
    private final ExternalApiRuntimeService runtimeService;
    private final MapClient fallback;

    public ManagedMapClient(ExternalApiRuntimeService runtimeService, MapClient fallback) {
        this.runtimeService = runtimeService;
        this.fallback = fallback;
    }

    MapClient getFallback() {
        return fallback;
    }

    @Override
    public MapRouteInfoDto getRoute(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
        if (runtimeService.findEndpoint("map", "geocode").isEmpty()
                || !hasRouteEndpoint()) {
            return fallback.getRoute(request, scenicSpots);
        }
        try {
            if (scenicSpots == null || scenicSpots.size() < 2) {
                throw new IllegalArgumentException("地图路线补全至少需要两个景点");
            }
            TravelPlanDto.ScenicRecommendation originSpot = scenicSpots.get(0);
            TravelPlanDto.ScenicRecommendation destinationSpot = scenicSpots.get(1);
            String origin = geocode(request, originSpot);
            String destination = geocode(request, destinationSpot);

            Map<String, Object> routeVariables = new HashMap<>();
            routeVariables.put("city", request.getDestinationCity());
            routeVariables.put("origin", origin);
            routeVariables.put("destination", destination);
            routeVariables.put("originName", originSpot.getName());
            routeVariables.put("destinationName", destinationSpot.getName());
            ExternalApiInvocationResult routeResult = runtimeService.invoke("map", routeEndpointType(), routeVariables);
            String distance = formatDistance(routeResult.readMapping("distancePath").orElse("0"));
            String duration = formatDuration(routeResult.readMapping("durationPath").orElse("0"));
            String summary = routeResult.getProvider() + " 路线建议：" + originSpot.getName() + " -> "
                    + destinationSpot.getName() + "，步行距离约 " + distance + "，预计约 " + duration
                    + "。后续景点建议结合当天体力和交通拥堵情况灵活调整。";
            return new MapRouteInfoDto(routeResult.getProvider(), summary, false);
        } catch (RuntimeException ex) {
            return fallback.getRoute(request, scenicSpots);
        }
    }

    private boolean hasRouteEndpoint() {
        return runtimeService.findEndpoint("map", routeEndpointType()).isPresent();
    }

    private String routeEndpointType() {
        if (runtimeService.findEndpoint("map", "walking-route").isPresent()) {
            return "walking-route";
        }
        return "route";
    }

    private String geocode(TravelRequestDto request, TravelPlanDto.ScenicRecommendation spot) {
        if (spot.getLocation() != null && !spot.getLocation().isBlank()) {
            return spot.getLocation();
        }
        Map<String, Object> variables = new HashMap<>();
        variables.put("city", request.getDestinationCity());
        variables.put("spotName", spot.getName());
        variables.put("spotAddress", queryAddress(spot));
        ExternalApiInvocationResult result = runtimeService.invoke("map", "geocode", variables);
        return result.readMapping("locationPath")
                .orElseThrow(() -> new IllegalStateException("地图 geocode 缺少坐标字段"));
    }

    private String queryAddress(TravelPlanDto.ScenicRecommendation spot) {
        if (spot.getAddress() != null && !spot.getAddress().isBlank()) {
            return spot.getAddress();
        }
        return spot.getName();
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
