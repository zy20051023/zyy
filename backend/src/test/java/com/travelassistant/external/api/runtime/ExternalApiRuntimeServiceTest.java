package com.travelassistant.external.api.runtime;

import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.security.SecretCryptoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class ExternalApiRuntimeServiceTest {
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
    void invokesEnabledGetEndpointWithRenderedQueryAndQueryKeyAuth() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        createEndpoint("map", "generic-map", "geocode", "https://generic-map.test/geocode", "query-key",
                "runtime-key", "ak", "{\"query\":{\"city\":\"{{city}}\",\"address\":\"{{spotAddress}}\"}}",
                "{\"locationPath\":\"geocodes[0].location\"}");

        server.expect(requestTo(startsWith("https://generic-map.test/geocode")))
                .andExpect(queryParam("ak", "runtime-key"))
                .andExpect(queryParam("city", "Chengdu"))
                .andExpect(queryParam("address", "AddressA"))
                .andRespond(withSuccess("{\"status\":\"1\",\"geocodes\":[{\"location\":\"104.1,30.1\"}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invoke("map", "geocode",
                Map.of("city", "Chengdu", "spotAddress", "AddressA"));

        assertEquals("generic-map", result.getProvider());
        assertEquals("104.1,30.1", result.readMapping("locationPath").orElse(""));
        server.verify();
    }

    @Test
    void invokesSpecificEndpointForAdminTestWithVariablesAndPreview() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        ExternalApiEndpoint endpoint = createEndpoint("map", "generic-map-test", "geocode",
                "https://generic-map.test/admin-geocode", "query-key", "admin-test-key", "ak",
                "{\"query\":{\"city\":\"{{city}}\",\"address\":\"{{spotAddress}}\"}}",
                "{\"locationPath\":\"geocodes[0].location\"}");
        Long configId = endpoint.getConfig().getId();

        server.expect(requestTo(startsWith("https://generic-map.test/admin-geocode")))
                .andExpect(queryParam("ak", "admin-test-key"))
                .andExpect(queryParam("city", "Chengdu"))
                .andExpect(queryParam("address", "AddressA"))
                .andRespond(withSuccess("{\"status\":\"1\",\"geocodes\":[{\"location\":\"104.1,30.1\"}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invokeEndpointForTest(configId, endpoint.getId(),
                Map.of("city", "Chengdu", "spotAddress", "AddressA"));

        assertEquals("generic-map-test", result.getProvider());
        assertEquals("geocode", result.getEndpointType());
        assertEquals(200, result.getStatusCode());
        assertEquals("104.1,30.1", result.readMapping("locationPath").orElse(""));
        assertTrue(result.getResponsePreview().contains("geocodes"));
        server.verify();
    }

    @Test
    void invokesBearerEndpointForAdminTestWithAuthorizationHeader() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        ExternalApiEndpoint endpoint = createEndpoint("llm", "openai-compatible", "chat-completions",
                "https://llm.example.test/chat/completions", "bearer", "llm-test-key", "Authorization",
                "{\"model\":\"demo-model\",\"messages\":[{\"role\":\"user\",\"content\":\"{{prompt}}\"}]}",
                "{\"contentPath\":\"choices[0].message.content\"}", "POST");
        Long configId = endpoint.getConfig().getId();

        server.expect(requestTo("https://llm.example.test/chat/completions"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer llm-test-key"))
                .andExpect(content().json("{\"model\":\"demo-model\",\"messages\":[{\"role\":\"user\",\"content\":\"hello\"}]}"))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invokeEndpointForTest(configId, endpoint.getId(),
                Map.of("prompt", "hello"));

        assertEquals("ok", result.readMapping("contentPath").orElse(""));
        server.verify();
    }

    @Test
    void stripsBearerPrefixWhenAdminPastesFullAuthorizationValue() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        ExternalApiEndpoint endpoint = createEndpoint("llm", "openai-compatible", "chat-completions",
                "https://llm.example.test/chat/completions", "bearer", "Bearer llm-test-key", "Authorization",
                "{\"model\":\"demo-model\",\"messages\":[{\"role\":\"user\",\"content\":\"{{prompt}}\"}]}",
                "{\"contentPath\":\"choices[0].message.content\"}", "POST");
        Long configId = endpoint.getConfig().getId();

        server.expect(requestTo("https://llm.example.test/chat/completions"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer llm-test-key"))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invokeEndpointForTest(configId, endpoint.getId(),
                Map.of("prompt", "hello"));

        assertEquals("ok", result.readMapping("contentPath").orElse(""));
        server.verify();
    }


    @Test
    void invokesHeaderKeyEndpointWithConfiguredHeaderName() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        createEndpoint("search", "custom-search", "poi-search", "https://search.example.test/poi",
                "header-key", "header-test-key", "X-API-Key",
                "{\"query\":{\"keyword\":\"{{spotName}}\"}}",
                "{\"itemsPath\":\"items\"}");

        server.expect(requestTo(startsWith("https://search.example.test/poi")))
                .andExpect(header("X-API-Key", "header-test-key"))
                .andExpect(queryParam("keyword", "Museum"))
                .andRespond(withSuccess("{\"items\":[{\"name\":\"Museum\"}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invoke("search", "poi-search", Map.of("spotName", "Museum"));

        assertTrue(result.readMappingObject("itemsPath").isPresent());
        server.verify();
    }

    @Test
    void fallsBackToUnifiedAmapWebServiceConfigForWeatherAbility() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        createEndpoint("amap-web-service", "amap", "weather-live", "https://amap.test/v3/weather/weatherInfo",
                "query-key", "amap-web-key", "key",
                "{\"query\":{\"city\":\"{{cityCode}}\",\"extensions\":\"base\"}}",
                "{\"weatherPath\":\"lives[0].weather\"}");

        assertTrue(service.findEndpoint("weather", "weather-live").isPresent());

        server.expect(requestTo(startsWith("https://amap.test/v3/weather/weatherInfo")))
                .andExpect(queryParam("key", "amap-web-key"))
                .andExpect(queryParam("city", "410100"))
                .andExpect(queryParam("extensions", "base"))
                .andRespond(withSuccess("{\"status\":\"1\",\"lives\":[{\"weather\":\"晴\"}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invoke("weather", "weather-live",
                Map.of("cityCode", "410100"));

        assertEquals("amap", result.getProvider());
        assertEquals("晴", result.readMapping("weatherPath").orElse(""));
        server.verify();
    }

    @Test
    void mapsListItemFieldsRelativeToItemsPathForAdminTests() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        ExternalApiEndpoint endpoint = createEndpoint("map", "amap", "poi-search", "https://amap.test/v3/place/text",
                "query-key", "amap-key", "key",
                "{\"query\":{\"keywords\":\"{{spotName}}\",\"city\":\"{{city}}\"}}",
                "{\"itemsPath\":\"pois\",\"namePath\":\"name\",\"addressPath\":\"address\","
                        + "\"businessAreaPath\":\"business_area\"}");
        Long configId = endpoint.getConfig().getId();

        server.expect(requestTo(startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-key"))
                .andExpect(queryParam("keywords", "SpotA"))
                .andExpect(queryParam("city", "Chengdu"))
                .andRespond(withSuccess("{\"pois\":[{\"name\":\"SpotA POI\",\"address\":\"AddressA\","
                                + "\"business_area\":\"BusinessA\"}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invokeEndpointForTest(configId, endpoint.getId(),
                Map.of("spotName", "SpotA", "city", "Chengdu"));
        Map<String, Object> mappedFields = result.getMappedFields();

        assertEquals("SpotA POI", mappedFields.get("namePath"));
        assertEquals("AddressA", mappedFields.get("addressPath"));
        assertEquals("BusinessA", mappedFields.get("businessAreaPath"));
        server.verify();
    }

    @Test
    void skipsMissingListItemFieldsWhenItemsPathIsPresentForAdminTests() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);
        ExternalApiEndpoint endpoint = createEndpoint("map", "amap", "poi-search", "https://amap.test/v3/place/text",
                "query-key", "amap-key", "key",
                "{\"query\":{\"keywords\":\"{{spotName}}\",\"city\":\"{{city}}\"}}",
                "{\"itemsPath\":\"pois\",\"namePath\":\"name\",\"addressPath\":\"address\","
                        + "\"businessAreaPath\":\"business_area\"}");
        Long configId = endpoint.getConfig().getId();

        server.expect(requestTo(startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "amap-key"))
                .andExpect(queryParam("keywords", "SpotA"))
                .andExpect(queryParam("city", "Chengdu"))
                .andRespond(withSuccess("{\"pois\":[{\"name\":\"SpotA POI\",\"address\":\"AddressA\"}]}",
                        MediaType.APPLICATION_JSON));

        ExternalApiInvocationResult result = service.invokeEndpointForTest(configId, endpoint.getId(),
                Map.of("spotName", "SpotA", "city", "Chengdu"));
        Map<String, Object> mappedFields = result.getMappedFields();

        assertEquals("SpotA POI", mappedFields.get("namePath"));
        assertEquals("AddressA", mappedFields.get("addressPath"));
        assertFalse(mappedFields.containsKey("businessAreaPath"));
        server.verify();
    }

    @Test
    void returnsEmptyWhenAbilityHasNoEnabledConfig() {
        RestTemplate restTemplate = new RestTemplate();
        ExternalApiRuntimeService service = new ExternalApiRuntimeService(configRepository, endpointRepository, restTemplate);

        assertTrue(service.findEndpoint("map", "geocode").isEmpty());
    }

    private ExternalApiEndpoint createEndpoint(String abilityType, String provider, String endpointType, String url,
                                               String authType, String apiKey, String keyParamName,
                                               String requestTemplate, String responseMapping) {
        return createEndpoint(abilityType, provider, endpointType, url, authType, apiKey, keyParamName,
                requestTemplate, responseMapping, "GET");
    }

    private ExternalApiEndpoint createEndpoint(String abilityType, String provider, String endpointType, String url,
                                               String authType, String apiKey, String keyParamName,
                                               String requestTemplate, String responseMapping, String method) {
        ExternalApiConfig config = new ExternalApiConfig();
        config.setAbilityType(abilityType);
        config.setProvider(provider);
        config.setDisplayName(provider);
        config.setEnabled(true);
        config.setPriority(1);
        ExternalApiConfig savedConfig = configRepository.save(config);

        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(savedConfig);
        endpoint.setEndpointType(endpointType);
        endpoint.setUrl(url);
        endpoint.setMethod(method);
        endpoint.setAuthType(authType);
        endpoint.setApiKey(cryptoService.encrypt(apiKey));
        endpoint.setKeyParamName(keyParamName);
        endpoint.setRequestTemplate(requestTemplate);
        endpoint.setResponseMapping(responseMapping);
        endpoint.setEnabled(true);
        return endpointRepository.save(endpoint);
    }
}
