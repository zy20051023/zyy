# 历史文档提示

本文档只保留为历史记录。当前项目已取消 AI 知识增强、知识库管理和后台旅游数据运营，后续实现以 `docs/superpowers/plans/2026-06-08-light-admin-poi-planning.md` 为准。

# Initial Release API Ready Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Complete the first production-usable release so admin-configured APIs and uploaded knowledge can directly affect travel plan generation while preserving no-key local mock fallback.

**Architecture:** Keep the three-app structure unchanged. Add focused backend services for knowledge retrieval, document parsing, secret encryption, API test diagnostics, audit logging, and final travel-plan integration. Keep `TravelPlanService` integration centralized to avoid merge conflicts.

**Tech Stack:** Spring Boot 2.7, Java 11, JPA/H2/MySQL profile, Maven, Vue 3, Vite, Vitest.

---

## File Ownership For Parallel Work

- Knowledge retrieval worker owns `backend/src/main/java/com/travelassistant/knowledge/retrieval/*` additions and repository query additions.
- Document parsing worker owns `backend/pom.xml`, `KnowledgeDocumentParser`, parser tests, and tiny test fixtures.
- Security worker owns `backend/src/main/java/com/travelassistant/security/*`, API key encryption wiring, and security regression tests.
- API diagnostics worker owns external API test DTO/runtime/service improvements and matching admin API helper formatting.
- Admin operations worker owns audit log backend model/controller/service and low-risk admin list query support.
- Main coordinator owns final `TravelPlanService` wiring, `AdminApp.vue` integration, docs, full verification, and browser smoke tests.

If a worker needs to modify a file outside its ownership, it should report the need instead of editing it directly.

---

### Task 1: Knowledge Retrieval Service

**Files:**
- Modify: `backend/src/main/java/com/travelassistant/knowledge/repository/KnowledgeChunkRepository.java`
- Create: `backend/src/main/java/com/travelassistant/knowledge/service/KnowledgeSearchResult.java`
- Create: `backend/src/main/java/com/travelassistant/knowledge/service/KnowledgeRetrievalService.java`
- Create: `backend/src/test/java/com/travelassistant/knowledge/service/KnowledgeRetrievalServiceTest.java`

- [ ] **Step 1: Write failing tests**

Create `KnowledgeRetrievalServiceTest` covering:

```java
@Test
void searchesEnabledChunksByCityAndQueryTerms() {
    // Save enabled and disabled documents/chunks.
    // Search for "成都 亲子 雨天".
    // Expect only enabled chunks from enabled documents, best matched first.
}

@Test
void returnsEmptyListWhenNoTermsMatch() {
    // Save an unrelated enabled chunk.
    // Search for unrelated city/query.
    // Expect an empty list.
}
```

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=KnowledgeRetrievalServiceTest test
```

Expected: compile failure because the service does not exist.

- [ ] **Step 2: Implement repository query support**

Add a repository method that can load enabled chunks whose document is also enabled:

```java
List<KnowledgeChunk> findByEnabledTrueAndDocumentEnabledTrue();
```

- [ ] **Step 3: Implement service**

`KnowledgeRetrievalService` should:

- Build normalized query terms from city, scenic spot names, preferences, and special needs.
- Score chunks by term hits in title/content.
- Ignore disabled documents and disabled chunks.
- Return top 5 results.
- Never throw for blank input; return an empty list.

- [ ] **Step 4: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=KnowledgeRetrievalServiceTest test
```

Expected: tests pass.

---

### Task 2: PDF And DOCX Parsing

**Files:**
- Modify: `backend/pom.xml`
- Modify: `backend/src/main/java/com/travelassistant/knowledge/service/KnowledgeDocumentParser.java`
- Modify: `backend/src/test/java/com/travelassistant/knowledge/service/KnowledgeDocumentParserTest.java`

- [ ] **Step 1: Add failing parser tests**

Extend parser tests to cover:

```java
@Test
void parsesPdfText() {
    // Create a tiny PDF fixture or generate one with the chosen PDF library in test.
    // Expect parsed content to contain "Chengdu PDF Guide".
}

@Test
void parsesDocxText() {
    // Create a tiny DOCX fixture or generate one with Apache POI in test.
    // Expect parsed content to contain "Chengdu DOCX Guide".
}
```

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=KnowledgeDocumentParserTest test
```

Expected: PDF/DOCX tests fail as unsupported.

- [ ] **Step 2: Add dependencies**

Add stable Java libraries:

```xml
<dependency>
    <groupId>org.apache.pdfbox</groupId>
    <artifactId>pdfbox</artifactId>
    <version>2.0.30</version>
</dependency>
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi-ooxml</artifactId>
    <version>5.2.5</version>
</dependency>
```

- [ ] **Step 3: Implement parsing**

Keep txt/md behavior. For `pdf`, use `PDDocument` and `PDFTextStripper`. For `docx`, use `XWPFDocument` and paragraph text extraction.

- [ ] **Step 4: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=KnowledgeDocumentParserTest,KnowledgeAdminControllerTest test
```

Expected: parser and upload controller tests pass.

---

### Task 3: API Key Encryption

**Files:**
- Create: `backend/src/main/java/com/travelassistant/security/SecretCryptoService.java`
- Create: `backend/src/test/java/com/travelassistant/security/SecretCryptoServiceTest.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/service/ExternalApiConfigService.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiRuntimeService.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointResponse.java`
- Modify: `backend/src/main/java/com/travelassistant/knowledge/retrieval/service/AiRetrievalConfigService.java`
- Modify: `backend/src/main/java/com/travelassistant/knowledge/retrieval/dto/AiRetrievalConfigResponse.java`

- [ ] **Step 1: Write crypto tests**

Create tests covering:

```java
@Test
void encryptsAndDecryptsRoundTrip() {
    String encrypted = service.encrypt("secret-key");
    assertThat(encrypted).startsWith("enc:");
    assertThat(encrypted).doesNotContain("secret-key");
    assertThat(service.decrypt(encrypted)).isEqualTo("secret-key");
}

@Test
void decryptReturnsPlainLegacyValueForBackwardCompatibility() {
    assertThat(service.decrypt("legacy-key")).isEqualTo("legacy-key");
}
```

- [ ] **Step 2: Implement crypto service**

Use AES/GCM with a development fallback key and environment/property override `TRAVEL_ASSISTANT_SECRET_KEY`. Prefix encrypted values with `enc:`.

- [ ] **Step 3: Wire encryption**

On save/update, encrypt nonblank API keys. On runtime invocation and response masking, decrypt through `SecretCryptoService`. Blank key on edit must retain existing encrypted value.

- [ ] **Step 4: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=SecretCryptoServiceTest,AdminExternalApiConfigControllerTest,AiRetrievalConfigControllerTest,ExternalApiRuntimeServiceTest test
```

Expected: tests pass and response bodies never contain plaintext API keys.

---

### Task 4: API Test Diagnostics

**Files:**
- Modify: `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiInvocationResult.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointTestResponse.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/service/ExternalApiConfigService.java`
- Modify: `backend/src/test/java/com/travelassistant/controller/admin/AdminExternalApiConfigControllerTest.java`
- Modify: `admin-frontend/src/services/adminApi.js`
- Modify: `admin-frontend/src/services/adminApi.test.js`

- [ ] **Step 1: Add failing diagnostics tests**

Backend test should expect endpoint test response to include:

```json
{
  "success": true,
  "statusCode": 200,
  "durationMs": 1,
  "mappedFields": {
    "distancePath": "1000"
  }
}
```

Frontend helper test should expect `formatEndpointTestResult` to include mapped fields and duration.

- [ ] **Step 2: Implement mapping preview**

Use existing `JsonPathReader` and endpoint `responseMapping` to return a `mappedFields` object. If mapping fails, keep `success=false` with clear message.

- [ ] **Step 3: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=AdminExternalApiConfigControllerTest,ExternalApiRuntimeServiceTest test

cd admin-frontend
npm test
```

Expected: tests pass.

---

### Task 5: Audit Log And Admin List Filters

**Files:**
- Create: `backend/src/main/java/com/travelassistant/audit/model/AuditLog.java`
- Create: `backend/src/main/java/com/travelassistant/audit/repository/AuditLogRepository.java`
- Create: `backend/src/main/java/com/travelassistant/audit/service/AuditLogService.java`
- Create: `backend/src/main/java/com/travelassistant/audit/controller/AdminAuditLogController.java`
- Create: `backend/src/test/java/com/travelassistant/audit/AdminAuditLogControllerTest.java`
- Modify selected admin services to record critical operations.

- [ ] **Step 1: Write audit tests**

Cover:

```java
@Test
void recordsApiConfigAndKnowledgeUploadOperations() {
    // Perform an admin API config save or knowledge upload.
    // GET /api/admin/audit-logs should return action, targetType, targetId, operatorRole, createdAt.
}

@Test
void auditLogsRequireAdminToken() {
    // GET /api/admin/audit-logs without Authorization returns 401.
}
```

- [ ] **Step 2: Implement audit log**

Record key actions:

- API config create/update/delete/enable.
- API endpoint create/update/delete/test.
- Knowledge document upload/delete/enable/disable.
- AI retrieval config create/update/delete/enable/disable/test.

- [ ] **Step 3: Add query parameters**

Support `keyword`, `action`, `targetType`, `page`, and `size` on `GET /api/admin/audit-logs`.

- [ ] **Step 4: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=AdminAuditLogControllerTest test
```

Expected: tests pass.

---

### Task 6: Final Knowledge And AI Integration

**Files:**
- Modify: `backend/src/main/java/com/travelassistant/service/TravelPlanService.java`
- Modify: `backend/src/main/java/com/travelassistant/dto/TravelPlanDto.java` if extra source fields are needed.
- Create: `backend/src/test/java/com/travelassistant/service/TravelPlanKnowledgeEnhancementTest.java`
- Modify docs in `docs/`.

- [ ] **Step 1: Write failing integration tests**

Cover:

```java
@Test
void enabledKnowledgeChunksAppearInGeneratedTips() {
    // Save enabled knowledge doc/chunk containing "成都亲子雨天建议".
    // Generate Chengdu family plan.
    // Expect tips or overview to contain the knowledge content.
}

@Test
void disabledKnowledgeChunksAreIgnored() {
    // Save disabled chunk with unique phrase.
    // Generate plan.
    // Expect phrase absent.
}

@Test
void knowledgeRetrievalFailureDoesNotFailPlanGeneration() {
    // Mock retrieval service throws.
    // Generate plan.
    // Expect plan returned with fallback tip.
}
```

- [ ] **Step 2: Wire retrieval service**

Inject `KnowledgeRetrievalService` into `TravelPlanService`. Append concise knowledge-backed tips and source labels after base tips are built. Keep failures nonfatal.

- [ ] **Step 3: Wire AI retrieval source**

Use enabled AI retrieval configs for third-party search mode only when enabled. Local defaults must remain no-key safe.

- [ ] **Step 4: Verify**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" -Dtest=TravelPlanKnowledgeEnhancementTest,TravelPlanServiceTest,TravelPlanLlmEnhancementTest test
```

Expected: tests pass.

---

### Task 7: Admin Frontend Integration

**Files:**
- Modify: `admin-frontend/src/services/adminApi.js`
- Modify: `admin-frontend/src/services/adminApi.test.js`
- Modify: `admin-frontend/src/AdminApp.vue`
- Modify: `admin-frontend/src/styles.css`

- [ ] **Step 1: Add admin API helpers**

Add helpers for audit log list, paged query params, API test mapped fields, and role-sensitive key actions.

- [ ] **Step 2: Add UI**

Add an audit log panel/page. Add filter controls where low risk:

- Data management keyword filter.
- Knowledge documents status filter.
- Audit log keyword/action filter.

Do not restructure the whole admin app.

- [ ] **Step 3: Verify**

Run:

```powershell
cd admin-frontend
npm test
npm run build
```

Expected: tests and build pass.

---

### Task 8: Full Verification

**Files:**
- Modify: `docs/02-需求分析PRD.md`
- Modify: `docs/03-技术方案设计.md`
- Modify: `docs/04-本地运行与开发约定.md`
- Modify: `docs/05-阶段开发路线.md`

- [ ] **Step 1: Run backend tests**

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test
```

Expected: 0 failures, 0 errors.

- [ ] **Step 2: Run frontend builds**

```powershell
cd frontend
npm run build
```

```powershell
cd admin-frontend
npm test
npm run build
```

Expected: builds pass and admin tests pass.

- [ ] **Step 3: Browser smoke**

Verify:

- `http://127.0.0.1:5173` user app generates a plan.
- `http://127.0.0.1:5174` admin app opens.
- API 管理 can save/test a preset endpoint.
- 知识库 can upload supported files.
- AI 知识增强 toggles are visible.
- No browser console errors.

- [ ] **Step 4: Update docs**

Document:

- API key encryption behavior.
- Supported knowledge file types.
- How to verify API configuration.
- No-key local fallback behavior.
