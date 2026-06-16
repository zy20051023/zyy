package com.travelassistant.external.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.client.ManagedSearchClient;
import com.travelassistant.external.client.MapClient;
import com.travelassistant.external.client.SearchClient;
import com.travelassistant.external.client.WeatherClient;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.ExternalInfoDto;
import com.travelassistant.external.dto.MapRouteInfoDto;
import com.travelassistant.external.dto.SearchInfoDto;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MockExternalInfoService implements ExternalInfoService {
    private final ExternalInfoProperties properties;
    private final WeatherClient weatherClient;
    private final MapClient mapClient;
    private final SearchClient searchClient;

    public MockExternalInfoService(ExternalInfoProperties properties, WeatherClient weatherClient,
                                   MapClient mapClient, SearchClient searchClient) {
        this.properties = properties;
        this.weatherClient = weatherClient;
        this.mapClient = mapClient;
        this.searchClient = searchClient;
    }

    @Override
    public ExternalInfoDto enrich(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
        ExternalInfoDto info = new ExternalInfoDto();
        info.setEnabled(properties.isEnabled());
        if (!properties.isEnabled()) {
            info.setDataFreshness("外部信息补全已关闭，当前仅使用本地数据库数据。");
            info.getSources().add("本地旅游数据库");
            return info;
        }

        boolean usingFallback = false;
        if (properties.isWeatherEnabled()) {
            try {
                WeatherInfoDto weatherInfo = weatherClient.getWeather(request);
                info.setWeatherSummary(weatherInfo.getSummary());
                info.setWeatherForecasts(weatherInfo.getForecasts());
                info.getSources().add(weatherInfo.getProvider() + " 天气服务");
                usingFallback = usingFallback || weatherInfo.isFallback();
                if (weatherInfo.isFallback()) {
                    info.getNotices().add("当前天气为模拟或兜底建议，真实出行前请再次确认实时天气。");
                }
            } catch (RuntimeException ex) {
                usingFallback = true;
                info.getNotices().add("天气服务暂时不可用，已保留本地行程建议；出发前请手动确认实时天气。");
            }
        }

        if (properties.isMapEnabled()) {
            try {
                MapRouteInfoDto routeInfo = mapClient.getRoute(request, scenicSpots);
                info.setRouteSummary(routeInfo.getSummary());
                info.getSources().add(routeInfo.getProvider() + " 地图服务");
                usingFallback = usingFallback || routeInfo.isFallback();
                if (routeInfo.isFallback()) {
                    info.getNotices().add("当前路线为模拟或兜底建议，出行前请结合实时地图确认距离和耗时。");
                }
            } catch (RuntimeException ex) {
                usingFallback = true;
                info.getNotices().add("地图路线服务暂时不可用，已保留本地路线建议；出发前请手动确认实时距离和耗时。");
            }
        }

        if (shouldUseSearchClient()) {
            try {
                SearchInfoDto searchInfo = searchClient.getSearchInfo(request, scenicSpots);
                info.getNotices().addAll(searchInfo.getNotices());
                info.getSources().add(searchInfo.getProvider() + " 搜索服务");
                usingFallback = usingFallback || searchInfo.isFallback();
                if (searchInfo.isFallback()) {
                    info.getNotices().add("当前搜索补全为模拟或兜底提醒，出行前请以景区官方渠道为准。");
                }
            } catch (RuntimeException ex) {
                usingFallback = true;
                info.getNotices().add("搜索补全服务暂时不可用，开放时间、临时闭馆和限流信息请出发前手动确认。");
            }
        } else {
            usingFallback = true;
            info.getNotices().add("搜索补全暂未开启，开放时间和临时闭馆信息以后接入外部搜索或官方 API 校验。");
        }

        info.setDataFreshness(usingFallback || properties.isMockEnabled()
                ? "当前包含模拟或兜底外部信息；已配置真实 API 的能力会优先使用实时结果。"
                : "当前使用真实外部服务补全信息。");
        info.getSources().add("本地旅游数据库");
        return info;
    }

    private boolean shouldUseSearchClient() {
        return properties.isSearchEnabled() || searchClient instanceof ManagedSearchClient;
    }
}
