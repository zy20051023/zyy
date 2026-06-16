package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.dto.MapRouteInfoDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class ManagedMapClientTest {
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
    void usesConfiguredGenericMapEndpointsForGeocodeAndWalkingRoute() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService runtimeService = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        ManagedMapClient client = new ManagedMapClient(runtimeService, new FallbackMapClient());
        createMapConfig("walking-route");

        server.expect(requestTo(startsWith("https://generic-map.test/geocode")))
                .andExpect(queryParam("key", "geo-key"))
                .andExpect(queryParam("city", "Chengdu"))
                .andExpect(queryParam("address", "AddressA"))
                .andRespond(withSuccess(geocode("104.060000,30.670000"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://generic-map.test/geocode")))
                .andExpect(queryParam("key", "geo-key"))
                .andExpect(queryParam("city", "Chengdu"))
                .andExpect(queryParam("address", "AddressB"))
                .andRespond(withSuccess(geocode("104.050000,30.650000"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://generic-map.test/walking")))
                .andExpect(queryParam("key", "route-key"))
                .andExpect(queryParam("origin", "104.060000,30.670000"))
                .andExpect(queryParam("destination", "104.050000,30.650000"))
                .andRespond(withSuccess(walkingRoute("2600", "2100"), MediaType.APPLICATION_JSON));

        MapRouteInfoDto route = client.getRoute(request(), List.of(spot("SpotA", "AddressA"), spot("SpotB", "AddressB")));

        assertEquals("generic-map", route.getProvider());
        assertTrue(route.getSummary().contains("SpotA -> SpotB"));
        assertTrue(route.getSummary().contains("约 2.6 公里"));
        assertTrue(route.getSummary().contains("约 35 分钟"));
        assertFalse(route.isFallback());
        server.verify();
    }

    @Test
    void keepsUsingLegacyRouteEndpointTypeSavedBeforePresetRename() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService runtimeService = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        ManagedMapClient client = new ManagedMapClient(runtimeService, new FallbackMapClient());
        createMapConfig("route");

        server.expect(requestTo(startsWith("https://generic-map.test/geocode")))
                .andExpect(queryParam("key", "geo-key"))
                .andRespond(withSuccess(geocode("104.060000,30.670000"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://generic-map.test/geocode")))
                .andExpect(queryParam("key", "geo-key"))
                .andRespond(withSuccess(geocode("104.050000,30.650000"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://generic-map.test/walking")))
                .andExpect(queryParam("key", "route-key"))
                .andRespond(withSuccess(walkingRoute("2600", "2100"), MediaType.APPLICATION_JSON));

        MapRouteInfoDto route = client.getRoute(request(), List.of(spot("SpotA", "AddressA"), spot("SpotB", "AddressB")));

        assertEquals("generic-map", route.getProvider());
        assertFalse(route.isFallback());
        server.verify();
    }

    @Test
    void fallsBackWhenNoConfiguredMapEndpointExists() {
        ManagedMapClient client = new ManagedMapClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, new RestTemplate()),
                new FallbackMapClient());

        MapRouteInfoDto route = client.getRoute(request(), List.of(spot("SpotA", "AddressA"), spot("SpotB", "AddressB")));

        assertEquals("fallback", route.getProvider());
        assertTrue(route.isFallback());
    }

    private void createMapConfig(String routeEndpointType) {
        ExternalApiConfig config = new ExternalApiConfig();
        config.setAbilityType("map");
        config.setProvider("generic-map");
        config.setDisplayName("通用地图");
        config.setEnabled(true);
        config.setPriority(1);
        ExternalApiConfig savedConfig = configRepository.save(config);
        createEndpoint(savedConfig, "geocode", "https://generic-map.test/geocode", "geo-key",
                "{\"query\":{\"city\":\"{{city}}\",\"address\":\"{{spotAddress}}\"}}",
                "{\"locationPath\":\"geocodes[0].location\"}");
        createEndpoint(savedConfig, routeEndpointType, "https://generic-map.test/walking", "route-key",
                "{\"query\":{\"origin\":\"{{origin}}\",\"destination\":\"{{destination}}\"}}",
                "{\"distancePath\":\"route.paths[0].distance\",\"durationPath\":\"route.paths[0].duration\"}");
    }

    private void createEndpoint(ExternalApiConfig config, String endpointType, String url, String apiKey,
                                String requestTemplate, String responseMapping) {
        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(config);
        endpoint.setEndpointType(endpointType);
        endpoint.setUrl(url);
        endpoint.setMethod("GET");
        endpoint.setAuthType("query-key");
        endpoint.setApiKey(apiKey);
        endpoint.setKeyParamName("key");
        endpoint.setRequestTemplate(requestTemplate);
        endpoint.setResponseMapping(responseMapping);
        endpoint.setEnabled(true);
        endpointRepository.save(endpoint);
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("Chengdu");
        request.setCityTransport("walking");
        return request;
    }

    private TravelPlanDto.ScenicRecommendation spot(String name, String address) {
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName(name);
        spot.setAddress(address);
        return spot;
    }

    private String geocode(String location) {
        return "{\"status\":\"1\",\"geocodes\":[{\"location\":\"" + location + "\"}]}";
    }

    private String walkingRoute(String distance, String duration) {
        return "{\"status\":\"1\",\"route\":{\"paths\":[{\"distance\":\"" + distance + "\",\"duration\":\"" + duration + "\"}]}}";
    }

    private static class FallbackMapClient implements MapClient {
        @Override
        public MapRouteInfoDto getRoute(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
            return new MapRouteInfoDto("fallback", "fallback route", true);
        }
    }
}
