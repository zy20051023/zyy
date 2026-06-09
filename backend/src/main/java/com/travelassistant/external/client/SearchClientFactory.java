package com.travelassistant.external.client;

import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class SearchClientFactory {
    private final ExternalInfoProperties properties;
    private final ExternalApiRuntimeService runtimeService;

    public SearchClientFactory(ExternalInfoProperties properties, ExternalApiRuntimeService runtimeService) {
        this.properties = properties;
        this.runtimeService = runtimeService;
    }

    @Bean
    public SearchClient searchClient() {
        return new ManagedSearchClient(runtimeService, fallbackSearchClient());
    }

    private SearchClient fallbackSearchClient() {
        if ("amap".equalsIgnoreCase(properties.getSearchProvider()) && StringUtils.hasText(properties.resolveSearchApiKey())) {
            return new AmapSearchClient(properties);
        }
        return new MockSearchClient(properties);
    }
}
