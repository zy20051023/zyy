# External API Endpoint Real Test Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Allow administrators to run a real test invocation for a configured external API endpoint with custom variables, without exposing API keys.

**Architecture:** The admin test endpoint accepts a small JSON payload containing test variables, then delegates to the runtime service to invoke the exact config/endpoint pair. The runtime returns HTTP status, provider, endpoint type, raw response data and a trimmed preview; the admin service wraps success/failure into a stable DTO so frontend and fallback development remain predictable.

**Tech Stack:** Spring Boot 2.7, Java 11, JPA, RestTemplate, MockMvc, MockRestServiceServer, Vue 3/Vite.

---

### Task 1: Backend Runtime Invocation By Endpoint Id

**Files:**
- Modify: `backend/src/test/java/com/travelassistant/external/api/runtime/ExternalApiRuntimeServiceTest.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiRuntimeService.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/runtime/ExternalApiInvocationResult.java`

- [x] **Step 1: Write the failing test**

Add a test that creates an enabled config and endpoint, uses `MockRestServiceServer`, invokes the runtime by `configId` and `endpointId`, and asserts provider, endpoint type, HTTP status, mapped response and response preview.

- [x] **Step 2: Run test to verify it fails**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=ExternalApiRuntimeServiceTest test`

Expected: FAIL because `ExternalApiRuntimeService#invokeEndpointForTest` and result status/preview fields do not exist yet.

- [x] **Step 3: Write minimal implementation**

Add `invokeEndpointForTest(Long configId, Long endpointId, Map<String, ?> variables)` to runtime and refactor existing invocation through a shared internal method. Add `statusCode`, `responsePreview`, and `endpointType` accessors to `ExternalApiInvocationResult`.

- [x] **Step 4: Run test to verify it passes**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=ExternalApiRuntimeServiceTest test`

Expected: PASS.

### Task 2: Admin Test Request And Structured Response

**Files:**
- Create: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointTestRequest.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/dto/ExternalApiEndpointTestResponse.java`
- Modify: `backend/src/main/java/com/travelassistant/external/api/service/ExternalApiConfigService.java`
- Modify: `backend/src/main/java/com/travelassistant/controller/admin/AdminExternalApiConfigController.java`
- Modify: `backend/src/test/java/com/travelassistant/controller/admin/AdminExternalApiConfigControllerTest.java`

- [x] **Step 1: Write the failing controller test**

Add a MockMvc test that posts `{"variables":{"city":"Chengdu","spotAddress":"AddressA"}}` to `/api/admin/external-api-configs/{configId}/endpoints/{endpointId}/test` and expects JSON fields `success`, `provider`, `endpointType`, `statusCode`, and `responsePreview`.

- [x] **Step 2: Run test to verify it fails**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=AdminExternalApiConfigControllerTest test`

Expected: FAIL because the controller does not accept the request body and service still returns only a format-check message.

- [x] **Step 3: Write minimal implementation**

Add the request DTO, inject runtime service into `ExternalApiConfigService`, call `invokeEndpointForTest`, and return a safe response that never includes plaintext `apiKey`. Catch runtime exceptions and return `success=false` with the error message.

- [x] **Step 4: Run test to verify it passes**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=AdminExternalApiConfigControllerTest test`

Expected: PASS.

### Task 3: Frontend Test Variables

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/styles.css`

- [x] **Step 1: Add UI state and request body**

Add `apiEndpointTestVariables` text state with a JSON default, render a textarea in API management, parse it before testing, and POST `{ variables }` to the backend test endpoint.

- [x] **Step 2: Show structured test result**

Show success/failure, provider, endpoint type, status code and response preview in the existing admin message area.

- [x] **Step 3: Build frontend**

Run: `npm run build`

Expected: PASS.

### Task 4: Documentation And Verification

**Files:**
- Modify: `docs/02-需求分析PRD.md`
- Modify: `docs/03-技术方案设计.md`
- Modify: `docs/05-阶段开发路线.md`
- Modify: `backend/src/main/java/com/travelassistant/external/README.md`

- [x] **Step 1: Document endpoint real test**

Update API management sections to describe admin-provided variables, real test invocation, response preview, and no API key echoing.

- [x] **Step 2: Run full backend and frontend verification**

Run: `mvn "-Dmaven.repo.local=.m2" test` in `backend`.

Run: `npm run build` in `frontend`.

Expected: both PASS.
