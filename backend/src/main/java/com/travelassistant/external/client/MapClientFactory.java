package com.travelassistant.external.client;

import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class MapClientFactory {
    private final ExternalInfoProperties properties;
    private final ExternalApiRuntimeService runtimeService;

    public MapClientFactory(ExternalInfoProperties properties, ExternalApiRuntimeService runtimeService) {
        this.properties = properties;
        this.runtimeService = runtimeService;
    }

    @Bean
    public MapClient mapClient() {
        return new ManagedMapClient(runtimeService, fallbackMapClient());
    }

    private MapClient fallbackMapClient() {
        if ("amap".equalsIgnoreCase(properties.getMapProvider()) && StringUtils.hasText(properties.resolveMapApiKey())) {
            return new AmapMapClient(properties);
        }
        return new MockMapClient(properties);
    }
}
