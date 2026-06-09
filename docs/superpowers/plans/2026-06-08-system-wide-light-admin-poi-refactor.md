# System-wide Light Admin POI Refactor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor the project to match the new product direction: light admin, unified API management, POI-first travel generation, and no active knowledge/data-management modules.

**Architecture:** The admin frontend becomes a configuration and operations console with four modules only. The backend keeps seed data for fallback, but removes old admin CRUD and knowledge/retrieval endpoints from the active API surface. Travel generation uses Amap/external POI data first, then local seed fallback, and no longer calls knowledge base or AI retrieval services.

**Tech Stack:** Spring Boot 2.7, Java 11, Maven, Vue 3, Vite, Vitest, H2 local database.

---

## File Map

- Modify: `admin-frontend/src/AdminApp.vue`
  - Remove data, knowledge, retrieval pages and state.
  - Keep dashboard, API management, users, audit logs.
- Modify: `admin-frontend/src/services/adminApi.js`
  - Remove exported data-management and knowledge/retrieval helpers.
  - Keep API management, users, audit logs.
  - Keep only user-facing API categories `amap-web-service` and `llm`.
- Modify: `admin-frontend/src/AdminApp.api-ui.test.js`
  - Add assertions that removed modules are not rendered.
- Modify: `admin-frontend/src/services/adminApi.test.js`
  - Remove old resource/retrieval/knowledge tests.
  - Add assertions for two API categories and no legacy categories.
- Delete or disable: `backend/src/main/java/com/travelassistant/controller/admin/AdminScenicSpotController.java`
- Delete or disable: `backend/src/main/java/com/travelassistant/controller/admin/AdminHotelController.java`
- Delete or disable: `backend/src/main/java/com/travelassistant/controller/admin/AdminFoodController.java`
- Delete or disable: `backend/src/main/java/com/travelassistant/knowledge/controller/KnowledgeAdminController.java`
- Delete or disable: `backend/src/main/java/com/travelassistant/knowledge/retrieval/controller/AiRetrievalConfigController.java`
- Modify backend tests that currently expect old endpoints:
  - `backend/src/test/java/com/travelassistant/controller/admin/AdminScenicSpotControllerTest.java`
  - `backend/src/test/java/com/travelassistant/knowledge/controller/KnowledgeAdminControllerTest.java`
  - `backend/src/test/java/com/travelassistant/knowledge/retrieval/AiRetrievalConfigControllerTest.java`
- Modify: `backend/src/main/java/com/travelassistant/service/TravelPlanService.java`
  - Remove `KnowledgeRetrievalService` and `AiKnowledgeRetrievalRuntimeService` dependencies.
  - Remove knowledge and AI retrieval tips.
- Modify or delete: `backend/src/test/java/com/travelassistant/service/TravelPlanKnowledgeEnhancementTest.java`
  - Replace with a test proving travel generation does not call old knowledge/retrieval services, or delete when constructor no longer accepts those dependencies.
- Modify: `backend/src/main/java/com/travelassistant/service/DestinationResourceService.java`
  - Change source priority to Amap/external first, then local seed fallback.
  - Use unified Amap Web Service key resolution.
- Modify: `backend/src/test/java/com/travelassistant/service/TravelPlanServiceTest.java`
  - Keep non-Chengdu guard.
  - Add no-key fallback/insufficient-data assertions.
- Modify: `frontend/src/App.vue`
  - Ensure destination city is free text and not constrained by backend city options.
- Optional docs update:
  - `README.md`
  - `docs/05-阶段开发路线.md`

Git note: current project directory is not a git repository, so commit steps cannot be executed. Record this in final verification.

---

### Task 1: Admin UI Removes Old Modules

**Files:**
- Modify: `admin-frontend/src/AdminApp.api-ui.test.js`
- Modify: `admin-frontend/src/AdminApp.vue`

- [ ] **Step 1: Write failing admin navigation test**

Add a test to `admin-frontend/src/AdminApp.api-ui.test.js`:

```js
it('only exposes the light admin modules required by the new product direction', () => {
  expect(source).toContain("{ key: 'dashboard', label: '工作台'")
  expect(source).toContain("{ key: 'api', label: 'API 管理'")
  expect(source).toContain("{ key: 'users', label: '用户管理'")
  expect(source).toContain("{ key: 'audit', label: '操作日志'")

  expect(source).not.toContain("{ key: 'data'")
  expect(source).not.toContain("{ key: 'knowledge'")
  expect(source).not.toContain("{ key: 'retrieval'")
  expect(source).not.toContain("activeMenu === 'data'")
  expect(source).not.toContain("activeMenu === 'knowledge'")
  expect(source).not.toContain("activeMenu === 'retrieval'")
  expect(source).not.toContain('数据管理')
  expect(source).not.toContain('知识库管理')
  expect(source).not.toContain('AI 知识增强')
})
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd admin-frontend
npm test -- AdminApp.api-ui.test.js
```

Expected: FAIL because `AdminApp.vue` still contains old menu keys and pages.

- [ ] **Step 3: Remove old pages and state from AdminApp**

Edit `admin-frontend/src/AdminApp.vue`:

- Remove the data page block with `activeMenu === 'data'`.
- Remove the knowledge page block with `activeMenu === 'knowledge'`.
- Remove the retrieval page block with `activeMenu === 'retrieval'`.
- Remove imports only used by those pages:

```js
dataResources,
retrievalTypeOptions,
buildKnowledgeEnhancementPayloads,
formatRetrievalTestResult,
normalizeRetrievalConfigPayload,
normalizeResourcePayload,
summarizeKnowledgeEnhancement
```

- Replace `menuItems` with:

```js
const menuItems = [
  { key: 'dashboard', label: '工作台', icon: '⌂' },
  { key: 'api', label: 'API 管理', icon: '◇' },
  { key: 'users', label: '用户管理', icon: '◉' },
  { key: 'audit', label: '操作日志', icon: '≡' }
]
```

- In `loadCurrentPage()`, keep only:

```js
if (activeMenu.value === 'api') {
  await loadApiConfigs()
} else if (activeMenu.value === 'users') {
  await loadUsers()
} else if (activeMenu.value === 'audit') {
  await loadAuditLogs()
}
```

- Remove functions and refs only used by data/knowledge/retrieval pages:
  `loadData`, `saveData`, `editData`, `deleteData`, `loadKnowledgeDocuments`, `uploadKnowledgeDocument`, `selectKnowledgeDocument`, `toggleKnowledgeDocument`, `deleteKnowledgeDocument`, `toggleKnowledgeChunk`, `deleteKnowledgeChunk`, `loadRetrievalConfigs`, `saveKnowledgeEnhancement`, `saveRetrievalConfig`, `editRetrievalConfig`, `toggleRetrievalConfig`, `testRetrievalConfig`, `deleteRetrievalConfig`, `resetRetrievalForm`.

- [ ] **Step 4: Run admin UI test**

Run:

```powershell
cd admin-frontend
npm test -- AdminApp.api-ui.test.js
```

Expected: PASS.

---

### Task 2: Admin API Helper Removes Old Client Surface

**Files:**
- Modify: `admin-frontend/src/services/adminApi.test.js`
- Modify: `admin-frontend/src/services/adminApi.js`

- [ ] **Step 1: Write failing helper test**

In `admin-frontend/src/services/adminApi.test.js`, remove imports and tests for:

```js
dataResources,
normalizeResourcePayload,
normalizeRetrievalConfigPayload,
formatRetrievalTestResult,
buildKnowledgeEnhancementPayloads,
summarizeKnowledgeEnhancement
```

Add this test:

```js
it('does not expose removed data or knowledge administration helpers', () => {
  expect(apiProviderPresets.map).toBeUndefined()
  expect(apiProviderPresets.weather).toBeUndefined()
  expect(apiProviderPresets.search).toBeUndefined()

  const client = createAdminClient(() => 'admin-token')
  expect(client.listData).toBeUndefined()
  expect(client.saveData).toBeUndefined()
  expect(client.deleteData).toBeUndefined()
  expect(client.listKnowledgeDocuments).toBeUndefined()
  expect(client.uploadKnowledgeDocument).toBeUndefined()
  expect(client.listRetrievalConfigs).toBeUndefined()
  expect(client.saveRetrievalConfig).toBeUndefined()
  expect(client.testRetrievalConfig).toBeUndefined()
})
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd admin-frontend
npm test -- src/services/adminApi.test.js
```

Expected: FAIL because old exports and helpers still exist.

- [ ] **Step 3: Remove old exports and helpers**

Edit `admin-frontend/src/services/adminApi.js`:

- Delete `dataResources`.
- Delete `retrievalTypeOptions`.
- Delete legacy `map`, `weather`, `search` provider preset categories from `apiProviderPresets`.
- Keep only:

```js
export const apiAbilityOptions = [
  { value: 'amap-web-service', label: '高德 Web 服务' },
  { value: 'llm', label: '大模型 API' }
]
```

and `apiProviderPresets` keys:

```js
'amap-web-service'
llm
```

- Remove client methods:
  `listData`, `saveData`, `deleteData`, `listKnowledgeDocuments`, `uploadKnowledgeDocument`, `enableKnowledgeDocument`, `disableKnowledgeDocument`, `deleteKnowledgeDocument`, `listKnowledgeChunks`, `enableKnowledgeChunk`, `disableKnowledgeChunk`, `deleteKnowledgeChunk`, `listRetrievalConfigs`, `saveRetrievalConfig`, `enableRetrievalConfig`, `disableRetrievalConfig`, `deleteRetrievalConfig`, `testRetrievalConfig`.
- Remove helper functions:
  `normalizeResourcePayload`, `normalizeRetrievalConfigPayload`, `buildKnowledgeEnhancementPayloads`, `summarizeKnowledgeEnhancement`, `formatRetrievalTestResult`, `isSimpleKnowledgeEnhancementProvider`.
- Keep `normalizeApiAbilityForUi` mapping for backend compatibility:

```js
export function normalizeApiAbilityForUi(abilityType) {
  if (['map', 'weather', 'search', 'amap-web-service'].includes(abilityType)) {
    return 'amap-web-service'
  }
  return abilityType || ''
}
```

- [ ] **Step 4: Run helper tests**

Run:

```powershell
cd admin-frontend
npm test -- src/services/adminApi.test.js
```

Expected: PASS.

---

### Task 3: Backend Old Admin Endpoints Are Not Exposed

**Files:**
- Modify: `backend/src/test/java/com/travelassistant/controller/admin/AdminScenicSpotControllerTest.java`
- Modify: `backend/src/test/java/com/travelassistant/knowledge/controller/KnowledgeAdminControllerTest.java`
- Modify: `backend/src/test/java/com/travelassistant/knowledge/retrieval/AiRetrievalConfigControllerTest.java`
- Delete or disable controllers listed in File Map.

- [ ] **Step 1: Replace old endpoint tests with 404 assertions**

In `AdminScenicSpotControllerTest`, replace CRUD assertions with:

```java
@Test
void removedDataManagementEndpointsReturnNotFound() throws Exception {
    mockMvc.perform(get("/api/admin/scenic-spots").header("Authorization", adminBearer()))
            .andExpect(status().isNotFound());
    mockMvc.perform(get("/api/admin/hotels").header("Authorization", adminBearer()))
            .andExpect(status().isNotFound());
    mockMvc.perform(get("/api/admin/foods").header("Authorization", adminBearer()))
            .andExpect(status().isNotFound());
}
```

Use the existing helper in the test class for the admin token. If the class only tested scenic spots before, rename it to `RemovedAdminDataEndpointTest` after the test passes.

In `KnowledgeAdminControllerTest`, replace upload/management assertions with:

```java
@Test
void removedKnowledgeAdminEndpointsReturnNotFound() throws Exception {
    mockMvc.perform(get("/api/admin/knowledge-documents").header("Authorization", adminBearer()))
            .andExpect(status().isNotFound());
    mockMvc.perform(get("/api/admin/knowledge-documents/1/chunks").header("Authorization", adminBearer()))
            .andExpect(status().isNotFound());
    mockMvc.perform(patch("/api/admin/knowledge-chunks/1/enable").header("Authorization", adminBearer()))
            .andExpect(status().isNotFound());
}
```

In `AiRetrievalConfigControllerTest`, replace CRUD assertions with:

```java
@Test
void removedAiRetrievalConfigEndpointsReturnNotFound() throws Exception {
    mockMvc.perform(get("/api/admin/ai-retrieval-configs").header("Authorization", adminBearer()))
            .andExpect(status().isNotFound());
    mockMvc.perform(post("/api/admin/ai-retrieval-configs").header("Authorization", adminBearer())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
            .andExpect(status().isNotFound());
}
```

- [ ] **Step 2: Run backend tests to verify failures**

Run:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" -Dtest=AdminScenicSpotControllerTest,KnowledgeAdminControllerTest,AiRetrievalConfigControllerTest test
```

Expected: FAIL because the old controllers still expose those routes.

- [ ] **Step 3: Remove old controllers from Spring MVC**

Delete these files with `apply_patch`:

```text
backend/src/main/java/com/travelassistant/controller/admin/AdminScenicSpotController.java
backend/src/main/java/com/travelassistant/controller/admin/AdminHotelController.java
backend/src/main/java/com/travelassistant/controller/admin/AdminFoodController.java
backend/src/main/java/com/travelassistant/knowledge/controller/KnowledgeAdminController.java
backend/src/main/java/com/travelassistant/knowledge/retrieval/controller/AiRetrievalConfigController.java
```

Do not delete repositories or model classes yet. They may still be used for seed fallback or existing tests.

- [ ] **Step 4: Run removed endpoint tests**

Run:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" -Dtest=AdminScenicSpotControllerTest,KnowledgeAdminControllerTest,AiRetrievalConfigControllerTest test
```

Expected: PASS.

---

### Task 4: Travel Generation Drops Knowledge And AI Retrieval

**Files:**
- Modify: `backend/src/test/java/com/travelassistant/service/TravelPlanKnowledgeEnhancementTest.java`
- Modify: `backend/src/main/java/com/travelassistant/service/TravelPlanService.java`

- [ ] **Step 1: Replace knowledge enhancement tests**

Replace `TravelPlanKnowledgeEnhancementTest` with a constructor-level test that proves the service can be created without knowledge dependencies:

```java
class TravelPlanKnowledgeEnhancementTest {
    @Test
    void travelPlanServiceConstructorNoLongerRequiresKnowledgeDependencies() {
        Constructor<?>[] constructors = TravelPlanService.class.getConstructors();
        List<String> parameterTypeNames = Arrays.stream(constructors[0].getParameterTypes())
                .map(Class::getName)
                .collect(Collectors.toList());

        assertFalse(parameterTypeNames.stream().anyMatch(name -> name.contains("KnowledgeRetrievalService")));
        assertFalse(parameterTypeNames.stream().anyMatch(name -> name.contains("AiKnowledgeRetrievalRuntimeService")));
    }
}
```

Imports:

```java
import org.junit.jupiter.api.Test;
import java.lang.reflect.Constructor;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertFalse;
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" -Dtest=TravelPlanKnowledgeEnhancementTest test
```

Expected: FAIL because `TravelPlanService` still has knowledge constructor parameters.

- [ ] **Step 3: Remove knowledge dependencies from service**

Edit `TravelPlanService.java`:

- Remove imports:

```java
import com.travelassistant.knowledge.retrieval.service.AiKnowledgeRetrievalResult;
import com.travelassistant.knowledge.retrieval.service.AiKnowledgeRetrievalRuntimeService;
import com.travelassistant.knowledge.service.KnowledgeRetrievalService;
import com.travelassistant.knowledge.service.KnowledgeSearchResult;
```

- Remove fields:

```java
private final KnowledgeRetrievalService knowledgeRetrievalService;
private final AiKnowledgeRetrievalRuntimeService aiKnowledgeRetrievalRuntimeService;
```

- Remove constructor parameters and assignments for those fields.
- Remove calls:

```java
applyKnowledgeEnhancement(request, plan);
applyAiKnowledgeRetrieval(request, plan);
```

- Delete methods:

```java
applyKnowledgeEnhancement(...)
applyAiKnowledgeRetrieval(...)
summarizeKnowledgeContent(...)
```

- [ ] **Step 4: Run service test**

Run:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" -Dtest=TravelPlanKnowledgeEnhancementTest test
```

Expected: PASS.

---

### Task 5: Destination Resources Use Amap-first, Seed-fallback

**Files:**
- Modify: `backend/src/test/java/com/travelassistant/service/TravelPlanServiceTest.java`
- Create or modify: `backend/src/test/java/com/travelassistant/service/DestinationResourceServiceTest.java`
- Modify: `backend/src/main/java/com/travelassistant/service/DestinationResourceService.java`

- [ ] **Step 1: Write failing destination source-priority test**

Create `DestinationResourceServiceTest` if missing:

```java
class DestinationResourceServiceTest {
    @Test
    void loadUsesExternalPoiBeforeLocalSeedWhenAmapSearchIsConfigured() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("成都")).thenReturn(List.of(
                new ScenicSpot("成都", "本地景点", "历史文化", "历史文化", "成都", 0, 4.1, 60, 2, "本地")
        ));
        when(hotelRepo.findByCity("成都")).thenReturn(List.of());
        when(foodRepo.findByCity("成都")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(Map.of(
                "status", "1",
                "pois", List.of(Map.of(
                        "name", "高德景点",
                        "type", "风景名胜;景点",
                        "address", "成都市测试地址",
                        "location", "104.1,30.1",
                        "biz_ext", Map.of("rating", "4.8")
                ))
        ));

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request("成都"));

        assertEquals("高德景点", resources.getScenicSpots().get(0).getName());
        assertTrue(resources.isUsedExternalSearch());
    }
}
```

Use existing model constructors and imports. This test must call the package-private constructor already present in `DestinationResourceService`.

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" -Dtest=DestinationResourceServiceTest test
```

Expected: FAIL because current code reads local seed first and only searches externally when local data is empty.

- [ ] **Step 3: Change `DestinationResourceService.load` source priority**

Replace the start of `load` with:

```java
public DestinationResources load(TravelRequestDto request) {
    String city = normalizeCity(request.getDestinationCity());
    boolean externalAvailable = canSearchAmap();
    List<ScenicSpot> scenicSpots = externalAvailable ? searchScenicSpots(request, city) : List.of();
    List<Hotel> hotels = externalAvailable ? searchHotels(city) : List.of();
    List<Food> foods = externalAvailable ? searchFoods(request, city) : List.of();
    boolean usedExternal = !scenicSpots.isEmpty() || !hotels.isEmpty() || !foods.isEmpty();

    if (scenicSpots.isEmpty()) {
        scenicSpots = scenicSpotRepository.findByCity(city);
    }
    if (hotels.isEmpty()) {
        hotels = hotelRepository.findByCity(city);
    }
    if (foods.isEmpty()) {
        foods = foodRepository.findByCity(city);
    }

    return new DestinationResources(city, scenicSpots, hotels, foods, usedExternal, externalAvailable);
}
```

Ensure `canSearchAmap()` uses `properties.resolveSearchApiKey()` so the unified Amap Web Service key works.

- [ ] **Step 4: Run destination resource tests**

Run:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" -Dtest=DestinationResourceServiceTest,TravelPlanServiceTest test
```

Expected: PASS.

---

### Task 6: Frontend Destination City Is Free Text

**Files:**
- Modify: `frontend/src/App.vue`

- [ ] **Step 1: Inspect current destination input**

Run:

```powershell
rg -n "destinationCity|cities|select|datalist" frontend/src/App.vue
```

Expected: identify whether the city field is an `<input>` or `<select>`.

- [ ] **Step 2: If constrained, change it to text input**

If the city field is a `<select>`, replace it with:

```vue
<input
  v-model.trim="form.destinationCity"
  name="destinationCity"
  type="text"
  autocomplete="address-level2"
  placeholder="输入目的城市，如 郑州、杭州、厦门"
  required
/>
```

Keep backend options loading only for hints if already used elsewhere. Do not block custom city input.

- [ ] **Step 3: Build user frontend**

Run:

```powershell
cd frontend
npm run build
```

Expected: PASS. There is no `npm test` script in `frontend/package.json`.

---

### Task 7: Docs And Route Notes Stay Aligned

**Files:**
- Modify: `README.md`
- Modify: `docs/05-阶段开发路线.md`

- [ ] **Step 1: Update route status**

In `docs/05-阶段开发路线.md`, mark:

```text
第五阶段：轻后台重构
状态：实施中或已完成基础裁剪
```

After implementation, update it to completed only if all verification commands pass.

- [ ] **Step 2: Update README removed endpoints note**

Ensure README says old endpoints are removed from active API surface:

```text
后台不再提供景点、酒店、美食 CRUD，不再提供知识库管理或 AI 外部知识检索配置。
scenic_spot、hotel、food 表仅作为无 Key 本地演示兜底数据。
```

- [ ] **Step 3: Do not mention old modules as future work**

Run:

```powershell
rg -n "恢复知识库|AI 知识增强|景点管理|酒店管理|美食管理|ai-retrieval-configs|knowledge-documents" README.md docs/05-阶段开发路线.md
```

Expected: any matches must either be in a "removed/not supported" section or deleted.

---

### Task 8: Full Verification

**Files:** no code changes.

- [ ] **Step 1: Back up local backend data before restart or full backend verification**

Run:

```powershell
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
New-Item -ItemType Directory -Force "backend\backups\data-before-light-admin-refactor-$stamp"
Copy-Item -Recurse -Force "backend\data\*" "backend\backups\data-before-light-admin-refactor-$stamp\"
```

Expected: backup directory created. If H2 database is locked because backend is running, stop backend first or record the lock and avoid destructive actions.

- [ ] **Step 2: Run backend full tests**

Run:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" test
```

Expected: PASS with zero failures.

- [ ] **Step 3: Run admin frontend tests and build**

Run:

```powershell
cd admin-frontend
npm test
npm run build
```

Expected: PASS.

- [ ] **Step 4: Run user frontend build**

Run:

```powershell
cd frontend
npm run build
```

Expected: PASS. No `npm test` script exists.

- [ ] **Step 5: Browser smoke test**

Start or confirm services:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" spring-boot:run
```

```powershell
cd admin-frontend
npm run dev -- --port 5174
```

```powershell
cd frontend
npm run dev -- --port 5173
```

Open:

```text
http://127.0.0.1:5174
http://127.0.0.1:5173
```

Expected admin navigation:

```text
工作台
API 管理
用户管理
操作日志
```

Expected absent text:

```text
数据管理
知识库管理
AI 知识增强
外部检索配置
```

Expected user frontend: destination city can be typed freely.
