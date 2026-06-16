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
import com.travelassistant.planning.candidate.PlaceCandidate;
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
import java.net.URLDecoder;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentCaptor.forClass;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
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
    void loadSearchesSpecificScenicNeedBeforeGenericScenicKeywords() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("上海")).thenReturn(List.of());
        when(hotelRepo.findByCity("上海")).thenReturn(List.of());
        when(foodRepo.findByCity("上海")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of(Map.of(
                        "name", "上海迪士尼乐园",
                        "type", "风景名胜;主题乐园",
                        "address", "浦东新区川沙新镇",
                        "location", "121.667917,31.149712"
                ))),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of())
        );
        TravelRequestDto request = request("上海");
        request.setSpecialNeeds("想去迪士尼公园，其他随意");

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request);

        ArgumentCaptor<URI> uriCaptor = forClass(URI.class);
        verify(restTemplate, atLeastOnce()).getForObject(uriCaptor.capture(), eq(Map.class));
        String firstUrl = URLDecoder.decode(uriCaptor.getAllValues().get(0).toString(), StandardCharsets.UTF_8);
        assertTrue(firstUrl.contains("keywords=迪士尼"), "specific scenic need should be searched before generic scenic keywords: " + firstUrl);
        assertEquals("上海迪士尼乐园", resources.getScenicSpots().get(0).getName());
    }

    @Test
    void loadSearchesNamedScenicNeedWithoutKnownBrandBeforeGenericKeywords() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("洛阳")).thenReturn(List.of());
        when(hotelRepo.findByCity("洛阳")).thenReturn(List.of());
        when(foodRepo.findByCity("洛阳")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of(Map.of(
                        "name", "隋唐洛阳城应天门遗址博物馆",
                        "type", "风景名胜;博物馆",
                        "address", "洛阳市老城区",
                        "location", "112.453789,34.683922"
                ))),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of())
        );
        TravelRequestDto request = request("洛阳");
        request.setSpecialNeeds("想去应天门，其他随意");

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request);

        ArgumentCaptor<URI> uriCaptor = forClass(URI.class);
        verify(restTemplate, atLeastOnce()).getForObject(uriCaptor.capture(), eq(Map.class));
        String firstUrl = URLDecoder.decode(uriCaptor.getAllValues().get(0).toString(), StandardCharsets.UTF_8);
        assertTrue(firstUrl.contains("keywords=应天门"), "named scenic need should be searched before generic scenic keywords: " + firstUrl);
        assertEquals("隋唐洛阳城应天门遗址博物馆", resources.getScenicSpots().get(0).getName());
    }

    @Test
    void externalScenicPoiDoesNotTreatBizExtCostAsConfirmedTicketPrice() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("Luoyang")).thenReturn(List.of());
        when(hotelRepo.findByCity("Luoyang")).thenReturn(List.of());
        when(foodRepo.findByCity("Luoyang")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(Map.of(
                "status", "1",
                "pois", List.of(Map.of(
                        "name", "Longmen Grottoes",
                        "type", "Scenic;Culture",
                        "address", "Luoyang",
                        "location", "112.47,34.56",
                        "biz_ext", Map.of("rating", "4.9", "cost", "90")
                ))
        ));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request("Luoyang"));

        assertEquals(0, resources.getScenicSpots().get(0).getTicketPrice());
        assertEquals("UNKNOWN", resources.getScenicSpots().get(0).getTicketPriceStatus());
    }

    @Test
    void paidExternalScenicPoiDoesNotTreatZeroCostAsFreeTicket() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("Luoyang")).thenReturn(List.of());
        when(hotelRepo.findByCity("Luoyang")).thenReturn(List.of());
        when(foodRepo.findByCity("Luoyang")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(Map.of(
                "status", "1",
                "pois", List.of(Map.of(
                        "name", "Longmen Grottoes",
                        "type", "Scenic;Culture",
                        "address", "Luoyang",
                        "location", "112.47,34.56",
                        "biz_ext", Map.of("rating", "4.9", "cost", "0")
                ))
        ));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request("Luoyang"));

        assertEquals(0, resources.getScenicSpots().get(0).getTicketPrice());
        assertEquals("UNKNOWN", resources.getScenicSpots().get(0).getTicketPriceStatus());
    }

    @Test
    void freeExternalParkKeepsZeroTicketPrice() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("Zhengzhou")).thenReturn(List.of());
        when(hotelRepo.findByCity("Zhengzhou")).thenReturn(List.of());
        when(foodRepo.findByCity("Zhengzhou")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(Map.of(
                "status", "1",
                "pois", List.of(Map.of(
                        "name", "Zijingshan Park",
                        "type", "Scenic;Park",
                        "address", "Zhengzhou",
                        "location", "113.68,34.76",
                        "biz_ext", Map.of("rating", "4.3", "cost", "0")
                ))
        ));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request("Zhengzhou"));

        assertEquals(0, resources.getScenicSpots().get(0).getTicketPrice());
        assertEquals("UNKNOWN", resources.getScenicSpots().get(0).getTicketPriceStatus());
    }

    @Test
    void loadBuildsUnifiedPlaceCandidatesForExternalResources() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("成都")).thenReturn(List.of());
        when(hotelRepo.findByCity("成都")).thenReturn(List.of());
        when(foodRepo.findByCity("成都")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of(Map.of(
                        "id", "scenic-1",
                        "name", "成都博物馆",
                        "type", "风景名胜;博物馆",
                        "address", "青羊区小河街1号",
                        "location", "104.063,30.659",
                        "business_area", "天府广场",
                        "biz_ext", Map.of("rating", "4.8")
                ))),
                Map.of("status", "1", "pois", List.of(Map.of(
                        "id", "hotel-1",
                        "name", "成都中心酒店",
                        "type", "住宿服务;酒店",
                        "business_area", "天府广场",
                        "location", "104.065,30.661",
                        "biz_ext", Map.of("rating", "4.6")
                ))),
                Map.of("status", "1", "pois", List.of(Map.of(
                        "id", "food-1",
                        "name", "老成都川菜馆",
                        "type", "餐饮服务;川菜",
                        "business_area", "宽窄巷子",
                        "location", "104.055,30.667",
                        "biz_ext", Map.of("rating", "4.7")
                )))
        );

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request("成都"));

        List<PlaceCandidate> candidates = resources.getPlaceCandidates();
        assertEquals(3, candidates.size());
        assertTrue(candidates.stream().anyMatch(candidate -> "scenic-1".equals(candidate.getCandidateId()) && "SCENIC".equals(candidate.getPlaceType())));
        assertTrue(candidates.stream().anyMatch(candidate -> "hotel-1".equals(candidate.getCandidateId()) && "HOTEL".equals(candidate.getPlaceType())));
        assertTrue(candidates.stream().anyMatch(candidate -> "food-1".equals(candidate.getCandidateId()) && "FOOD".equals(candidate.getPlaceType())));
        assertFalse(candidates.stream().anyMatch(candidate -> candidate.getPriceInfo() == null));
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
