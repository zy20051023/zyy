package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.dto.SearchInfoDto;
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
class ManagedSearchClientTest {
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
    void usesConfiguredGenericSearchEndpointForFirstTwoSpots() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ManagedSearchClient client = new ManagedSearchClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate),
                new FallbackSearchClient());
        createSearchConfig();

        server.expect(requestTo(startsWith("https://generic-search.test/poi")))
                .andExpect(queryParam("apiKey", "search-key"))
                .andExpect(queryParam("keywords", "SpotA"))
                .andExpect(queryParam("city", "Chengdu"))
                .andRespond(withSuccess(poi("SpotA POI", "AddressA", "BusinessA"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://generic-search.test/poi")))
                .andExpect(queryParam("apiKey", "search-key"))
                .andExpect(queryParam("keywords", "SpotB"))
                .andExpect(queryParam("city", "Chengdu"))
                .andRespond(withSuccess(poi("SpotB POI", "AddressB", "BusinessB"), MediaType.APPLICATION_JSON));

        SearchInfoDto searchInfo = client.getSearchInfo(request(), List.of(spot("SpotA"), spot("SpotB"), spot("SpotC")));

        assertEquals("generic-search", searchInfo.getProvider());
        assertEquals(2, searchInfo.getNotices().size());
        assertTrue(searchInfo.getNotices().get(0).contains("SpotA POI 位于 AddressA"));
        assertTrue(searchInfo.getNotices().get(1).contains("BusinessB"));
        assertFalse(searchInfo.isFallback());
        server.verify();
    }

    @Test
    void fallsBackWhenNoConfiguredSearchEndpointExists() {
        ManagedSearchClient client = new ManagedSearchClient(
                new ExternalApiRuntimeService(configRepository, endpointRepository, new RestTemplate()),
                new FallbackSearchClient());

        SearchInfoDto searchInfo = client.getSearchInfo(request(), List.of(spot("SpotA")));

        assertEquals("fallback-search", searchInfo.getProvider());
        assertTrue(searchInfo.isFallback());
    }

    private void createSearchConfig() {
        ExternalApiConfig config = new ExternalApiConfig();
        config.setAbilityType("search");
        config.setProvider("generic-search");
        config.setDisplayName("通用搜索");
        config.setEnabled(true);
        config.setPriority(1);
        ExternalApiConfig savedConfig = configRepository.save(config);

        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(savedConfig);
        endpoint.setEndpointType("poi-search");
        endpoint.setUrl("https://generic-search.test/poi");
        endpoint.setMethod("GET");
        endpoint.setAuthType("query-key");
        endpoint.setApiKey("search-key");
        endpoint.setKeyParamName("apiKey");
        endpoint.setRequestTemplate("{\"query\":{\"keywords\":\"{{spotName}}\",\"city\":\"{{city}}\"}}");
        endpoint.setResponseMapping("{\"poisPath\":\"pois\",\"namePath\":\"name\",\"addressPath\":\"address\","
                + "\"businessAreaPath\":\"business_area\"}");
        endpoint.setEnabled(true);
        endpointRepository.save(endpoint);
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("Chengdu");
        return request;
    }

    private TravelPlanDto.ScenicRecommendation spot(String name) {
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName(name);
        return spot;
    }

    private String poi(String name, String address, String businessArea) {
        return "{\"pois\":[{\"name\":\"" + name + "\",\"address\":\"" + address
                + "\",\"business_area\":\"" + businessArea + "\"}]}";
    }

    private static class FallbackSearchClient implements SearchClient {
        @Override
        public SearchInfoDto getSearchInfo(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> scenicSpots) {
            return new SearchInfoDto("fallback-search", List.of("fallback search"), true);
        }
    }
}
