package com.travelassistant.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdminExternalApiConfigControllerTest {
    private static final String ADMIN_TOKEN = "test-admin-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ExternalApiRuntimeService runtimeService;

    @Autowired
    private ExternalApiEndpointRepository endpointRepository;

    @Test
    void externalApiConfigCrudRetainsIndependentEndpointKeysAndMasksResponse() throws Exception {
        Long configId = createConfig("map", "amap-crud", "楂樺痉鍦板浘 CRUD", false);

        String geocodeResponse = mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("geocode", "geo-secret", "https://api.example.test/geocode")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endpointType").value("geocode"))
                .andExpect(jsonPath("$.maskedApiKey").value("geo****cret"))
                .andExpect(jsonPath("$.apiKey").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long endpointId = objectMapper.readTree(geocodeResponse).get("id").asLong();
        String storedGeocodeKey = endpointRepository.findById(endpointId).orElseThrow().getApiKey();
        assertTrue(storedGeocodeKey.startsWith("enc:"));
        assertNotEquals("geo-secret", storedGeocodeKey);

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("walking-route", "route-secret", "https://api.example.test/walking")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedApiKey").value("rout****cret"));

        mockMvc.perform(put("/api/admin/external-api-configs/" + configId + "/endpoints/" + endpointId)
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("geocode", "", "https://api.example.test/geocode-updated")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://api.example.test/geocode-updated"))
                .andExpect(jsonPath("$.maskedApiKey").value("geo****cret"))
                .andExpect(jsonPath("$.apiKey").doesNotExist());
        assertEquals(storedGeocodeKey, endpointRepository.findById(endpointId).orElseThrow().getApiKey());

        mockMvc.perform(get("/api/admin/external-api-configs/" + configId)
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endpoints.length()").value(2))
                .andExpect(jsonPath("$.endpoints[0].apiKey").doesNotExist());

        mockMvc.perform(delete("/api/admin/external-api-configs/" + configId + "/endpoints/" + endpointId)
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isNoContent());
    }

    @Test
    void externalApiEndpointPreservesCaseSensitiveUrlPath() throws Exception {
        Long configId = createConfig("amap-web-service", "amap-url-case", "Amap URL case", false);

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("weather-live", "weather-secret",
                                "https://restapi.amap.com/v3/weather/weatherInfo")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("https://restapi.amap.com/v3/weather/weatherInfo"));
    }

    @Test
    void externalApiEndpointRejectsDiagnosticMessageAsApiKey() throws Exception {
        Long configId = createConfig("llm", "deepseek-invalid-key", "DeepSeek invalid key", false);

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"endpointType\":\"chat-completions\","
                                + "\"url\":\"https://api.deepseek.com/chat/completions\","
                                + "\"method\":\"POST\","
                                + "\"authType\":\"bearer\","
                                + "\"apiKey\":\"杩炴帴澶辫触锛?/1 椤硅兘鍔涘彲鐢ㄣ€傝繙绋嬭繑鍥烇細Authorization Required.\","
                                + "\"keyParamName\":\"Authorization\","
                                + "\"requestTemplate\":\"{\\\"body\\\":{\\\"model\\\":\\\"deepseek-v4-flash\\\",\\\"messages\\\":[{\\\"role\\\":\\\"user\\\",\\\"content\\\":\\\"{{prompt}}\\\"}]}}\","
                                + "\"responseMapping\":\"{\\\"contentPath\\\":\\\"choices[0].message.content\\\"}\","
                                + "\"enabled\":true"
                                + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enablingConfigDisablesOtherConfigWithSameAbilityType() throws Exception {
        Long firstConfigId = createConfig("weather", "amap-weather-enable", "楂樺痉澶╂皵", false);
        Long secondConfigId = createConfig("weather", "baidu-weather-enable", "鐧惧害澶╂皵", false);

        mockMvc.perform(patch("/api/admin/external-api-configs/" + firstConfigId + "/enable")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));

        mockMvc.perform(patch("/api/admin/external-api-configs/" + secondConfigId + "/enable")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));

        mockMvc.perform(get("/api/admin/external-api-configs/" + firstConfigId)
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get("/api/admin/external-api-configs/" + secondConfigId)
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void endpointTestAcceptsVariablesAndReturnsRuntimeResultWithoutApiKey() throws Exception {
        Long configId = createConfig("map", "generic-map-test", "Generic map test", false);
        String endpointResponse = mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("geocode", "admin-test-secret", "https://api.example.test/geocode")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long endpointId = objectMapper.readTree(endpointResponse).get("id").asLong();
        ExternalApiEndpoint runtimeEndpoint = new ExternalApiEndpoint();
        runtimeEndpoint.setEndpointType("geocode");
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(endpointId), anyMap()))
                .thenReturn(new ExternalApiInvocationResult(
                        "generic-map-test",
                        runtimeEndpoint,
                        Map.of("status", "1", "geocodes", List.of(Map.of("location", "104.1,30.1"))),
                        Map.of("locationPath", "geocodes[0].location"),
                        200));

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints/" + endpointId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"city\":\"Chengdu\",\"spotAddress\":\"AddressA\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.provider").value("generic-map-test"))
                .andExpect(jsonPath("$.endpointType").value("geocode"))
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.durationMs").value(greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.responsePreview").value(containsString("geocodes")))
                .andExpect(jsonPath("$.mappedFields.locationPath").value("104.1,30.1"))
                .andExpect(jsonPath("$.apiKey").doesNotExist());
    }

    @Test
    void endpointTestReturnsFailureWhenResponseMappingCannotBeRead() throws Exception {
        Long configId = createConfig("map", "generic-map-mapping-failure", "Generic map mapping failure", false);
        String endpointResponse = mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("geocode", "admin-test-secret", "https://api.example.test/geocode")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long endpointId = objectMapper.readTree(endpointResponse).get("id").asLong();
        ExternalApiEndpoint runtimeEndpoint = new ExternalApiEndpoint();
        runtimeEndpoint.setEndpointType("geocode");
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(endpointId), anyMap()))
                .thenReturn(new ExternalApiInvocationResult(
                        "generic-map-mapping-failure",
                        runtimeEndpoint,
                        Map.of("status", "1", "geocodes", List.of(Map.of("location", "104.1,30.1"))),
                        Map.of("locationPath", "geocodes[0].missing"),
                        200));

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints/" + endpointId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"city\":\"Chengdu\",\"spotAddress\":\"AddressA\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.provider").value("generic-map-mapping-failure"))
                .andExpect(jsonPath("$.endpointType").value("geocode"))
                .andExpect(jsonPath("$.message").value(containsString("Response mapping failed")))
                .andExpect(jsonPath("$.message").value(containsString("locationPath")))
                .andExpect(jsonPath("$.apiKey").doesNotExist());
    }

    @Test
    void endpointTestReportsAmapBusinessErrorBeforeResponseMapping() throws Exception {
        Long configId = createConfig("amap-web-service", "amap", "楂樺痉 Web 鏈嶅姟", false);
        String endpointResponse = mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("weather-live", "amap-test-secret", "https://restapi.amap.com/v3/weather/weatherInfo")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long endpointId = objectMapper.readTree(endpointResponse).get("id").asLong();
        ExternalApiEndpoint runtimeEndpoint = new ExternalApiEndpoint();
        runtimeEndpoint.setEndpointType("weather-live");
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(endpointId), anyMap()))
                .thenReturn(new ExternalApiInvocationResult(
                        "amap",
                        runtimeEndpoint,
                        Map.of("status", "0", "info", "INVALID_USER_KEY", "infocode", "10001"),
                        Map.of("weatherPath", "lives[0].weather"),
                        200));

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints/" + endpointId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"cityCode\":\"510100\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.provider").value("amap"))
                .andExpect(jsonPath("$.endpointType").value("weather-live"))
                .andExpect(jsonPath("$.message").value(containsString("高德接口返回错误")))
                .andExpect(jsonPath("$.message").value(containsString("INVALID_USER_KEY")))
                .andExpect(jsonPath("$.message").value(containsString("10001")))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(containsString("Response mapping failed"))));
    }

    @Test
    void configTestRunsEveryEnabledEndpointAndReturnsUsabilitySummary() throws Exception {
        Long configId = createConfig("map", "generic-map-config-test", "Generic map config test", false);
        Long geocodeId = createEndpoint(configId, "geocode", "geo-secret", "https://api.example.test/geocode");
        Long routeId = createEndpoint(configId, "route", "route-secret", "https://api.example.test/route");

        ExternalApiEndpoint geocodeEndpoint = new ExternalApiEndpoint();
        geocodeEndpoint.setEndpointType("geocode");
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(geocodeId), anyMap()))
                .thenReturn(new ExternalApiInvocationResult(
                        "generic-map-config-test",
                        geocodeEndpoint,
                        Map.of("data", Map.of("value", "104.1,30.1")),
                        Map.of("valuePath", "data.value"),
                        200));
        ExternalApiEndpoint routeEndpoint = new ExternalApiEndpoint();
        routeEndpoint.setEndpointType("route");
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(routeId), anyMap()))
                .thenReturn(new ExternalApiInvocationResult(
                        "generic-map-config-test",
                        routeEndpoint,
                        Map.of("data", Map.of("value", "1200")),
                        Map.of("valuePath", "data.value"),
                        200));

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"city\":\"Chengdu\",\"spotAddress\":\"AddressA\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.provider").value("generic-map-config-test"))
                .andExpect(jsonPath("$.abilityType").value("map"))
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.passedCount").value(2))
                .andExpect(jsonPath("$.failedCount").value(0))
                .andExpect(jsonPath("$.message").value(containsString("测试成功")))
                .andExpect(jsonPath("$.message").value(containsString("2/2")))
                .andExpect(jsonPath("$.results.length()").value(2))
                .andExpect(jsonPath("$.results[0].endpointType").value("geocode"))
                .andExpect(jsonPath("$.results[0].success").value(true))
                .andExpect(jsonPath("$.results[0].mappedFields.valuePath").value("104.1,30.1"))
                .andExpect(jsonPath("$.results[1].endpointType").value("route"))
                .andExpect(jsonPath("$.results[1].success").value(true))
                .andExpect(jsonPath("$.apiKey").doesNotExist());
    }

    @Test
    void configTestReturnsFailureSummaryWhenAnyEnabledEndpointFails() throws Exception {
        Long configId = createConfig("map", "generic-map-config-partial-failure", "Generic map partial failure", false);
        Long geocodeId = createEndpoint(configId, "geocode", "geo-secret", "https://api.example.test/geocode");
        Long routeId = createEndpoint(configId, "route", "route-secret", "https://api.example.test/route");

        ExternalApiEndpoint geocodeEndpoint = new ExternalApiEndpoint();
        geocodeEndpoint.setEndpointType("geocode");
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(geocodeId), anyMap()))
                .thenReturn(new ExternalApiInvocationResult(
                        "generic-map-config-partial-failure",
                        geocodeEndpoint,
                        Map.of("data", Map.of("value", "104.1,30.1")),
                        Map.of("valuePath", "data.value"),
                        200));
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(routeId), anyMap()))
                .thenThrow(new IllegalStateException("Remote API rejected key"));

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"city\":\"Chengdu\",\"spotAddress\":\"AddressA\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.passedCount").value(1))
                .andExpect(jsonPath("$.failedCount").value(1))
                .andExpect(jsonPath("$.message").value(containsString("测试失败")))
                .andExpect(jsonPath("$.message").value(containsString("route")))
                .andExpect(jsonPath("$.results[0].success").value(true))
                .andExpect(jsonPath("$.results[1].endpointType").value("route"))
                .andExpect(jsonPath("$.results[1].success").value(false))
                .andExpect(jsonPath("$.results[1].message").value(containsString("Remote API rejected key")));
    }

    @Test
    void endpointTestTranslatesUnauthorizedRemoteErrorForAdmin() throws Exception {
        Long configId = createConfig("llm", "deepseek", "DeepSeek", false);
        Long endpointId = createEndpoint(configId, "chat-completions", "bad-key", "https://api.deepseek.com/chat/completions");
        when(runtimeService.invokeEndpointForTest(eq(configId), eq(endpointId), anyMap()))
                .thenThrow(HttpClientErrorException.create(
                        org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "Unauthorized",
                        org.springframework.http.HttpHeaders.EMPTY,
                        "{\"error\":{\"message\":\"Invalid API key\"}}".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        java.nio.charset.StandardCharsets.UTF_8));

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints/" + endpointId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"prompt\":\"浣犲ソ\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString("鉴权失败")))
                .andExpect(jsonPath("$.message").value(containsString("API Key")));
    }

    @Test
    void endpointTestFailsFastWhenRequiredApiKeyIsBlank() throws Exception {
        Long configId = createConfig("llm", "deepseek-no-key", "DeepSeek no key", false);
        String endpointResponse = mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"endpointType\":\"chat-completions\","
                                + "\"url\":\"https://api.deepseek.com/chat/completions\","
                                + "\"method\":\"POST\","
                                + "\"authType\":\"bearer\","
                                + "\"apiKey\":\"\","
                                + "\"keyParamName\":\"Authorization\","
                                + "\"requestTemplate\":\"{\\\"body\\\":{\\\"model\\\":\\\"deepseek-v4-flash\\\",\\\"messages\\\":[{\\\"role\\\":\\\"user\\\",\\\"content\\\":\\\"{{prompt}}\\\"}]}}\","
                                + "\"responseMapping\":\"{\\\"contentPath\\\":\\\"choices[0].message.content\\\"}\","
                                + "\"enabled\":true"
                                + "}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long endpointId = objectMapper.readTree(endpointResponse).get("id").asLong();

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints/" + endpointId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"prompt\":\"浣犲ソ\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString("未配置 API Key")));
    }

    @Test
    void configTestReturnsFailureWhenNoEndpointIsEnabled() throws Exception {
        Long configId = createConfig("weather", "no-enabled-endpoint", "No enabled endpoint", false);
        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("weather-live", "weather-secret", "https://api.example.test/weather", false)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/test")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variables\":{\"city\":\"Chengdu\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.totalCount").value(0))
                .andExpect(jsonPath("$.passedCount").value(0))
                .andExpect(jsonPath("$.failedCount").value(0))
                .andExpect(jsonPath("$.message").value(containsString("没有启用的 Endpoint")))
                .andExpect(jsonPath("$.results.length()").value(0));
    }

    @Test
    void adminEndpointRejectsMissingToken() throws Exception {
        mockMvc.perform(get("/api/admin/external-api-configs"))
                .andExpect(status().isUnauthorized());
    }

    private Long createConfig(String abilityType, String provider, String displayName, boolean enabled) throws Exception {
        String payload = "{"
                + "\"abilityType\":\"" + abilityType + "\","
                + "\"provider\":\"" + provider + "\","
                + "\"displayName\":\"" + displayName + "\","
                + "\"enabled\":" + enabled + ","
                + "\"priority\":10,"
                + "\"remark\":\"鍚庡彴缁熶竴 API 绠＄悊娴嬭瘯\""
                + "}";

        String response = mockMvc.perform(post("/api/admin/external-api-configs")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.abilityType").value(abilityType))
                .andExpect(jsonPath("$.provider").value(provider))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Long createEndpoint(Long configId, String endpointType, String apiKey, String url) throws Exception {
        String response = mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload(endpointType, apiKey, url)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String endpointPayload(String endpointType, String apiKey, String url) {
        return endpointPayload(endpointType, apiKey, url, true);
    }

    private String endpointPayload(String endpointType, String apiKey, String url, boolean enabled) {
        return "{"
                + "\"endpointType\":\"" + endpointType + "\","
                + "\"url\":\"" + url + "\","
                + "\"method\":\"GET\","
                + "\"authType\":\"query-key\","
                + "\"apiKey\":\"" + apiKey + "\","
                + "\"keyParamName\":\"key\","
                + "\"requestTemplate\":\"{\\\"query\\\":{\\\"city\\\":\\\"{{city}}\\\"}}\","
                + "\"responseMapping\":\"{\\\"valuePath\\\":\\\"data.value\\\"}\","
                + "\"enabled\":" + enabled
                + "}";
    }
}
