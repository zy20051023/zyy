package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.MapRouteInfoDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

class AmapMapClientTest {
    @Test
    void getRouteGeocodesFirstTwoSpotsAndFormatsWalkingDistanceAndDuration() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setMapApiKey("test-key");
        properties.setMapGeoEndpoint("https://amap.test/v3/geocode/geo");
        properties.setMapWalkingEndpoint("https://amap.test/v3/direction/walking");
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AmapMapClient client = new AmapMapClient(properties, restTemplate);

        server.expect(requestTo(startsWith("https://amap.test/v3/geocode/geo")))
                .andExpect(queryParam("key", "test-key"))
                .andExpect(queryParam("address", "%E6%88%90%E9%83%BD%E5%B8%82%E5%AE%BD%E7%AA%84%E5%B7%B7%E5%AD%90"))
                .andExpect(queryParam("city", "%E6%88%90%E9%83%BD"))
                .andRespond(withSuccess(geocode("104.060000,30.670000"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://amap.test/v3/geocode/geo")))
                .andExpect(queryParam("key", "test-key"))
                .andExpect(queryParam("address", "%E6%88%90%E9%83%BD%E5%B8%82%E6%AD%A6%E4%BE%AF%E7%A5%A0"))
                .andExpect(queryParam("city", "%E6%88%90%E9%83%BD"))
                .andRespond(withSuccess(geocode("104.050000,30.650000"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://amap.test/v3/direction/walking")))
                .andExpect(queryParam("key", "test-key"))
                .andExpect(queryParam("origin", "104.060000,30.670000"))
                .andExpect(queryParam("destination", "104.050000,30.650000"))
                .andRespond(withSuccess(walkingRoute("2600", "2100"), MediaType.APPLICATION_JSON));

        MapRouteInfoDto route = client.getRoute(request(), List.of(spot("宽窄巷子"), spot("武侯祠"), spot("春熙路")));

        assertTrue(route.getSummary().contains("宽窄巷子 -> 武侯祠"));
        assertTrue(route.getSummary().contains("约 2.6 公里"));
        assertTrue(route.getSummary().contains("约 35 分钟"));
        assertFalse(route.isFallback());
        server.verify();
    }

    @Test
    void getRouteRequiresAtLeastTwoScenicSpots() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setMapApiKey("test-key");
        AmapMapClient client = new AmapMapClient(properties, new RestTemplate());

        try {
            client.getRoute(request(), List.of(spot("宽窄巷子")));
        } catch (IllegalArgumentException ex) {
            assertTrue(ex.getMessage().contains("至少需要两个景点"));
            return;
        }

        throw new AssertionError("Expected IllegalArgumentException");
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setCityTransport("步行优先");
        return request;
    }

    private TravelPlanDto.ScenicRecommendation spot(String name) {
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName(name);
        spot.setAddress("成都市" + name);
        return spot;
    }

    private String geocode(String location) {
        return "{"
                + "\"status\":\"1\","
                + "\"geocodes\":[{\"location\":\"" + location + "\"}]"
                + "}";
    }

    private String walkingRoute(String distance, String duration) {
        return "{"
                + "\"status\":\"1\","
                + "\"route\":{\"paths\":[{\"distance\":\"" + distance + "\",\"duration\":\"" + duration + "\"}]}"
                + "}";
    }
}
