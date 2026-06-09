package com.travelassistant.external.client;

import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.SearchInfoDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SearchClientFactoryTest {
    @Test
    void mockSearchClientReturnsDeterministicLocalNotices() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        MockSearchClient client = new MockSearchClient(properties);

        SearchInfoDto info = client.getSearchInfo(request(), List.of(spot("宽窄巷子"), spot("武侯祠")));

        assertEquals("mock", info.getProvider());
        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("开放时间")));
        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("宽窄巷子、武侯祠")));
        assertTrue(info.isFallback());
    }

    @Test
    void factoryUsesMockClientByDefault() {
        ExternalInfoProperties properties = new ExternalInfoProperties();

        SearchClient client = new SearchClientFactory(properties, mock(ExternalApiRuntimeService.class)).searchClient();

        ManagedSearchClient managed = assertInstanceOf(ManagedSearchClient.class, client);
        assertInstanceOf(MockSearchClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesMockClientWhenAmapKeyIsBlank() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setSearchProvider("amap");
        properties.setSearchApiKey("");

        SearchClient client = new SearchClientFactory(properties, mock(ExternalApiRuntimeService.class)).searchClient();

        ManagedSearchClient managed = assertInstanceOf(ManagedSearchClient.class, client);
        assertInstanceOf(MockSearchClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesAmapClientWhenProviderAndKeyAreConfigured() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setSearchProvider("amap");
        properties.setSearchApiKey("test-key");

        SearchClient client = new SearchClientFactory(properties, mock(ExternalApiRuntimeService.class)).searchClient();

        ManagedSearchClient managed = assertInstanceOf(ManagedSearchClient.class, client);
        assertInstanceOf(AmapSearchClient.class, managed.getFallback());
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        return request;
    }

    private TravelPlanDto.ScenicRecommendation spot(String name) {
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName(name);
        return spot;
    }
}
