# User System Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a first usable user system with visitor registration/login, saved generated plans, history listing, and favorite toggling.

**Architecture:** Keep admin authentication unchanged and add a separate visitor-facing token flow under `/api/users` and `/api/user/travel-plans`. Use H2/JPA entities for users and saved plans, storing generated plan JSON for MVP simplicity. The frontend adds a compact user panel without introducing routing.

**Tech Stack:** Spring Boot 2.7, Java 11, Spring MVC, Spring Data JPA, H2, Vue 3, Vite.

---

## File Structure

- Create `backend/src/main/java/com/travelassistant/user/model/AppUser.java`: visitor account entity.
- Create `backend/src/main/java/com/travelassistant/user/model/UserTravelPlan.java`: saved generated plan entity.
- Create `backend/src/main/java/com/travelassistant/user/repository/AppUserRepository.java`: username lookup and uniqueness checks.
- Create `backend/src/main/java/com/travelassistant/user/repository/UserTravelPlanRepository.java`: current user history queries.
- Create `backend/src/main/java/com/travelassistant/user/dto/UserRegisterRequestDto.java`: register request.
- Create `backend/src/main/java/com/travelassistant/user/dto/UserLoginRequestDto.java`: login request.
- Create `backend/src/main/java/com/travelassistant/user/dto/UserLoginResponseDto.java`: token response.
- Create `backend/src/main/java/com/travelassistant/user/dto/SavedTravelPlanDto.java`: saved plan response.
- Create `backend/src/main/java/com/travelassistant/user/service/UserAuthService.java`: registration, login, bearer token parsing.
- Create `backend/src/main/java/com/travelassistant/user/service/UserTravelPlanService.java`: save/list/detail/favorite saved plans.
- Create `backend/src/main/java/com/travelassistant/user/controller/UserAuthController.java`: `/api/users/register` and `/api/users/login`.
- Create `backend/src/main/java/com/travelassistant/user/controller/UserTravelPlanController.java`: `/api/user/travel-plans` endpoints.
- Create tests under `backend/src/test/java/com/travelassistant/user/...`.
- Modify `frontend/src/App.vue`: add user auth panel, save generated plan, history list, favorite toggle.
- Modify `frontend/src/styles.css`: style the new user panel and saved-plan controls.
- Modify `README.md` and `docs/05-阶段开发路线.md`: document stage 4 first version.

## Tasks

### Task 1: Backend User Auth

**Files:**
- Create: `backend/src/test/java/com/travelassistant/user/controller/UserAuthControllerTest.java`
- Create: `backend/src/main/java/com/travelassistant/user/model/AppUser.java`
- Create: `backend/src/main/java/com/travelassistant/user/repository/AppUserRepository.java`
- Create: `backend/src/main/java/com/travelassistant/user/dto/UserRegisterRequestDto.java`
- Create: `backend/src/main/java/com/travelassistant/user/dto/UserLoginRequestDto.java`
- Create: `backend/src/main/java/com/travelassistant/user/dto/UserLoginResponseDto.java`
- Create: `backend/src/main/java/com/travelassistant/user/service/UserAuthService.java`
- Create: `backend/src/main/java/com/travelassistant/user/controller/UserAuthController.java`

- [ ] **Step 1: Write failing tests**

Add tests that register a user, reject duplicate usernames, login successfully, and reject bad passwords.

- [ ] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=UserAuthControllerTest test`

Expected: compilation failure because the controller does not exist.

- [ ] **Step 3: Implement minimal user auth**

Add JPA entity, repository, DTOs, service, and controller. Use a simple local-development token format generated from UUID. Store password as plain text for this MVP, documented as a development-only limitation.

- [ ] **Step 4: Run tests and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=UserAuthControllerTest test`

Expected: tests pass.

### Task 2: Backend Saved Plans

**Files:**
- Create: `backend/src/test/java/com/travelassistant/user/controller/UserTravelPlanControllerTest.java`
- Create: `backend/src/main/java/com/travelassistant/user/model/UserTravelPlan.java`
- Create: `backend/src/main/java/com/travelassistant/user/repository/UserTravelPlanRepository.java`
- Create: `backend/src/main/java/com/travelassistant/user/dto/SavedTravelPlanDto.java`
- Create: `backend/src/main/java/com/travelassistant/user/service/UserTravelPlanService.java`
- Create: `backend/src/main/java/com/travelassistant/user/controller/UserTravelPlanController.java`

- [ ] **Step 1: Write failing tests**

Test that logged-in users can save a generated plan, list their plans, toggle favorite, and that missing token is rejected.

- [ ] **Step 2: Run tests and confirm RED**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=UserTravelPlanControllerTest test`

Expected: compilation failure because saved plan classes do not exist.

- [ ] **Step 3: Implement minimal saved plan API**

Use `ObjectMapper` to store the generated `TravelPlanDto` as JSON text. Expose POST list/detail/favorite endpoints.

- [ ] **Step 4: Run tests and confirm GREEN**

Run: `mvn "-Dmaven.repo.local=.m2" -Dtest=UserTravelPlanControllerTest test`

Expected: tests pass.

### Task 3: Frontend User Flow

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/styles.css`

- [ ] **Step 1: Add user auth state and API helpers**

Add register/login/logout functions, localStorage token persistence, and shared user auth headers.

- [ ] **Step 2: Add saved plan actions**

After generating a plan, allow logged-in users to save it. Add history loading and favorite toggle.

- [ ] **Step 3: Add compact UI**

Add a user account panel under planner/admin tabs and a history panel in the result area when logged in.

- [ ] **Step 4: Build frontend**

Run: `npm run build`

Expected: Vite build succeeds.

### Task 4: Docs and Verification

**Files:**
- Modify: `README.md`
- Modify: `docs/05-阶段开发路线.md`

- [ ] **Step 1: Update docs**

Document user register/login endpoints, saved-plan endpoints, and stage 4 first version status.

- [ ] **Step 2: Run backend test suite**

Run: `mvn "-Dmaven.repo.local=.m2" test`

Expected: all backend tests pass.

- [ ] **Step 3: Run frontend build**

Run: `npm run build`

Expected: build succeeds without errors.
