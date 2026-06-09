# Search API Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a first opt-in search information integration path to produce venue verification notices while keeping mock/no-key local behavior as the default.

**Architecture:** Introduce a `SearchClient` interface under the existing `external` module. `MockExternalInfoService` delegates search notices to this client only when search is enabled. A mock client remains the default; an Amap-compatible client is selected only when `external-info.search-provider=amap` and `AMAP_SEARCH_KEY` is configured.

**Tech Stack:** Spring Boot 2.7, Java 11, RestTemplate, JUnit 5, Spring test `MockRestServiceServer`.

---

## File Structure

- Create `backend/src/main/java/com/travelassistant/external/dto/SearchInfoDto.java`: normalized search notices.
- Create `backend/src/main/java/com/travelassistant/external/client/SearchClient.java`: search client interface.
- Create `backend/src/main/java/com/travelassistant/external/client/MockSearchClient.java`: default local verification reminder.
- Create `backend/src/main/java/com/travelassistant/external/client/AmapSearchClient.java`: Amap POI keyword search HTTP implementation.
- Create `backend/src/main/java/com/travelassistant/external/client/SearchClientFactory.java`: selects real or mock search client.
- Modify `backend/src/main/java/com/travelassistant/external/config/ExternalInfoProperties.java`: add search API key and endpoint.
- Modify `backend/src/main/java/com/travelassistant/external/service/MockExternalInfoService.java`: use `SearchClient` instead of hardcoded search notice.
- Create tests under `backend/src/test/java/com/travelassistant/external/client/...` and `backend/src/test/java/com/travelassistant/external/service/...`.
- Modify `backend/src/main/resources/application.properties` and `application-mysql.properties`: add search config defaults.
- Modify docs: README, external module README, stage route.

## Tasks

### Task 1: Search Client Selection

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/client/SearchClientFactoryTest.java`
- Create: `backend/src/main/java/com/travelassistant/external/dto/SearchInfoDto.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/SearchClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/MockSearchClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/AmapSearchClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/SearchClientFactory.java`
- Modify: `backend/src/main/java/com/travelassistant/external/config/ExternalInfoProperties.java`

- [x] **Step 1: Write failing tests**

Tests verify:
- Mock search client returns deterministic local notices.
- Factory returns mock search client by default.
- Factory returns Amap search client only when provider is `amap` and key is present.

- [x] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=SearchClientFactoryTest" test`

Expected: compilation failure because search client classes do not exist.

- [x] **Step 3: Implement minimal clients and factory**

Add DTO, interface, mock implementation, Amap implementation skeleton, and factory.

- [x] **Step 4: Run tests and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=SearchClientFactoryTest" test`

Expected: tests pass.

### Task 2: Amap Search Parsing

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/client/AmapSearchClientTest.java`
- Modify: `backend/src/main/java/com/travelassistant/external/client/AmapSearchClient.java`

- [x] **Step 1: Write failing tests**

Tests verify:
- Amap client searches the first two scenic spot names.
- Amap client formats returned address and business area into notices.
- Empty POI results produce a useful verification notice.

- [x] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=AmapSearchClientTest" test`

Expected: test fails until Amap response parsing is implemented.

- [x] **Step 3: Implement Amap parsing**

Call `/v3/place/text` for the first two scenic spots with `key`, `keywords`, `city`, `extensions=all`, parse POI name, address, business area.

- [x] **Step 4: Run tests and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=AmapSearchClientTest" test`

Expected: tests pass.

### Task 3: External Info Service Integration

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/service/ExternalInfoSearchServiceTest.java`
- Modify: `backend/src/main/java/com/travelassistant/external/service/MockExternalInfoService.java`
- Modify: existing external service tests to pass a search client.

- [x] **Step 1: Write failing tests**

Tests verify:
- Search notices come from the injected search client when enabled.
- Disabled search switch keeps the existing not-enabled notice.
- Failed search client falls back to a useful notice instead of failing plan generation.

- [x] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalInfoSearchServiceTest" test`

Expected: failure because service does not use injected search client yet.

- [x] **Step 3: Wire search client into service**

Inject `SearchClient`, call `getSearchInfo`, add notices/sources, and catch runtime failures with a notice.

- [x] **Step 4: Run tests and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalInfoSearchServiceTest,ExternalInfoMapServiceTest,ExternalInfoWeatherServiceTest" test`

Expected: tests pass.

### Task 4: Config and Docs

**Files:**
- Modify: `backend/src/main/resources/application.properties`
- Modify: `backend/src/main/resources/application-mysql.properties`
- Modify: `README.md`
- Modify: `backend/src/main/java/com/travelassistant/external/README.md`
- Modify: `docs/05-阶段开发路线.md`

- [x] **Step 1: Add default search config**

Keep default search switch disabled and provider `mock`; add optional Amap endpoint/key defaults:

```properties
external-info.search-enabled=false
external-info.search-provider=mock
external-info.search-api-key=${AMAP_SEARCH_KEY:}
external-info.search-endpoint=https://restapi.amap.com/v3/place/text
```

- [x] **Step 2: Update docs**

Document how to enable Amap search with environment variable `AMAP_SEARCH_KEY`.

- [ ] **Step 3: Run full verification**

Run backend tests and frontend build:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test
cd ..\frontend
npm run build
```
