package com.travelassistant.external.client;

import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class WeatherClientFactoryTest {
    @Test
    void mockWeatherClientReturnsDeterministicLocalAdvice() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        MockWeatherClient client = new MockWeatherClient(properties);
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setStartDate("2026-07-01");

        WeatherInfoDto weather = client.getWeather(request);

        assertEquals("mock", weather.getProvider());
        assertTrue(weather.getSummary().contains("成都出行建议"));
        assertTrue(weather.getSummary().contains("2026-07-01"));
        assertTrue(weather.isFallback());
    }

    @Test
    void factoryUsesMockClientByDefault() {
        ExternalInfoProperties properties = new ExternalInfoProperties();

        WeatherClient client = new WeatherClientFactory(properties, mock(ExternalApiRuntimeService.class)).weatherClient();

        ManagedWeatherClient managed = assertInstanceOf(ManagedWeatherClient.class, client);
        assertInstanceOf(MockWeatherClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesMockClientWhenAmapKeyIsBlank() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setWeatherProvider("amap");
        properties.setWeatherApiKey("");

        WeatherClient client = new WeatherClientFactory(properties, mock(ExternalApiRuntimeService.class)).weatherClient();

        ManagedWeatherClient managed = assertInstanceOf(ManagedWeatherClient.class, client);
        assertInstanceOf(MockWeatherClient.class, managed.getFallback());
    }

    @Test
    void factoryUsesAmapClientWhenProviderAndKeyAreConfigured() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setWeatherProvider("amap");
        properties.setWeatherApiKey("test-key");

        WeatherClient client = new WeatherClientFactory(properties, mock(ExternalApiRuntimeService.class)).weatherClient();

        ManagedWeatherClient managed = assertInstanceOf(ManagedWeatherClient.class, client);
        assertInstanceOf(AmapWeatherClient.class, managed.getFallback());
    }
}
