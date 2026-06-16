# Unified External API Management Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a backend/admin API management center where administrators can manage map, weather, search, and LLM providers in one place while each endpoint keeps its own API key, URL, template, and response mapping.

**Architecture:** Add a focused `com.travelassistant.external.api` module with JPA entities, repositories, DTOs, service, controller, template rendering, and JSON-path utilities. Runtime clients keep the existing `WeatherClient` / `MapClient` / `SearchClient` / `LlmClient` interfaces and consult database-managed endpoint configuration first, falling back to current mock/properties behavior when no usable configuration exists.

**Tech Stack:** Spring Boot 2.7, Java 11, Spring Data JPA, H2/MySQL-compatible schema, MockMvc, MockRestServiceServer, Vue 3/Vite.

---

## File Structure

- Create `backend/src/main/java/com/travelassistant/external/api/model/ExternalApiConfig.java`: provider-level JPA entity for one ability/provider scheme.
- Create `backend/src/main/java/com/travelassistant/external/api/model/ExternalApiEndpoint.java`: endpoint-level JPA entity with independent key and request/response configuration.
- Create `backend/src/main/java/com/travelassistant/external/api/repository/ExternalApiConfigRepository.java`: config lookup and enabled-provider queries.
- Create `backend/src/main/java/com/travelassistant/external/api/repository/ExternalApiEndpointRepository.java`: endpoint lookup by config and endpoint type.
- Create `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiConfigRequest.java`: admin config create/update payload.
- Create `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointRequest.java`: admin endpoint create/update payload.
- Create `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiConfigResponse.java`: admin config response with endpoints and masked keys.
- Create `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointResponse.java`: admin endpoint response with masked key.
- Create `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointTestResponse.java`: endpoint test result.
- Create `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiInvocationResult.java`: runtime provider/endpoint response wrapper.
- Create `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiRuntimeService.java`: resolves enabled config/endpoints and invokes endpoint templates.
- Create `backend/src/main/java/com/travelassistant/external/api/service/ExternalApiConfigService.java`: admin CRUD, enable rule, key retention/masking, endpoint test.
- Create `backend/src/main/java/com/travelassistant/external/api/util/ExternalApiTemplateRenderer.java`: safe placeholder replacement and request template parsing.
- Create `backend/src/main/java/com/travelassistant/external/api/util/JsonPathReader.java`: JSON map/list path reader such as `geocodes[0].location`.
- Create `backend/src/main/java/com/travelassistant/controller/admin/AdminExternalApiConfigController.java`: `/api/admin/external-api-configs` endpoints.
- Create `backend/src/main/java/com/travelassistant/external/client/ManagedWeatherClient.java`: DB-first weather client with fallback delegate.
- Create `backend/src/main/java/com/travelassistant/external/client/ManagedMapClient.java`: DB-first map client with fallback delegate.
- Create `backend/src/main/java/com/travelassistant/external/client/ManagedSearchClient.java`: DB-first search client with fallback delegate.
- Create `backend/src/main/java/com/travelassistant/external/client/ManagedLlmClient.java`: DB-first LLM client with fallback delegate.
- Modify `backend/src/main/java/com/travelassistant/external/client/*Factory.java`: return managed DB-first clients.
- Modify `frontend/src/App.vue`: add `API 管理` admin resource with endpoint editing/testing support.
- Modify `frontend/src/styles.css`: add compact styles for API config groups and endpoint tables.
- Modify docs: `docs/03-技术方案设计.md`, `docs/05-阶段开发路线.md`, and `backend/src/main/java/com/travelassistant/external/README.md`.

## Task 1: Backend Data Model, Service, And Admin CRUD

**Files:**
- Create: `backend/src/test/java/com/travelassistant/controller/admin/AdminExternalApiConfigControllerTest.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/model/ExternalApiConfig.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/model/ExternalApiEndpoint.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/repository/ExternalApiConfigRepository.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/repository/ExternalApiEndpointRepository.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiConfigRequest.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointRequest.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiConfigResponse.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointResponse.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointTestResponse.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/service/ExternalApiConfigService.java`
- Create: `backend/src/main/java/com/travelassistant/controller/admin/AdminExternalApiConfigController.java`

- [ ] **Step 1: Write the failing admin CRUD test**

```java
@SpringBootTest
@AutoConfigureMockMvc
class AdminExternalApiConfigControllerTest {
    private static final String ADMIN_TOKEN = "<ADMIN_TOKEN>";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void externalApiConfigCrudRetainsIndependentEndpointKeysAndMasksResponse() throws Exception {
        String configPayload = "{"
                + "\"abilityType\":\"map\","
                + "\"provider\":\"amap\","
                + "\"displayName\":\"高德地图\","
                + "\"enabled\":false,"
                + "\"priority\":10,"
                + "\"remark\":\"地图第一套配置\""
                + "}";

        String configResponse = mockMvc.perform(post("/api/admin/external-api-configs")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.abilityType").value("map"))
                .andExpect(jsonPath("$.provider").value("amap"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long configId = objectMapper.readTree(configResponse).get("id").asLong();

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("geocode", "geo-secret")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endpointType").value("geocode"))
                .andExpect(jsonPath("$.maskedApiKey").value("geo****cret"))
                .andExpect(jsonPath("$.apiKey").doesNotExist());

        mockMvc.perform(post("/api/admin/external-api-configs/" + configId + "/endpoints")
                        .header("Authorization", "Bearer " + ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpointPayload("walking-route", "route-secret")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedApiKey").value("rout****cret"));

        mockMvc.perform(get("/api/admin/external-api-configs/" + configId)
                        .header("Authorization", "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endpoints.length()").value(2))
                .andExpect(jsonPath("$.endpoints[0].apiKey").doesNotExist());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=AdminExternalApiConfigControllerTest" test`

Expected: FAIL because `AdminExternalApiConfigControllerTest` or `/api/admin/external-api-configs` does not exist.

- [ ] **Step 3: Implement entities, repositories, DTOs, service, and controller**

Implement:
- `ExternalApiConfig` with fields `id`, `abilityType`, `provider`, `displayName`, `enabled`, `priority`, `remark`, `createdAt`, `updatedAt`, and `List<ExternalApiEndpoint> endpoints`.
- `ExternalApiEndpoint` with fields `id`, `config`, `endpointType`, `url`, `method`, `authType`, `apiKey`, `keyParamName`, `requestTemplate`, `responseMapping`, `enabled`, `createdAt`, `updatedAt`.
- `ExternalApiConfigService` methods: `list`, `detail`, `create`, `update`, `delete`, `enable`, `createEndpoint`, `updateEndpoint`, `deleteEndpoint`, `testEndpoint`.
- `AdminExternalApiConfigController` mapped under `/api/admin/external-api-configs`.

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=AdminExternalApiConfigControllerTest" test`

Expected: PASS.

## Task 2: Enable Rule And Key Retention

**Files:**
- Modify: `backend/src/test/java/com/travelassistant/controller/admin/AdminExternalApiConfigControllerTest.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/service/ExternalApiConfigService.java`

- [ ] **Step 1: Write failing tests**

Add tests:
- enabling a `map` config disables the previously enabled `map` config.
- updating an endpoint with blank `apiKey` keeps the old key and response still masks it.
- `/api/admin/external-api-configs` rejects missing admin token.

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=AdminExternalApiConfigControllerTest" test`

Expected: FAIL on enable/key-retention behavior before implementation.

- [ ] **Step 3: Implement enable and key retention**

In `ExternalApiConfigService.enable(id)`, load the target config, disable other configs with the same `abilityType`, enable target, and save all affected records. In `updateEndpoint`, preserve existing `apiKey` when the incoming key is blank.

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=AdminExternalApiConfigControllerTest" test`

Expected: PASS.

## Task 3: Template Rendering And JSON Path Reader

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/api/util/ExternalApiTemplateRendererTest.java`
- Create: `backend/src/test/java/com/travelassistant/external/api/util/JsonPathReaderTest.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/util/ExternalApiTemplateRenderer.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/util/JsonPathReader.java`

- [ ] **Step 1: Write failing utility tests**

Test behaviors:
- `{{city}}`, `{{spotName}}`, `{{origin}}`, `{{destination}}` placeholders render inside nested JSON maps.
- query maps can be extracted from `{"query":{...}}`.
- body maps can be extracted from `{"body":{...}}`.
- missing variables render as empty strings.
- `geocodes[0].location` and `route.paths[0].distance` read nested map/list values.
- missing paths return empty `Optional`.

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalApiTemplateRendererTest,JsonPathReaderTest" test`

Expected: FAIL because utility classes do not exist.

- [ ] **Step 3: Implement utilities**

Use Jackson `ObjectMapper` for JSON parsing and rendering. Implement a safe path parser that supports dot segments and list indexes like `[0]` only; do not evaluate scripts or expressions.

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalApiTemplateRendererTest,JsonPathReaderTest" test`

Expected: PASS.

## Task 4: Runtime Config Resolver And Map Client Integration

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/api/runtime/ExternalApiRuntimeServiceTest.java`
- Create: `backend/src/test/java/com/travelassistant/external/client/ManagedMapClientTest.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiInvocationResult.java`
- Create: `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiRuntimeService.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/ManagedMapClient.java`
- Modify: `backend/src/main/java/com/travelassistant/external/client/MapClientFactory.java`

- [ ] **Step 1: Write failing runtime and map tests**

Test behaviors:
- runtime picks the enabled config for `map`.
- runtime invokes `GET` endpoint with query-key auth and rendered query params.
- `ManagedMapClient` uses DB `geocode` and `walking-route` endpoints and maps response fields by configured paths.
- when DB config is absent or incomplete, `ManagedMapClient` falls back to the existing delegate.

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalApiRuntimeServiceTest,ManagedMapClientTest" test`

Expected: FAIL because runtime and managed map client do not exist.

- [ ] **Step 3: Implement runtime service and managed map client**

`ManagedMapClient` should build variables from `TravelRequestDto` and the first two scenic spots, call `geocode` twice, then call `walking-route`, read `locationPath`, `distancePath`, and `durationPath`, and return the existing `MapRouteInfoDto` shape. Any runtime/config/mapping exception should call the fallback delegate.

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalApiRuntimeServiceTest,ManagedMapClientTest,AmapMapClientTest,MapClientFactoryTest" test`

Expected: PASS.

## Task 5: Weather, Search, And LLM Runtime Integration

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/client/ManagedWeatherClientTest.java`
- Create: `backend/src/test/java/com/travelassistant/external/client/ManagedSearchClientTest.java`
- Create: `backend/src/test/java/com/travelassistant/external/client/ManagedLlmClientTest.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/ManagedWeatherClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/ManagedSearchClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/ManagedLlmClient.java`
- Modify: `backend/src/main/java/com/travelassistant/external/client/WeatherClientFactory.java`
- Modify: `backend/src/main/java/com/travelassistant/external/client/SearchClientFactory.java`
- Modify: `backend/src/main/java/com/travelassistant/external/client/LlmClientFactory.java`

- [ ] **Step 1: Write failing managed client tests**

Test weather `weather-live`, search `poi-search`, and LLM `chat-completions` configured endpoint behavior plus fallback when config is absent.

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ManagedWeatherClientTest,ManagedSearchClientTest,ManagedLlmClientTest" test`

Expected: FAIL because managed clients do not exist.

- [ ] **Step 3: Implement managed clients**

Use configured response mappings:
- weather: `cityPath`, `weatherPath`, `temperaturePath`, `windDirectionPath`, `windPowerPath`, `reportTimePath`.
- search: `poisPath`, `namePath`, `addressPath`, `businessAreaPath`.
- LLM: `contentPath`, plus optional request template values `model` and `maxTokens`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ManagedWeatherClientTest,ManagedSearchClientTest,ManagedLlmClientTest,AmapWeatherClientTest,AmapSearchClientTest,OpenAiCompatibleLlmClientTest" test`

Expected: PASS.

## Task 6: Frontend Admin API Management Page

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/styles.css`

- [ ] **Step 1: Add API management UI state and fetch methods**

Add an `api-management` admin resource that calls `/api/admin/external-api-configs`, supports config create/update/enable/delete, endpoint create/update/delete, and endpoint test.

- [ ] **Step 2: Add API management templates**

Render ability groups, config forms, endpoint table, masked keys, enable buttons, and test buttons. The API management UI should be dense and operational, consistent with current admin data management.

- [ ] **Step 3: Run frontend build**

Run: `npm run build`

Expected: PASS.

## Task 7: Documentation And Full Verification

**Files:**
- Modify: `docs/03-技术方案设计.md`
- Modify: `docs/05-阶段开发路线.md`
- Modify: `backend/src/main/java/com/travelassistant/external/README.md`

- [ ] **Step 1: Update docs**

Document the implemented data model, admin endpoints, runtime fallback rules, and first-version limitations.

- [ ] **Step 2: Run backend test suite**

Run: `mvn "-Dmaven.repo.local=.m2" test`

Expected: PASS.

- [ ] **Step 3: Run frontend build**

Run: `npm run build`

Expected: PASS.

- [ ] **Step 4: Optional local smoke test**

Run backend on port `8080`, call `GET http://localhost:8080/api/health` if available or generate a plan through the frontend. With no external keys configured, plan generation must still return mock/fallback external information.

## Self-Review

- Spec coverage: data model, independent endpoint keys, admin CRUD, one enabled provider per ability, template rendering, runtime fallback, map/weather/search/LLM integration, frontend admin entry, and docs are all represented by tasks.
- Placeholder scan: this plan contains no `TBD`, `TODO`, or vague “implement later” instructions.
- Type consistency: entity, DTO, service, controller, and runtime names are consistently prefixed with `ExternalApi`, and endpoint names match the spec values `geocode`, `walking-route`, `weather-live`, `poi-search`, and `chat-completions`.
