# Weather API Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a first opt-in real weather API integration path while keeping mock weather as the default no-key local experience.

**Architecture:** Introduce a weather client interface under the existing `external` module. The external info service delegates weather summary generation to this interface. A mock client remains the default; an Amap-compatible client is selected when `external-info.weather-provider=amap` and an API key is configured, with graceful fallback notices when unavailable.

**Tech Stack:** Spring Boot 2.7, Java 11, RestTemplate, JUnit 5, Spring Data existing app stack.

---

## File Structure

- Create `backend/src/main/java/com/travelassistant/external/dto/WeatherInfoDto.java`: normalized weather response.
- Create `backend/src/main/java/com/travelassistant/external/client/WeatherClient.java`: weather client interface.
- Create `backend/src/main/java/com/travelassistant/external/client/MockWeatherClient.java`: default mock implementation.
- Create `backend/src/main/java/com/travelassistant/external/client/AmapWeatherClient.java`: Amap HTTP implementation.
- Create `backend/src/main/java/com/travelassistant/external/client/WeatherClientFactory.java`: selects real or mock client.
- Modify `backend/src/main/java/com/travelassistant/external/config/ExternalInfoProperties.java`: add weather API key, endpoint, city adcode fallback, timeout.
- Modify `backend/src/main/java/com/travelassistant/external/service/MockExternalInfoService.java`: use `WeatherClient` instead of hardcoded weather text.
- Create tests under `backend/src/test/java/com/travelassistant/external/...`.
- Modify `backend/src/main/resources/application.properties` and `application-mysql.properties`: add weather config defaults.
- Modify docs: README, external module README, stage route.

## Tasks

### Task 1: Weather Client Selection

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/client/WeatherClientFactoryTest.java`
- Create: `backend/src/main/java/com/travelassistant/external/dto/WeatherInfoDto.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/WeatherClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/MockWeatherClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/AmapWeatherClient.java`
- Create: `backend/src/main/java/com/travelassistant/external/client/WeatherClientFactory.java`
- Modify: `backend/src/main/java/com/travelassistant/external/config/ExternalInfoProperties.java`

- [x] **Step 1: Write failing tests**

Tests verify:
- Mock client returns deterministic weather text.
- Factory returns mock client by default.
- Factory returns Amap client only when provider is `amap` and key is present.

- [x] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=WeatherClientFactoryTest test`

Expected: compilation failure because weather client classes do not exist.

- [x] **Step 3: Implement minimal clients and factory**

Add DTO, interface, mock implementation, Amap implementation skeleton, and factory.

- [x] **Step 4: Run tests and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=WeatherClientFactoryTest test`

Expected: tests pass.

### Task 2: External Info Service Integration

**Files:**
- Create: `backend/src/test/java/com/travelassistant/external/service/ExternalInfoWeatherServiceTest.java`
- Modify: `backend/src/main/java/com/travelassistant/external/service/MockExternalInfoService.java`

- [x] **Step 1: Write failing tests**

Tests verify:
- Weather summary comes from the injected weather client.
- Disabled weather switch omits weather source.
- Failed weather client falls back to a useful notice instead of failing plan generation.

- [x] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=ExternalInfoWeatherServiceTest test`

Expected: failure because service does not use injected weather client yet.

- [x] **Step 3: Wire weather client into service**

Inject `WeatherClient`, call `getWeather`, set summary/source, and catch runtime failures with a notice.

- [x] **Step 4: Run tests and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=ExternalInfoWeatherServiceTest test`

Expected: tests pass.

### Task 3: Config and Docs

**Files:**
- Modify: `backend/src/main/resources/application.properties`
- Modify: `backend/src/main/resources/application-mysql.properties`
- Modify: `README.md`
- Modify: `backend/src/main/java/com/travelassistant/external/README.md`
- Modify: `docs/05-阶段开发路线.md`

- [x] **Step 1: Add default weather config**

Keep default provider `mock`; add optional Amap endpoint/key/adcode defaults.

- [x] **Step 2: Update docs**

Document how to enable Amap weather with environment variable `AMAP_WEATHER_KEY`.

- [ ] **Step 3: Run full verification**

Run backend tests and frontend build.
