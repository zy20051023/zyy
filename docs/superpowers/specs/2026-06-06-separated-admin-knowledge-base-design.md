# 历史文档提示

本文档已被 `docs/superpowers/plans/2026-06-08-light-admin-poi-planning.md` 和核心文档覆盖。当前项目已取消后台数据管理、知识库管理、AI 知识增强和外部知识检索配置，后续开发不得按本文档恢复这些模块。

# Separated Admin And Knowledge Base Design

## Goal

将当前演示型单页应用升级为正式的前后端分离架构：用户端系统、后台管理系统、后端 API 服务三者边界清晰。后台管理系统必须是独立前端项目，并新增知识库管理与 AI 外部知识检索配置能力。

## Target Structure

```text
backend/          Spring Boot API 服务，默认端口 8080
frontend/         用户端系统，Vue/Vite，默认端口 5173
admin-frontend/   后台管理系统，Vue/Vite，默认端口 5174
```

## System Boundaries

### 用户端系统 `frontend/`

只面向普通游客或注册用户，不放管理员功能。

功能范围：

- 用户注册、登录、退出。
- 智能旅游助手：填写旅行需求并生成行程。
- 行程结果展示：每日安排、景点、酒店、美食、预算、路线、建议。
- 用户历史行程、收藏行程。
- 调用后端用户接口与行程生成接口。

不得包含：

- 景点/酒店/美食 CRUD。
- API Key 配置。
- 知识库上传。
- 用户管理。
- 管理员登录。

### 后台管理系统 `admin-frontend/`

只面向管理员/运营人员，是独立项目、独立端口、独立登录态。

第一版菜单：

- 工作台：首页统计、服务状态、待处理提醒。
- 数据管理：城市、景点、酒店、美食。
- API 管理：地图、天气、搜索、大模型 provider 和 endpoint 配置。
- 用户管理：用户列表、状态、基础资料、用户行程记录。
- 知识库管理：文档上传、解析状态、知识片段查看、启用/停用、删除。
- AI 外部知识检索配置：检索源配置、检索开关、默认策略、测试检索。
- 系统设置：后续放管理员账号、操作日志、权限等。

后台界面形态：

- 管理系统布局：左侧菜单、顶部栏、内容区。
- 登录页独立显示。
- 每个模块是独立页面，不再和用户端助手混在一个屏幕。
- 表格、筛选、分页、编辑弹窗或编辑页应符合后台系统使用习惯。

### 后端服务 `backend/`

只提供 API、数据库、业务逻辑和 AI/知识库能力。后端根路径可以保留提示页，但不承担后台管理 UI。

已有能力继续保留：

- 行程生成。
- 用户注册登录和用户行程。
- 管理员登录与 `/api/admin/**` 保护。
- 景点、酒店、美食管理接口。
- 统一 API 管理中心。
- 天气、地图、搜索、大模型 managed client 和 fallback。

新增能力：

- 知识库文档上传、解析、切分、入库。
- 知识片段检索。
- 行程生成时可选使用知识库增强。
- AI 外部知识检索配置。

## Knowledge Base Backend Design

### Data Model

新增表建议：

```text
knowledge_document
- id
- title
- original_filename
- file_type
- storage_path
- status              uploaded / parsing / ready / failed / disabled
- enabled
- source_type         upload / external
- summary
- error_message
- created_at
- updated_at

knowledge_chunk
- id
- document_id
- chunk_index
- title
- content
- tags
- enabled
- token_count
- created_at
- updated_at

ai_retrieval_config
- id
- name
- retrieval_type      local_knowledge / external_search / hybrid
- provider
- endpoint
- auth_type
- api_key
- key_param_name
- request_template
- response_mapping
- enabled
- priority
- remark
- created_at
- updated_at
```

第一版不引入向量数据库，先使用数据库文本检索和关键词匹配，保证本地无额外依赖可运行。后续再升级 embedding、向量检索或接入外部 RAG 服务。

### Document Upload And Parsing

第一版支持文件类型：

- `.txt`
- `.md`
- `.pdf`
- `.docx`

解析策略：

- `.txt` / `.md`：按 UTF-8 文本读取。
- `.pdf`：使用 Java PDF 解析库提取文本。
- `.docx`：使用 Apache POI 提取段落文本。
- 解析失败时文档状态改为 `failed`，记录 `errorMessage`。

切分策略：

- 按段落和长度切分。
- 每个 chunk 保持 500 到 1200 中文字符左右。
- 保留文档标题、chunk 顺序、标签和启用状态。

### Retrieval Flow

```text
用户生成行程
-> 后端组装基础行程上下文
-> 如果启用本地知识库检索
   -> 根据目的地、偏好、景点名、关键词检索 knowledge_chunk
   -> 取 Top N 片段加入 AI/规则增强上下文
-> 如果启用外部知识检索
   -> 按 ai_retrieval_config 调用外部搜索/知识 API
   -> 解析结果加入上下文
-> 生成行程概览、提醒、补充建议
```

第一版要求：

- 知识检索失败不能中断行程生成。
- 外部检索失败不能中断行程生成。
- 返回结果里应保留来源说明或提醒，方便用户知道哪些内容来自知识库或外部检索。

## Admin APIs

新增后端接口建议：

```text
GET    /api/admin/users
GET    /api/admin/users/{id}
GET    /api/admin/users/{id}/travel-plans
PATCH  /api/admin/users/{id}/status

GET    /api/admin/knowledge-documents
POST   /api/admin/knowledge-documents
GET    /api/admin/knowledge-documents/{id}
DELETE /api/admin/knowledge-documents/{id}
PATCH  /api/admin/knowledge-documents/{id}/enable
PATCH  /api/admin/knowledge-documents/{id}/disable
POST   /api/admin/knowledge-documents/{id}/reparse

GET    /api/admin/knowledge-documents/{id}/chunks
PATCH  /api/admin/knowledge-chunks/{id}/enable
PATCH  /api/admin/knowledge-chunks/{id}/disable
DELETE /api/admin/knowledge-chunks/{id}

GET    /api/admin/ai-retrieval-configs
POST   /api/admin/ai-retrieval-configs
PUT    /api/admin/ai-retrieval-configs/{id}
DELETE /api/admin/ai-retrieval-configs/{id}
PATCH  /api/admin/ai-retrieval-configs/{id}/enable
POST   /api/admin/ai-retrieval-configs/{id}/test
```

## Migration From Current Frontend

当前 `frontend/src/App.vue` 同时承载用户端和后台管理，需要拆分：

1. `frontend/` 保留用户端功能。
2. 新建 `admin-frontend/`。
3. 将当前管理员登录、数据管理、API 管理相关逻辑迁移到 `admin-frontend/`。
4. `frontend/` 移除 `数据管理` 页签和管理员相关状态。
5. 两个前端分别配置自己的 Vite dev server：
   - 用户端：5173
   - 后台端：5174

## Implementation Order

建议分阶段实施：

1. 搭建 `admin-frontend/` 独立项目和管理系统壳。
2. 从 `frontend/` 移除管理员模块，只保留用户端。
3. 迁移管理员登录、数据管理、API 管理到 `admin-frontend/`。
4. 新增用户管理后端接口与后台页面。
5. 新增知识库后端模型、上传解析接口与后台页面。
6. 新增 AI 外部知识检索配置后端接口与后台页面。
7. 将知识库检索接入行程生成流程。

## Testing Strategy

后端：

- 每个新 admin API 增加 MockMvc 测试。
- 文档解析服务增加单元测试，覆盖 txt/md/docx/pdf 的成功与失败。
- 知识检索服务增加本地数据库检索测试。
- 行程生成增加知识库启用/失败 fallback 测试。

前端：

- 第一版继续使用 `npm run build` 保证两个前端可构建。
- 核心页面通过本地浏览器冒烟：用户端首页、后台登录、后台菜单、知识库上传表单。

## Constraints

- 默认本地运行不要求真实 API Key、不要求 MySQL、不要求外部向量数据库。
- H2 + mock/fallback 仍必须可用。
- API Key 当前仍可沿用现有脱敏返回策略；后续再做加密存储。
- 后台和用户端登录态分离，localStorage key 不共用。
