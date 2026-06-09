package com.travelassistant.external.client;

import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.MapRouteInfoDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class MapClientFactoryTest {
    @Test
    void mockMapClientReturnsDeterministicLocalAdvice() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        MockMapClient client = new MockMapClient(properties);
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setCityTransport("地铁公交");

        MapRouteInfoDto route = client.getRoute(request, List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertEquals("mock", route.getProvider());
        assertTrue(route.getSummary().contains("地铁公交 + 少走回头路"));
        assertTrue(route.getSummary().contains("宽窄巷子、武侯祠"));
        assertTrue(route.isFallback());
    }

    @Test
    void factoryUsesMockClientByDefault() {
        ExternalInfoProperties properties = new ExternalInfoProperties();

        MapClient client = new MapClientFactory(properties, mock(ExternalApiRuntimeService.class)).mapClient();

        ManagedMapClient managed = assertInstanceOf(ManagedMapClient.class, client);
        assertInstanceOf(MockMapClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesMockClientWhenAmapKeyIsBlank() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setMapProvider("amap");
        properties.setMapApiKey("");

        MapClient client = new MapClientFactory(properties, mock(ExternalApiRuntimeService.class)).mapClient();

        ManagedMapClient managed = assertInstanceOf(ManagedMapClient.class, client);
        assertInstanceOf(MockMapClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesAmapClientWhenProviderAndKeyAreConfigured() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setMapProvider("amap");
        properties.setMapApiKey("test-key");

        MapClient client = new MapClientFactory(properties, mock(ExternalApiRuntimeService.class)).mapClient();

        ManagedMapClient managed = assertInstanceOf(ManagedMapClient.class, client);
        assertInstanceOf(AmapMapClient.class, managed.getFallback());
    }

    private TravelPlanDto.ScenicRecommendation spot(String name) {
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName(name);
        spot.setAddress("成都市" + name);
        return spot;
    }
}
