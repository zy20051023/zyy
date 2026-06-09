package com.travelassistant.external.client;

import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class LlmClientFactory {
    private final ExternalInfoProperties properties;
    private final ExternalApiRuntimeService runtimeService;

    public LlmClientFactory(ExternalInfoProperties properties, ExternalApiRuntimeService runtimeService) {
        this.properties = properties;
        this.runtimeService = runtimeService;
    }

    @Bean
    public LlmClient llmClient() {
        return new ManagedLlmClient(runtimeService, fallbackLlmClient());
    }

    private LlmClient fallbackLlmClient() {
        if ("openai-compatible".equalsIgnoreCase(properties.getLlmProvider())
                && StringUtils.hasText(properties.getLlmApiKey())) {
            return new OpenAiCompatibleLlmClient(properties);
        }
        return new MockLlmClient(properties);
    }
}
