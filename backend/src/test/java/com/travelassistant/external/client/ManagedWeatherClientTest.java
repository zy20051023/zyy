package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class ManagedWeatherClientTest {
    @Autowired
    private ExternalApiConfigRepository configRepository;

    @Autowired
    private ExternalApiEndpointRepository endpointRepository;

    @BeforeEach
    void cleanExternalApiConfig() {
        endpointRepository.deleteAll();
        configRepository.deleteAll();
    }

    @Test
    void usesConfiguredGenericWeatherEndpoint() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ManagedWeatherClient client = new ManagedWeatherClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate),
                new FallbackWeatherClient());
        createWeatherConfig();

        server.expect(requestTo(startsWith("https://generic-weather.test/live")))
                .andExpect(queryParam("token", "weather-key"))
                .andExpect(queryParam("city", "Chengdu"))
                .andRespond(withSuccess("{\"live\":{\"city\":\"成都\",\"weather\":\"晴\",\"temperature\":\"28\","
                        + "\"winddirection\":\"东\",\"windpower\":\"3\",\"reporttime\":\"2026-06-06 13:00:00\"}}",
                        MediaType.APPLICATION_JSON));

        WeatherInfoDto weather = client.getWeather(request());

        assertEquals("generic-weather", weather.getProvider());
        assertTrue(weather.getSummary().contains("成都实时天气：晴"));
        assertTrue(weather.getSummary().contains("气温 28℃"));
        assertFalse(weather.isFallback());
        server.verify();
    }

    @Test
    void fallsBackWhenNoConfiguredWeatherEndpointExists() {
        ManagedWeatherClient client = new ManagedWeatherClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, new RestTemplate()),
                new FallbackWeatherClient());

        WeatherInfoDto weather = client.getWeather(request());

        assertEquals("fallback-weather", weather.getProvider());
        assertTrue(weather.isFallback());
    }

    @Test
    void sendsResolvedCityCodeForAmapWeatherTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ManagedWeatherClient client = new ManagedWeatherClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate),
                new FallbackWeatherClient());
        createAmapWeatherConfig();

        server.expect(requestTo(startsWith("https://amap.test/v3/weather/weatherInfo")))
                .andExpect(queryParam("key", "amap-web-key"))
                .andExpect(queryParam("city", "510100"))
                .andExpect(queryParam("extensions", "base"))
                .andRespond(withSuccess("{\"lives\":[{\"city\":\"成都\",\"weather\":\"多云\",\"temperature\":\"26\","
                        + "\"winddirection\":\"南\",\"windpower\":\"2\",\"reporttime\":\"2026-06-08 20:00:00\"}]}",
                        MediaType.APPLICATION_JSON));

        WeatherInfoDto weather = client.getWeather(chengduRequest());

        assertEquals("amap", weather.getProvider());
        assertTrue(weather.getSummary().contains("成都实时天气：多云"));
        assertFalse(weather.isFallback());
        server.verify();
    }

    private void createWeatherConfig() {
        ExternalApiConfig config = new ExternalApiConfig();
        config.setAbilityType("weather");
        config.setProvider("generic-weather");
        config.setDisplayName("通用天气");
        config.setEnabled(true);
        config.setPriority(1);
        ExternalApiConfig savedConfig = configRepository.save(config);

        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(savedConfig);
        endpoint.setEndpointType("weather-live");
        endpoint.setUrl("https://generic-weather.test/live");
        endpoint.setMethod("GET");
        endpoint.setAuthType("query-key");
        endpoint.setApiKey("weather-key");
        endpoint.setKeyParamName("token");
        endpoint.setRequestTemplate("{\"query\":{\"city\":\"{{city}}\"}}");
        endpoint.setResponseMapping("{\"cityPath\":\"live.city\",\"weatherPath\":\"live.weather\","
                + "\"temperaturePath\":\"live.temperature\",\"windDirectionPath\":\"live.winddirection\","
                + "\"windPowerPath\":\"live.windpower\",\"reportTimePath\":\"live.reporttime\"}");
        endpoint.setEnabled(true);
        endpointRepository.save(endpoint);
    }

    private void createAmapWeatherConfig() {
        ExternalApiConfig config = new ExternalApiConfig();
        config.setAbilityType("weather");
        config.setProvider("amap");
        config.setDisplayName("高德 Web 服务");
        config.setEnabled(true);
        config.setPriority(1);
        ExternalApiConfig savedConfig = configRepository.save(config);

        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(savedConfig);
        endpoint.setEndpointType("weather-live");
        endpoint.setUrl("https://amap.test/v3/weather/weatherInfo");
        endpoint.setMethod("GET");
        endpoint.setAuthType("query-key");
        endpoint.setApiKey("amap-web-key");
        endpoint.setKeyParamName("key");
        endpoint.setRequestTemplate("{\"query\":{\"city\":\"{{cityCode}}\",\"extensions\":\"base\"}}");
        endpoint.setResponseMapping("{\"cityPath\":\"lives[0].city\",\"weatherPath\":\"lives[0].weather\","
                + "\"temperaturePath\":\"lives[0].temperature\",\"windDirectionPath\":\"lives[0].winddirection\","
                + "\"windPowerPath\":\"lives[0].windpower\",\"reportTimePath\":\"lives[0].reporttime\"}");
        endpoint.setEnabled(true);
        endpointRepository.save(endpoint);
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("Chengdu");
        request.setStartDate("2026-07-01");
        return request;
    }

    private TravelRequestDto chengduRequest() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setStartDate("2026-07-01");
        return request;
    }

    private static class FallbackWeatherClient implements WeatherClient {
        @Override
        public WeatherInfoDto getWeather(TravelRequestDto request) {
            return new WeatherInfoDto("fallback-weather", "fallback weather", true);
        }
    }
}
