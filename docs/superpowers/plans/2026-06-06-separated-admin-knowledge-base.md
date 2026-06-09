# 历史文档提示

本文档只保留为历史记录。当前项目已取消后台数据管理、知识库管理、AI 知识增强和外部知识检索配置，后续实现以 `docs/superpowers/plans/2026-06-08-light-admin-poi-planning.md` 为准。

# Separated Admin And Knowledge Base Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split the current demo-style single Vue app into a user frontend and a separate admin frontend, then add backend knowledge base and AI external retrieval management.

**Architecture:** Keep `backend/` as the Spring Boot API service on port 8080. Keep `frontend/` as the user-facing travel assistant on port 5173 and create `admin-frontend/` as a separate Vue/Vite admin system on port 5174. Add knowledge-base backend models and admin APIs after the admin shell is independent, preserving H2/mock local startup.

**Tech Stack:** Spring Boot 2.7, Java 11, JPA/H2, Maven, Vue 3, Vite, browser fetch APIs.

---

## Phase 1: Separate Admin Frontend Shell

### Task 1: Scaffold `admin-frontend`

**Files:**
- Create: `admin-frontend/package.json`
- Create: `admin-frontend/index.html`
- Create: `admin-frontend/vite.config.js`
- Create: `admin-frontend/src/main.js`
- Create: `admin-frontend/src/AdminApp.vue`
- Create: `admin-frontend/src/styles.css`
- Modify: `README.md`
- Modify: `docs/04-本地运行与开发约定.md`

- [ ] **Step 1: Create a minimal admin Vue app**

Create a Vite Vue app that runs on `127.0.0.1:5174`, mounts `AdminApp.vue`, and renders an admin login page plus a management layout with an empty dashboard state.

- [ ] **Step 2: Run admin frontend build**

Run:

```powershell
cd admin-frontend
npm install
npm run build
```

Expected: build succeeds.

- [ ] **Step 3: Document new run commands**

Document:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" spring-boot:run

cd frontend
npm run dev

cd admin-frontend
npm run dev
```

Expected URLs:

```text
backend:        http://localhost:8080
user frontend:  http://127.0.0.1:5173
admin frontend: http://127.0.0.1:5174
```

### Task 2: Move Admin Login And Layout Into `admin-frontend`

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`
- Modify: `admin-frontend/src/styles.css`
- Test by build: `admin-frontend`

- [ ] **Step 1: Implement admin login**

Use existing backend endpoint:

```text
POST /api/auth/login
```

Keep localStorage keys admin-specific, for example:

```text
travel-assistant-admin-token
travel-assistant-admin-user
```

- [ ] **Step 2: Implement management layout**

After login, show:

```text
Top bar: system name, current admin, logout
Left sidebar: Dashboard, Data, API, Users, Knowledge Base, AI Retrieval
Main content: current page
```

- [ ] **Step 3: Verify**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: build succeeds.

## Phase 2: Migrate Existing Admin Features

### Task 3: Migrate Data Management Pages

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`
- Modify: `admin-frontend/src/styles.css`

- [ ] **Step 1: Migrate scenic/hotel/food CRUD**

Move existing admin resource definitions and CRUD logic from `frontend/src/App.vue` to `admin-frontend/src/AdminApp.vue`.

Endpoints:

```text
GET/POST/PUT/DELETE /api/admin/scenic-spots
GET/POST/PUT/DELETE /api/admin/hotels
GET/POST/PUT/DELETE /api/admin/foods
```

- [ ] **Step 2: Make pages management-system style**

Each resource should show:

```text
toolbar with create button
table with rows
edit form or side panel
loading and error states
```

- [ ] **Step 3: Verify**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: build succeeds.

### Task 4: Migrate API Management

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`
- Modify: `admin-frontend/src/styles.css`

- [ ] **Step 1: Migrate API config CRUD**

Move existing `/api/admin/external-api-configs` management UI into the admin frontend.

- [ ] **Step 2: Migrate endpoint CRUD and test variables**

Keep:

```text
endpoint create/edit/delete
independent key masking
test variables JSON
real endpoint test result preview
```

- [ ] **Step 3: Verify**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: build succeeds.

## Phase 3: Clean User Frontend

### Task 5: Remove Admin Features From `frontend`

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/styles.css`

- [ ] **Step 1: Remove admin tab and admin state**

Remove:

```text
数据管理 tab
admin login form
admin CRUD forms
API 管理 UI
admin localStorage keys
admin fetch helpers
```

- [ ] **Step 2: Keep user-facing features only**

Keep:

```text
travel planner
user login/register
save current plan
history plans
favorite toggle
generated result display
```

- [ ] **Step 3: Verify**

Run:

```powershell
cd frontend
npm run build
```

Expected: build succeeds and no admin management text remains in user frontend source.

## Phase 4: Backend User Management

### Task 6: Add Admin User Management APIs

**Files:**
- Create/modify backend DTO/service/controller files under `backend/src/main/java/com/travelassistant/user`
- Add tests under `backend/src/test/java/com/travelassistant/user/controller`

- [ ] **Step 1: Write failing MockMvc tests**

Tests:

```text
GET /api/admin/users returns user list with no password fields
GET /api/admin/users/{id}/travel-plans returns that user's plans
PATCH /api/admin/users/{id}/status changes enabled/disabled status
missing admin token returns 401
```

- [ ] **Step 2: Implement minimal backend**

Add admin controller/service DTOs using existing user repositories.

- [ ] **Step 3: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=UserAdminControllerTest test
```

Expected: tests pass.

### Task 7: Add User Management Page To `admin-frontend`

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`
- Modify: `admin-frontend/src/styles.css`

- [ ] **Step 1: Build users page**

Show:

```text
user list
display name
username
status
created/updated time
actions: view plans, enable/disable
```

- [ ] **Step 2: Verify**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: build succeeds.

## Phase 5: Knowledge Base Backend

### Task 8: Add Knowledge Base Models And Repositories

**Files:**
- Create: `backend/src/main/java/com/travelassistant/knowledge/model/KnowledgeDocument.java`
- Create: `backend/src/main/java/com/travelassistant/knowledge/model/KnowledgeChunk.java`
- Create: `backend/src/main/java/com/travelassistant/knowledge/repository/KnowledgeDocumentRepository.java`
- Create: `backend/src/main/java/com/travelassistant/knowledge/repository/KnowledgeChunkRepository.java`

- [ ] **Step 1: Write repository persistence test**

Test saving a document and two chunks, then querying chunks by document id.

- [ ] **Step 2: Implement entities and repositories**

Use JPA annotations compatible with H2.

- [ ] **Step 3: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=KnowledgeRepositoryTest test
```

Expected: tests pass.

### Task 9: Add Document Parsing Service

**Files:**
- Create: `backend/src/main/java/com/travelassistant/knowledge/service/KnowledgeDocumentParser.java`
- Create: `backend/src/main/java/com/travelassistant/knowledge/service/KnowledgeChunker.java`
- Add tests under `backend/src/test/java/com/travelassistant/knowledge/service`
- Modify: `backend/pom.xml` if PDF/DOCX libraries are added

- [ ] **Step 1: Start with txt/md parsing**

Write tests for plain text and markdown parsing.

- [ ] **Step 2: Implement txt/md parser and chunker**

Keep default local build lightweight.

- [ ] **Step 3: Add pdf/docx support if dependency choice is confirmed**

Use stable Java libraries, then add tests with tiny fixture files.

- [ ] **Step 4: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=KnowledgeDocumentParserTest,KnowledgeChunkerTest test
```

Expected: tests pass.

### Task 10: Add Knowledge Admin APIs

**Files:**
- Create DTOs/controller/service under `backend/src/main/java/com/travelassistant/knowledge`
- Add MockMvc tests

- [ ] **Step 1: Write failing API tests**

Cover:

```text
GET /api/admin/knowledge-documents
POST /api/admin/knowledge-documents multipart upload
GET /api/admin/knowledge-documents/{id}
GET /api/admin/knowledge-documents/{id}/chunks
PATCH enable/disable document
DELETE document
```

- [ ] **Step 2: Implement minimal upload and parsing flow**

Store uploaded files under a local backend storage folder, parse text, create chunks, and set status.

- [ ] **Step 3: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=KnowledgeAdminControllerTest test
```

Expected: tests pass.

## Phase 6: Knowledge Base Admin UI

### Task 11: Add Knowledge Base Page

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`
- Modify: `admin-frontend/src/styles.css`

- [ ] **Step 1: Build document list and upload**

Show:

```text
upload button
document table
status
enabled flag
actions: view chunks, enable/disable, delete, reparse
```

- [ ] **Step 2: Build chunk preview**

Show document chunks in a table/list with enable/disable actions.

- [ ] **Step 3: Verify**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: build succeeds.

## Phase 7: AI External Retrieval Config

### Task 12: Add AI Retrieval Config Backend

**Files:**
- Create model/repository/service/controller under `backend/src/main/java/com/travelassistant/knowledge/retrieval`
- Add MockMvc/service tests

- [ ] **Step 1: Write tests**

Cover CRUD, enable exclusivity or priority ordering, test call, and API key masking.

- [ ] **Step 2: Implement backend**

Use the existing external API template/runtime ideas where possible, but keep retrieval config separate from map/weather/search/llm provider configs.

- [ ] **Step 3: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=AiRetrievalConfigControllerTest test
```

Expected: tests pass.

### Task 13: Add AI Retrieval Config UI

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`
- Modify: `admin-frontend/src/styles.css`

- [ ] **Step 1: Build config CRUD page**

Show:

```text
retrieval type
provider
endpoint
auth
api key masked
request template
response mapping
enabled
test variables/query
```

- [ ] **Step 2: Verify**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: build succeeds.

## Phase 8: Connect Knowledge To Travel Generation

### Task 14: Add Local Knowledge Retrieval To Travel Plan Flow

**Files:**
- Modify travel plan service layer
- Add knowledge retrieval service tests
- Add travel plan regression tests

- [ ] **Step 1: Write failing tests**

Cover:

```text
enabled knowledge chunks relevant to city appear in generated external info/tips
disabled chunks are ignored
knowledge retrieval failure does not fail plan generation
```

- [ ] **Step 2: Implement keyword retrieval**

Use city, scenic spot names, preferences and special needs as query terms.

- [ ] **Step 3: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=TravelPlanKnowledgeEnhancementTest test
```

Expected: tests pass.

## Final Verification

Run all:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test

cd frontend
npm run build

cd admin-frontend
npm run build
```

Expected:

```text
Backend tests: 0 failures
User frontend build: success
Admin frontend build: success
```

Manual smoke:

```text
http://127.0.0.1:5173        user travel assistant only
http://127.0.0.1:5174        admin login and management system
http://localhost:8080        backend status page
http://localhost:8080/api/health
```
