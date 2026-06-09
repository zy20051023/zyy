package com.travelassistant.external.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.client.MapClient;
import com.travelassistant.external.client.SearchClient;
import com.travelassistant.external.client.WeatherClient;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.ExternalInfoDto;
import com.travelassistant.external.dto.MapRouteInfoDto;
import com.travelassistant.external.dto.SearchInfoDto;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalInfoMapServiceTest {
    @Test
    void enrichUsesInjectedMapClientSummaryAndProvider() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setMapProvider("amap");
        WeatherClient weatherClient = request -> new WeatherInfoDto("mock", "成都天气建议", true);
        MapClient mapClient = (request, spots) -> new MapRouteInfoDto("amap", "高德路线建议：宽窄巷子 -> 武侯祠，约 2.6 公里。", false);
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient, mapClient, searchClient());

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertTrue(info.getRouteSummary().contains("高德路线建议"));
        assertTrue(info.getSources().contains("amap 地图服务"));
    }

    @Test
    void enrichOmitsMapSourceWhenMapSwitchIsDisabled() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setMapEnabled(false);
        WeatherClient weatherClient = request -> new WeatherInfoDto("mock", "成都天气建议", true);
        MapClient mapClient = (request, spots) -> new MapRouteInfoDto("amap", "不应该出现", false);
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient, mapClient, searchClient());

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertTrue(info.getRouteSummary() == null || info.getRouteSummary().isBlank());
        assertFalse(info.getSources().contains("amap 地图服务"));
    }

    @Test
    void enrichAddsNoticeWhenMapClientFails() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setMapProvider("amap");
        WeatherClient weatherClient = request -> new WeatherInfoDto("mock", "成都天气建议", true);
        MapClient mapClient = (request, spots) -> {
            throw new IllegalStateException("map unavailable");
        };
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient, mapClient, searchClient());

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("地图路线服务暂时不可用")));
        assertTrue(info.getSources().contains("本地旅游数据库"));
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setStartDate("2026-07-01");
        request.setCityTransport("地铁公交");
        return request;
    }

    private TravelPlanDto.ScenicRecommendation spot(String name) {
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName(name);
        spot.setAddress("成都市" + name);
        return spot;
    }

    private SearchClient searchClient() {
        return (request, spots) -> new SearchInfoDto("mock", List.of("本地搜索提醒"), true);
    }
}
