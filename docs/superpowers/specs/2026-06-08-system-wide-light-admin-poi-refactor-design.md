# System-wide Light Admin And POI-first Refactor Design

## Background

The project direction has changed from an admin-heavy travel data platform to an AI travel planning product. The user-facing travel planner is the core product. The admin system is only for configuration and operations.

This design supersedes earlier specs that added data management, knowledge base management, AI knowledge enhancement, or external knowledge retrieval configuration.

## Product Scope

Keep:

- User travel planning frontend.
- Independent admin frontend.
- Backend API service.
- Admin dashboard.
- API management.
- User management.
- Audit logs.
- Local seed data as fallback only.

Remove from active product scope:

- Admin scenic spot CRUD.
- Admin hotel CRUD.
- Admin food CRUD.
- Knowledge base management.
- AI knowledge enhancement.
- External AI knowledge retrieval configuration.
- Knowledge base participation in travel generation.

The old database tables may remain as fallback seed storage, but they must not have admin CRUD pages or admin CRUD endpoints.

## Target Architecture

### User Frontend

The first screen is the travel planning workspace. The destination city must be free text input. The user should not be forced into a fixed city list.

Generated results should be shown as structured travel content:

- Overview.
- Daily timeline.
- Scenic recommendations.
- Hotel or stay-area recommendations.
- Food recommendations.
- Weather and clothing advice.
- Route and transport suggestions.
- Budget advice.
- Data source and fallback state.

### Admin Frontend

The admin system has exactly four main modules:

- Dashboard.
- API Management.
- User Management.
- Audit Logs.

The admin navigation must not show:

- Data Management.
- Knowledge Base Management.
- AI Knowledge Enhancement.
- External Knowledge Retrieval.

### API Management

API Management is split into two provider categories:

- Amap Web Service.
- Large Model Service.

Amap Web Service uses one backend Web Service Key for:

- POI search.
- Weather.
- Geocoding.
- Route planning.

Frontend Amap JS Key remains separate and is not part of the backend Web Service Key.

Large Model Service should prioritize China-friendly providers in presets:

- DeepSeek.
- Qwen.
- Zhipu.
- Kimi.
- Ollama local model.
- OpenAI-compatible custom provider.

The API page should focus on practical setup:

- Choose provider.
- Enter API Key.
- Save.
- Test connection.
- Enable or disable.
- Show masked saved key.
- Show clear connection result.

It should not expose low-level endpoint templates to normal users unless a custom provider is selected.

### Backend

Keep public and admin APIs needed by the new product:

- Health.
- Auth.
- Travel planning.
- User travel plans.
- Admin external API configs.
- Admin users.
- Admin audit logs.

Remove or disable old admin APIs:

- `/api/admin/scenic-spots`
- `/api/admin/hotels`
- `/api/admin/foods`
- `/api/admin/knowledge-documents`
- `/api/admin/knowledge-chunks`
- `/api/admin/ai-retrieval-configs`

Travel generation must not depend on knowledge base or AI retrieval services.

## Travel Generation Flow

Target flow:

```text
User request
-> validate and normalize destination city
-> fetch Amap POI candidates for scenic spots, hotels, food
-> fetch Amap weather
-> fetch geocoding and route data where available
-> fallback to local seed data only when no key, no result, or external API failure
-> build candidate context
-> use large model to produce structured JSON
-> validate JSON against destination city and candidate data
-> fallback to deterministic rule plan when model fails
-> return structured response with data source notes
```

Hard requirements:

- No fixed Chengdu template for arbitrary city input.
- If user enters Zhengzhou, result city and generated content must not become Chengdu.
- If external data is unavailable and no local data exists for the requested city, return a clear insufficient-data message instead of inventing places.
- Local seed data is fallback only.

## Data And Persistence

Preserve persistent user/admin data:

- Users.
- Saved travel plans.
- External API configs.
- Audit logs.

Do not delete `backend/data` during development. Before backend restarts or risky persistence changes, create a backup under `backend/backups`.

Old scenic/hotel/food records may remain for fallback behavior. They are no longer managed through admin CRUD.

## Testing Strategy

Frontend admin tests:

- Admin navigation only shows Dashboard, API Management, User Management, Audit Logs.
- Removed modules do not appear in rendered admin UI.
- API presets only expose Amap Web Service and Large Model Service categories.
- Old `map`, `weather`, `search` categories are not user-facing categories.
- Saved API Key remains masked after save/edit.

Backend tests:

- Old admin CRUD and knowledge/retrieval endpoints are not exposed.
- Travel generation has no dependency on knowledge retrieval.
- Destination city is respected for non-Chengdu input.
- Amap Web Service config can serve POI, weather, geocode, and route abilities through one provider key.
- No-key local run still returns either seed-backed data or a clear insufficient-data response.

Verification commands:

```powershell
cd backend
mvn.cmd "-Dmaven.repo.local=.m2" test

cd ..\admin-frontend
npm test
npm run build

cd ..\frontend
npm test
npm run build
```

If a project has no test script, record that explicitly and run the available build command.

## Implementation Order

1. Refactor admin frontend navigation and service helpers.
2. Remove or disable backend old admin controllers.
3. Clean API management presets and tests.
4. Remove knowledge/retrieval participation from travel generation.
5. Change destination resource selection to Amap-first and seed-fallback.
6. Update user frontend city input and result display if needed.
7. Run full backend, admin frontend, and user frontend verification.

## Acceptance Criteria

- Admin page only exposes the four allowed modules.
- API Management has two main categories: Amap Web Service and Large Model Service.
- Amap Web Service uses one backend key for POI, weather, geocode, and route.
- Removed old admin endpoints are not available.
- Travel generation does not use knowledge base or AI retrieval services.
- Destination city remains the user's input city.
- No-key local startup still works.
- Existing saved data in `backend/data` is not wiped by code changes or restarts.
