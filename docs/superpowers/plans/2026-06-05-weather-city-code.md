# 天气城市编码扩展 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 扩展高德天气 adcode 解析能力，让更多常见目的地可直接获得正确城市编码，并允许通过配置追加城市映射。

**Architecture:** 保持天气客户端依赖 `ExternalInfoProperties.resolveWeatherCityCode` 的现有调用点不变。把硬编码 `switch` 替换为“内置常见城市映射 + 配置追加映射 + 默认回退”的解析逻辑，配置使用 ASCII 安全字段 `external-info.weather-city-codes`，避免中文 properties key 绑定问题。

**Tech Stack:** Java 11, Spring Boot ConfigurationProperties, JUnit 5, MockRestServiceServer, Maven.

---

### Task 1: Configurable City Code Resolver

**Files:**
- Modify: `backend/src/main/java/com/travelassistant/external/config/ExternalInfoProperties.java`
- Modify: `backend/src/test/java/com/travelassistant/external/config/ExternalInfoPropertiesTest.java`

- [ ] **Step 1: Write failing resolver tests**

Add tests proving `external-info.weather-city-codes=南京:320100,苏州:320500,西安:610100` binds and resolves those city names, supports `市` suffix, and ignores malformed entries while using the default code.

- [ ] **Step 2: Run config test to verify RED**

Run: `cd backend && mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalInfoPropertiesTest" test`

Expected: compile or assertion failure until `weatherCityCodes` and parser are implemented.

- [ ] **Step 3: Implement resolver**

Add `weatherCityCodes` string field with getter/setter. Build a map containing existing cities plus common destinations: 上海、广州、深圳、南京、苏州、西安、武汉、长沙、青岛、大理、丽江、三亚、天津。 Parse comma-separated `城市:adcode` entries and allow config to override built-ins.

- [ ] **Step 4: Verify config test GREEN**

Run: `cd backend && mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalInfoPropertiesTest" test`

Expected: all config tests pass.

### Task 2: Amap Weather Client Uses Expanded Code

**Files:**
- Modify: `backend/src/test/java/com/travelassistant/external/client/AmapWeatherClientTest.java`
- Modify: `backend/src/main/resources/application.properties`
- Modify: `backend/src/main/resources/application-mysql.properties`

- [ ] **Step 1: Write failing client test**

Add a `MockRestServiceServer` test proving a request for `南京` sends `city=320100` instead of the default Chengdu code.

- [ ] **Step 2: Run test to verify RED or coverage gap**

Run: `cd backend && mvn "-Dmaven.repo.local=.m2" "-Dtest=AmapWeatherClientTest" test`

Expected: if resolver is implemented first, this may pass directly; otherwise it fails because `南京` maps to default.

- [ ] **Step 3: Add default config documentation values**

Add `external-info.weather-city-codes=` to both profiles with examples in comments, keeping built-in mappings in code.

- [ ] **Step 4: Verify weather client test GREEN**

Run: `cd backend && mvn "-Dmaven.repo.local=.m2" "-Dtest=AmapWeatherClientTest" test`

Expected: weather client test passes.

### Task 3: Documentation And Verification

**Files:**
- Modify: `README.md`
- Modify: `backend/src/main/java/com/travelassistant/external/README.md`
- Modify: `docs/05-阶段开发路线.md`

- [ ] **Step 1: Update docs**

Document built-in cities and the configurable `external-info.weather-city-codes=城市:adcode,城市:adcode` format.

- [ ] **Step 2: Run targeted tests**

Run: `cd backend && mvn "-Dmaven.repo.local=.m2" "-Dtest=ExternalInfoPropertiesTest,AmapWeatherClientTest,WeatherClientFactoryTest" test`

Expected: all targeted weather tests pass.

- [ ] **Step 3: Run full backend tests**

Run: `cd backend && mvn "-Dmaven.repo.local=.m2" test`

Expected: all backend tests pass.

- [ ] **Step 4: Run frontend build**

Run: `cd frontend && npm run build`

Expected: Vite build succeeds.

- [ ] **Step 5: Restart or confirm backend health**

Ensure latest backend is running on `localhost:8080` and `GET /api/health` returns `status=ok`.
