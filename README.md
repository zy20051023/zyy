# AI 智能旅游行程规划系统

这是一个面向自由行用户的 AI 智能旅游助手。用户输入目的城市、出行天数、人数、预算、交通方式、旅行偏好和特殊需求后，系统会生成景点、酒店、美食、路线、每日时间安排、预算估算和旅行建议。

当前项目目标是先做到“像 GitHub 项目一样可以在本地运行”。系统默认不要求外部 API Key，也不要求安装独立数据库；有 Key 时优先使用高德 Web 服务和大模型增强，无 Key 时使用项目内置 seed 数据兜底，保证本地可演示。

## 项目方向

当前方向已经调整为“轻后台 + 外部实时数据 + 结构化行程”：

- 用户端是项目核心，重点解决任意城市输入后生成可信行程的问题。
- 后台不再做景点、酒店、美食 CRUD 数据运营。
- 后台不再做知识库管理和 AI 知识增强模块。
- 后台只保留 API 管理、用户管理、操作日志等运维能力。
- 高德天气、地理编码、路线、POI 搜索统一使用同一个高德 Web 服务 Key。
- 大模型只负责组织行程、解释推荐理由、生成建议，不凭空编造地点。
- 本地 seed 数据只作为没有外部 Key 时的兜底，不作为后台维护主数据。

推荐数据流：

```text
用户输入旅行需求
-> 后端标准化城市、人数、预算、偏好
-> 优先调用高德 POI 搜索景点、酒店、美食
-> 调用高德天气获取目的城市天气
-> 调用高德地理编码和路线能力补充坐标、距离、耗时
-> 后端整理候选数据并做规则排序
-> 大模型生成结构化行程 JSON 和自然语言解释
-> 前端展示地图、时间线、推荐卡片、预算和建议
```

## 项目结构

```text
.
├── backend/          Spring Boot 后端 API
├── frontend/         Vue + Vite 用户端
├── admin-frontend/   Vue + Vite 后台端
├── docs/             立项、PRD、技术方案、路线文档
└── 项目说明文档.md    给其他 AI 读取的总说明
```

## 技术栈

- 前端：Vue 3、Vite、原生 CSS
- 后端：Spring Boot 2.7、Java 11、Maven
- 数据：H2 文件数据库、Spring Data JPA，可选 MySQL profile
- 外部服务：高德 Web 服务、大模型 OpenAI-compatible API

## 本地运行

为了不污染本机环境，本项目不要求全局安装依赖，不写系统环境变量，不强制安装数据库。Maven 和 npm 缓存建议放在项目目录内。

### 1. 启动后端

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" spring-boot:run
```

后端默认运行在：

```text
http://localhost:8080
```

健康检查：

```text
http://localhost:8080/api/health
```

H2 控制台：

```text
http://localhost:8080/h2-console
```

连接信息：

```text
JDBC URL: jdbc:h2:file:./data/travel_assistant
User Name: sa
Password: 留空
```

### 2. 启动用户端

```powershell
cd frontend
npm install --cache .npm-cache
npm run dev
```

用户端默认运行在：

```text
http://127.0.0.1:5173
```

### 3. 启动后台端

```powershell
cd admin-frontend
npm install --cache .npm-cache
npm run dev
```

后台端默认运行在：

```text
http://127.0.0.1:5174
```

本地三端口约定：

```text
backend:        http://localhost:8080
user frontend:  http://127.0.0.1:5173
admin frontend: http://127.0.0.1:5174
```

## 当前功能范围

用户端：

- 注册、登录
- 填写旅行需求
- 生成旅行计划
- 展示景点、酒店、美食推荐
- 展示每日时间线和路线信息
- 展示预算估算、天气穿衣和旅行建议
- 保存历史行程和收藏行程
- 地图区域展示行程点位和路线预览

后台端：

- 管理员登录
- API 管理：高德 Web 服务、大模型 API
- 用户管理：查看用户、启用/停用用户、查看用户行程
- 操作日志：记录后台关键配置和管理动作

已取消当前范围：

- 后台景点、酒店、美食数据管理
- 后台知识库管理
- AI 知识增强和外部知识检索配置
- 用知识库参与行程生成

## 核心接口

行程生成：

```text
POST /api/travel-plans/generate
```

普通用户：

```text
POST /api/users/register
POST /api/users/login
GET   /api/user/travel-plans
POST  /api/user/travel-plans
GET   /api/user/travel-plans/{id}
PATCH /api/user/travel-plans/{id}/favorite
```

后台登录：

```text
POST /api/auth/login
```

后台保留接口：

```text
GET/POST/PUT/PATCH /api/admin/external-api-configs
GET/PATCH          /api/admin/users
GET                /api/admin/audit-logs
```

以下后台接口已从当前后台 API 表面移除，不应恢复为管理入口：

```text
/api/admin/scenic-spots
/api/admin/hotels
/api/admin/foods
/api/admin/knowledge-documents
/api/admin/knowledge-chunks
/api/admin/ai-retrieval-configs
```

## 管理员账号

本地开发默认账号：

```text
账号：admin
密码：通过 ADMIN_PASSWORD 环境变量设置
```

启动后端前需要配置：

```text
ADMIN_PASSWORD=你的管理员密码
ADMIN_TOKEN=你的管理员Token
```

## 外部 API 配置

默认情况下系统可以无 Key 运行。需要真实数据时，优先配置高德 Web 服务 Key：

```powershell
cd backend
$env:AMAP_WEB_SERVICE_KEY='your_amap_web_service_key'
mvn "-Dmaven.repo.local=.m2" spring-boot:run "-Dspring-boot.run.arguments=--external-info.search-enabled=true --external-info.search-provider=amap --external-info.weather-provider=amap --external-info.map-provider=amap"
```

后端配置方向：

```properties
external-info.amap-web-service-key=${AMAP_WEB_SERVICE_KEY:}
external-info.search-enabled=true
external-info.search-provider=amap
external-info.weather-provider=amap
external-info.map-provider=amap
```

说明：

- 高德 Web 服务 Key 用于后端 HTTP 服务，包括天气、地理编码、路线规划、POI 搜索。
- 前端高德 JS API Key 只用于浏览器地图展示，和后端 Web 服务 Key 分开管理。
- 天气、地图、搜索不应在后台做成三个互相无关的高德 Key 配置入口。

前端地图展示如需真实高德 JS 地图，使用：

```powershell
cd frontend
$env:VITE_AMAP_JS_KEY='your_amap_js_key'
$env:VITE_AMAP_JS_SECURITY_JSCODE='your_amap_js_security_jscode'
npm run dev
```

大模型配置示例：

```powershell
cd backend
$env:DEEPSEEK_API_KEY='your_deepseek_key'
mvn "-Dmaven.repo.local=.m2" spring-boot:run "-Dspring-boot.run.arguments=--external-info.llm-enabled=true --external-info.llm-provider=deepseek"
```

```properties
external-info.llm-enabled=true
external-info.llm-provider=deepseek
external-info.llm-api-key=${DEEPSEEK_API_KEY:}
external-info.llm-endpoint=https://api.deepseek.com/chat/completions
external-info.llm-model=deepseek-v4-flash
```

## 不污染本机环境约定

- 不执行全局安装命令，例如 `npm install -g`
- 不修改系统环境变量
- 不强制安装 MySQL、Redis、Nginx 等外部服务
- Maven 依赖缓存放在 `backend/.m2`
- npm 缓存放在项目内 `.npm-cache`
- 构建产物只生成在项目目录内

## 后续开发重点

1. 优化用户端为“输入表单 + 地图 + 每日时间线 + 推荐卡片”的工作台。
2. 强化后端结构化 JSON 校验，避免大模型返回其他城市或虚构地点。
3. 完善高德 POI、天气、地理编码、路线调用结果的结构化展示。
4. 保持无 Key 本地运行能力，seed 数据仅作为兜底。
# 本地试用脚本

为了让别人像 GitHub 项目一样快速本地试用，可以使用项目内脚本，不需要全局安装依赖：

```powershell
.\scripts\start-local.ps1 -Install
```

说明：

- `-Install` 会在 `frontend/` 和 `admin-frontend/` 内执行 `npm install --cache .npm-cache`。
- 后端 Maven 依赖仍使用 `backend/.m2`。
- 日志写入 `runtime/logs/`。
- PID 写入 `runtime/pids/`。

停止本地服务：

```powershell
.\scripts\stop-local.ps1
```

上线前本地检查：

```powershell
.\scripts\check-release.ps1
```

该脚本会依次执行后端 `clean test`、用户端结构测试与构建、后台端测试与构建。
