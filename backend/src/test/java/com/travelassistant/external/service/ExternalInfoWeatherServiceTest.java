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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalInfoWeatherServiceTest {
    @Test
    void enrichUsesInjectedWeatherClientSummaryAndProvider() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setWeatherProvider("amap");
        WeatherClient weatherClient = request -> {
            WeatherInfoDto weather = new WeatherInfoDto("amap", "成都实时天气：晴，气温 28℃。未来 3 天天气已同步。", false);
            weather.setForecasts(List.of(
                    new WeatherInfoDto.ForecastDayDto("2026-07-01", "晴", "多云", "28", "21"),
                    new WeatherInfoDto.ForecastDayDto("2026-07-02", "多云", "小雨", "27", "22"),
                    new WeatherInfoDto.ForecastDayDto("2026-07-03", "小雨", "阴", "25", "20")
            ));
            return weather;
        };
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient, mapClient(), searchClient());

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子")));

        assertTrue(info.getWeatherSummary().contains("成都实时天气：晴"));
        assertTrue(info.getSources().contains("amap 天气服务"));
        assertEquals(3, info.getWeatherForecasts().size());
        assertEquals("2026-07-01", info.getWeatherForecasts().get(0).getDate());
    }

    @Test
    void enrichOmitsWeatherSourceWhenWeatherSwitchIsDisabled() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setWeatherEnabled(false);
        WeatherClient weatherClient = request -> new WeatherInfoDto("amap", "不应该出现", false);
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient, mapClient(), searchClient());

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子")));

        assertTrue(info.getWeatherSummary() == null || info.getWeatherSummary().isBlank());
        assertFalse(info.getSources().contains("amap 天气服务"));
    }

    @Test
    void enrichAddsNoticeWhenWeatherClientFails() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setWeatherProvider("amap");
        WeatherClient weatherClient = request -> {
            throw new IllegalStateException("weather unavailable");
        };
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient, mapClient(), searchClient());

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子")));

        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("天气服务暂时不可用")));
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
        return spot;
    }

    private MapClient mapClient() {
        return (request, spots) -> new MapRouteInfoDto("mock", "本地路线建议", true);
    }

    private SearchClient searchClient() {
        return (request, spots) -> new SearchInfoDto("mock", List.of("本地搜索提醒"), true);
    }
}
