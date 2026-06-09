package com.travelassistant.external.client;

import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class WeatherClientFactory {
    private final ExternalInfoProperties properties;
    private final ExternalApiRuntimeService runtimeService;

    public WeatherClientFactory(ExternalInfoProperties properties, ExternalApiRuntimeService runtimeService) {
        this.properties = properties;
        this.runtimeService = runtimeService;
    }

    @Bean
    public WeatherClient weatherClient() {
        return new ManagedWeatherClient(runtimeService, fallbackWeatherClient(), properties);
    }

    private WeatherClient fallbackWeatherClient() {
        if ("amap".equalsIgnoreCase(properties.getWeatherProvider()) && StringUtils.hasText(properties.resolveWeatherApiKey())) {
            return new AmapWeatherClient(properties);
        }
        return new MockWeatherClient(properties);
    }
}
