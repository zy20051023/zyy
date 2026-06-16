# Light Admin POI Planning Refactor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove the cancelled admin data, knowledge base, and AI knowledge enhancement modules, then route trip planning through external POI/weather/route data with local seed fallback.

**Architecture:** The backend keeps a light admin surface for API configuration, user management, and audit logs. Trip generation no longer reads knowledge documents or admin CRUD-managed travel data; it uses Amap Web Service POI/weather/route data first and local seed entities only as no-key fallback. The admin frontend removes cancelled pages and only calls backend endpoints that remain in scope.

**Tech Stack:** Spring Boot 2.7, Java 11, Spring Data JPA, H2/MySQL profile, Vue 3, Vite, Vitest, Maven Surefire.

---

### Task 1: Add backend scope tests for cancelled admin endpoints

**Files:**
- Create: `backend/src/test/java/com/travelassistant/controller/admin/AdminSurfaceScopeTest.java`

**Steps:**
- [ ] Create a MockMvc test with admin authorization.
- [ ] Assert these paths are not available after refactor:
  - `/api/admin/scenic-spots`
  - `/api/admin/hotels`
  - `/api/admin/foods`
  - `/api/admin/knowledge-documents`
  - `/api/admin/knowledge-chunks`
  - `/api/admin/ai-retrieval-configs`
- [ ] Prefer `404 Not Found` for removed controllers.

**Validation:**

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=AdminSurfaceScopeTest test
```

### Task 2: Remove backend cancelled controllers and services

**Files:**
- Delete or stop wiring:
  - `backend/src/main/java/com/travelassistant/controller/admin/AdminScenicSpotController.java`
  - `backend/src/main/java/com/travelassistant/controller/admin/AdminHotelController.java`
  - `backend/src/main/java/com/travelassistant/controller/admin/AdminFoodController.java`
  - knowledge document/chunk controllers
  - AI retrieval config controllers
- Keep if needed as fallback:
  - scenic/hotel/food entities
  - scenic/hotel/food repositories
  - seed data loader

**Steps:**
- [ ] Remove cancelled admin request mappings.
- [ ] Remove service dependencies that only support the cancelled admin pages.
- [ ] Keep local seed data read path for no-key fallback.
- [ ] Update audit log action names so cancelled modules are no longer referenced.

**Validation:**

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test
```

### Task 3: Refactor travel generation data flow

**Files:**
- Update: `backend/src/main/java/com/travelassistant/service/TravelPlanService.java`
- Update: destination resource and external info services under `backend/src/main/java/com/travelassistant/`
- Update tests under `backend/src/test/java/com/travelassistant/service/`

**Steps:**
- [ ] Remove dependencies on knowledge retrieval and AI knowledge enhancement.
- [ ] Make destination resources prefer Amap POI for scenic, hotel, and food candidates.
- [ ] Use local seed entities only when Amap is disabled, missing a Key, or unavailable.
- [ ] Add a response flag/message for external API data versus fallback data.
- [ ] Validate that generated city matches the request city.
- [ ] Ensure no fixed Chengdu template is used for other cities.

**Validation:**

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=TravelPlanServiceTest test
```

### Task 4: Simplify admin frontend

**Files:**
- Update: `admin-frontend/src/AdminApp.vue`
- Update: `admin-frontend/src/services/adminApi.js`
- Update: `admin-frontend/src/services/adminApi.test.js`
- Update: `admin-frontend/src/AdminApp.api-ui.test.js`

**Steps:**
- [ ] Remove data management navigation.
- [ ] Remove knowledge base navigation.
- [ ] Remove AI knowledge enhancement navigation.
- [ ] Keep only dashboard, API management, users, and audit logs.
- [ ] Ensure API management shows one Amap Web Service configuration for POI/weather/route/geocode.
- [ ] Remove service helpers for cancelled endpoints.

**Validation:**

```powershell
cd admin-frontend
npm test
```

### Task 5: Improve user frontend result page

**Files:**
- Update: `frontend/src/App.vue`
- Update: `frontend/src/styles.css`
- Update related frontend tests if present.

**Steps:**
- [ ] Keep destination city input free-form.
- [ ] Show generated city and data source clearly.
- [ ] Show a visible map panel in the result view.
- [ ] Render daily itinerary as a timeline.
- [ ] Render scenic, hotel, and food recommendations as cards.
- [ ] Render weather, clothing, budget, and traffic advice as practical panels.
- [ ] Prevent old fixed-city fallback text from appearing.

**Validation:**

```powershell
cd frontend
npm test
npm run build
```

### Task 6: Update documentation after implementation

**Files:**
- Update: `README.md`
- Update: `项目说明文档.md`
- Update docs under `docs/`

**Steps:**
- [ ] Confirm docs only describe the light admin scope.
- [ ] Confirm docs describe Amap POI/weather/route priority and local seed fallback.
- [ ] Confirm docs do not instruct users to maintain scenic/hotel/food data in the admin.
- [ ] Confirm docs say no-key local operation is supported.

**Validation:**

```powershell
rg -n "后台景点|后台酒店|后台美食|知识库管理|AI 知识增强|/api/admin/scenic-spots|/api/admin/knowledge" README.md 项目说明文档.md docs
```

Expected result: matches are allowed only when describing cancelled scope or removal tasks.

### Task 7: Full verification

**Steps:**
- [ ] Run backend tests.
- [ ] Run user frontend tests and build.
- [ ] Run admin frontend tests and build.
- [ ] Start backend, user frontend, and admin frontend locally.
- [ ] Generate a plan for 郑州 and verify the result does not use 成都 fixed content.
- [ ] Open admin frontend and verify cancelled modules are gone.

**Commands:**

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test

cd ..\frontend
npm test
npm run build

cd ..\admin-frontend
npm test
npm run build
```
