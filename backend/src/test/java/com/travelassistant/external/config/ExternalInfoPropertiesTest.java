package com.travelassistant.external.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        classes = ExternalInfoPropertiesTest.Config.class,
        properties = {
                "external-info.weather-city-code-chengdu=510199",
                "external-info.amap-web-service-key=shared-amap-key",
                "external-info.llm-enabled=true",
                "external-info.llm-provider=openai-compatible",
                "external-info.llm-api-key=test-key",
                "external-info.llm-endpoint=https://llm.test/v1/chat/completions",
                "external-info.llm-model=travel-model",
                "external-info.llm-max-tokens=600",
                "external-info.weather-city-codes=南京:320100,苏州:320500,西安:610100,坏配置,成都:510199"
        }
)
class ExternalInfoPropertiesTest {
    @Autowired
    private ExternalInfoProperties properties;

    @Test
    void defaultLlmConfigPrefersChineseOpenAiCompatibleProvider() {
        ExternalInfoProperties defaults = new ExternalInfoProperties();

        assertEquals("deepseek", defaults.getLlmProvider());
        assertEquals("https://api.deepseek.com/chat/completions", defaults.getLlmEndpoint());
        assertEquals("deepseek-v4-flash", defaults.getLlmModel());
    }

    @Test
    void defaultConfigResolvesWeatherCityCodesWithoutBreakingContext() {
        assertEquals("510199", properties.resolveWeatherCityCode("成都"));
        assertEquals("500000", properties.resolveWeatherCityCode("重庆"));
        assertEquals("110000", properties.resolveWeatherCityCode("北京"));
        assertEquals("350200", properties.resolveWeatherCityCode("厦门"));
        assertEquals("330100", properties.resolveWeatherCityCode("杭州"));
    }

    @Test
    void unknownWeatherCityUsesDefaultCode() {
        assertEquals("510100", properties.resolveWeatherCityCode("未配置城市"));
    }

    @Test
    void resolvesConfiguredWeatherCityCodesAndSupportsCitySuffix() {
        assertEquals("320100", properties.resolveWeatherCityCode("南京"));
        assertEquals("320100", properties.resolveWeatherCityCode("南京市"));
        assertEquals("320500", properties.resolveWeatherCityCode("苏州"));
        assertEquals("610100", properties.resolveWeatherCityCode("西安市"));
    }

    @Test
    void resolvesWeatherCityCodeFromDestinationTextWithAttractionName() {
        assertEquals("310000", properties.resolveWeatherCityCode("上海迪士尼"));
        assertEquals("440100", properties.resolveWeatherCityCode("广州长隆"));
    }

    @Test
    void configuredWeatherCityCodesCanOverrideBuiltInCities() {
        assertEquals("510199", properties.resolveWeatherCityCode("成都"));
    }

    @Test
    void bindsLlmConfigWithoutBreakingContext() {
        assertEquals(true, properties.isLlmEnabled());
        assertEquals("openai-compatible", properties.getLlmProvider());
        assertEquals("test-key", properties.getLlmApiKey());
        assertEquals("https://llm.test/v1/chat/completions", properties.getLlmEndpoint());
        assertEquals("travel-model", properties.getLlmModel());
        assertEquals(600, properties.getLlmMaxTokens());
    }

    @Test
    void sharedAmapWebServiceKeyCanDriveWeatherMapAndSearchWhenSpecificKeysAreBlank() {
        assertEquals("shared-amap-key", properties.resolveWeatherApiKey());
        assertEquals("shared-amap-key", properties.resolveMapApiKey());
        assertEquals("shared-amap-key", properties.resolveSearchApiKey());
    }

    @SpringBootConfiguration
    @EnableConfigurationProperties(ExternalInfoProperties.class)
    static class Config {
    }
}
