package com.travelassistant.service;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import com.travelassistant.security.SecretCryptoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class DestinationResourceServiceTest {
    private final SecretCryptoService cryptoService = new SecretCryptoService();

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
    void loadUsesLegacyAmapPoiBeforeLocalSeedWhenSearchIsConfiguredInProperties() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("Chengdu")).thenReturn(List.of(
                new ScenicSpot("Chengdu", "Local Spot", "Culture", "Culture", "Chengdu", 0, 4.1, 60, 2, "Local")
        ));
        when(hotelRepo.findByCity("Chengdu")).thenReturn(List.of());
        when(foodRepo.findByCity("Chengdu")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(Map.of(
                "status", "1",
                "pois", List.of(Map.of(
                        "name", "Amap Spot",
                        "type", "Scenic;Spot",
                        "address", "Chengdu Test Address",
                        "location", "104.1,30.1",
                        "biz_ext", Map.of("rating", "4.8")
                ))
        ));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request("Chengdu"));

        assertEquals("Amap Spot", resources.getScenicSpots().get(0).getName());
        assertTrue(resources.isUsedExternalSearch());
    }

    @Test
    void loadUsesAdminManagedPoiSearchWhenLegacySearchPropertiesAreDisabled() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchEnabled(false);
        properties.setSearchProvider("mock");
        createManagedPoiSearchConfig();

        when(scenicRepo.findByCity("Nanyang")).thenReturn(List.of());
        when(hotelRepo.findByCity("Nanyang")).thenReturn(List.of());
        when(foodRepo.findByCity("Nanyang")).thenReturn(List.of());
        server.expect(requestTo(allOf(
                        org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text"),
                        containsString("keywords=%E6%99%AF%E7%82%B9")
                )))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[{\"name\":\"Wolonggang Cultural Park\","
                                + "\"type\":\"Scenic;Culture\",\"address\":\"Wolong Road, Nanyang\","
                                + "\"location\":\"112.512345,32.987654\",\"business_area\":\"Wolonggang\","
                                + "\"biz_ext\":{\"rating\":\"4.6\"}}]}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo,
                hotelRepo,
                foodRepo,
                properties,
                restTemplate,
                new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate)
        );

        DestinationResourceService.DestinationResources resources = service.load(request("Nanyang"));

        assertEquals("Wolonggang Cultural Park", resources.getScenicSpots().get(0).getName());
        assertEquals("112.512345,32.987654", resources.getScenicSpots().get(0).getLocation());
        assertTrue(resources.isExternalSearchAvailable());
        assertTrue(resources.isUsedExternalSearch());
        server.verify();
    }

    @Test
    void loadFallsBackToGenericScenicKeywordsWhenPreferenceSearchReturnsNoPois() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchEnabled(false);
        properties.setSearchProvider("mock");
        createManagedPoiSearchConfig();

        when(scenicRepo.findByCity("Nanyang")).thenReturn(List.of());
        when(hotelRepo.findByCity("Nanyang")).thenReturn(List.of());
        when(foodRepo.findByCity("Nanyang")).thenReturn(List.of());
        server.expect(requestTo(allOf(
                        org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text"),
                        containsString("keywords=%E6%99%AF%E7%82%B9")
                )))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[{\"name\":\"Nanyang Museum\","
                                + "\"type\":\"Scenic;Museum\",\"address\":\"Nanyang\","
                                + "\"location\":\"112.533333,33.000000\",\"biz_ext\":{\"rating\":\"4.5\"}}]}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo,
                hotelRepo,
                foodRepo,
                properties,
                restTemplate,
                new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate)
        );

        DestinationResourceService.DestinationResources resources = service.load(request("Nanyang"));

        assertEquals("Nanyang Museum", resources.getScenicSpots().get(0).getName());
        assertEquals("112.533333,33.000000", resources.getScenicSpots().get(0).getLocation());
        assertTrue(resources.isUsedExternalSearch());
        server.verify();
    }

    @Test
    void loadStartsScenicSearchWithTravelKeywordWhenPreferencesIncludeNonScenicTerms() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("mock");
        createManagedPoiSearchConfig();

        when(scenicRepo.findByCity("Nanyang")).thenReturn(List.of());
        when(hotelRepo.findByCity("Nanyang")).thenReturn(List.of());
        when(foodRepo.findByCity("Nanyang")).thenReturn(List.of());
        server.expect(requestTo(allOf(
                        org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text"),
                        containsString("keywords=%E6%99%AF%E7%82%B9")
                )))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[{\"name\":\"Nanyang Government Office\","
                                + "\"type\":\"Scenic;Culture\",\"address\":\"Nanyang\","
                                + "\"location\":\"112.537179,32.993625\"}]}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-managed-key"))
                .andExpect(queryParam("city", "Nanyang"))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo,
                hotelRepo,
                foodRepo,
                properties,
                restTemplate,
                new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate)
        );

        DestinationResourceService.DestinationResources resources = service.load(mixedPreferenceRequest("Nanyang"));

        assertEquals("Nanyang Government Office", resources.getScenicSpots().get(0).getName());
        assertEquals("112.537179,32.993625", resources.getScenicSpots().get(0).getLocation());
        server.verify();
    }

    private void createManagedPoiSearchConfig() {
        ExternalApiConfig config = new ExternalApiConfig();
        config.setAbilityType("amap-web-service");
        config.setProvider("amap");
        config.setDisplayName("Amap Web Service");
        config.setEnabled(true);
        config.setPriority(1);
        ExternalApiConfig savedConfig = configRepository.save(config);

        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(savedConfig);
        endpoint.setEndpointType("poi-search");
        endpoint.setUrl("https://amap.test/v3/place/text");
        endpoint.setMethod("GET");
        endpoint.setAuthType("query-key");
        endpoint.setApiKey(cryptoService.encrypt("amap-managed-key"));
        endpoint.setKeyParamName("key");
        endpoint.setRequestTemplate("{\"query\":{\"keywords\":\"{{keywords}}\",\"city\":\"{{city}}\"}}");
        endpoint.setResponseMapping("{\"itemsPath\":\"pois\",\"namePath\":\"name\",\"addressPath\":\"address\","
                + "\"locationPath\":\"location\",\"businessAreaPath\":\"business_area\"}");
        endpoint.setEnabled(true);
        endpointRepository.save(endpoint);
    }

    private TravelRequestDto request(String city) {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity(city);
        request.setDays(2);
        request.setPeopleCount(2);
        request.setPeopleType("couple");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setArrivalTransport("rail");
        request.setCityTransport("taxi");
        request.setTravelStyle("normal");
        request.setScenicPreferences(List.of("history"));
        request.setFoodPreference("local");
        request.setHotelPreference("comfort");
        return request;
    }

    private TravelRequestDto mixedPreferenceRequest(String city) {
        TravelRequestDto request = request(city);
        request.setScenicPreferences(List.of("历史文化", "拍照打卡", "美食"));
        return request;
    }
}
