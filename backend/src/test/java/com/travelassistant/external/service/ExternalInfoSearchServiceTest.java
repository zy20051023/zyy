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

import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalInfoSearchServiceTest {
    @Test
    void enrichUsesInjectedSearchClientWhenSearchIsEnabled() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setSearchEnabled(true);
        properties.setSearchProvider("amap");
        SearchClient searchClient = (request, spots) -> new SearchInfoDto("amap", List.of("搜索补全：宽窄巷子开放时间请以官方渠道为准。"), false);
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient(), mapClient(), searchClient);

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("宽窄巷子开放时间")));
        assertTrue(info.getSources().contains("amap 搜索服务"));
    }

    @Test
    void enrichKeepsNotEnabledNoticeWhenSearchSwitchIsDisabled() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setSearchEnabled(false);
        SearchClient searchClient = (request, spots) -> new SearchInfoDto("amap", List.of("不应该出现"), false);
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient(), mapClient(), searchClient);

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("搜索补全暂未开启")));
        assertTrue(info.getNotices().stream().noneMatch(notice -> notice.contains("不应该出现")));
    }

    @Test
    void enrichAddsNoticeWhenSearchClientFails() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setSearchEnabled(true);
        properties.setSearchProvider("amap");
        SearchClient searchClient = (request, spots) -> {
            throw new IllegalStateException("search unavailable");
        };
        MockExternalInfoService service = new MockExternalInfoService(properties, weatherClient(), mapClient(), searchClient);

        ExternalInfoDto info = service.enrich(request(), List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("搜索补全服务暂时不可用")));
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

    private WeatherClient weatherClient() {
        return request -> new WeatherInfoDto("mock", "成都天气建议", true);
    }

    private MapClient mapClient() {
        return (request, spots) -> new MapRouteInfoDto("mock", "本地路线建议", true);
    }
}
