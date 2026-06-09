# API 管理预设化重设计规格

## 背景

当前后台 `API 管理` 第一版已经完成统一配置中心，但页面把 `abilityType`、`provider`、`endpointType`、`url`、`method`、`authType`、`requestTemplate`、`responseMapping` 等底层字段全部直接暴露给管理员。这个模型对开发者灵活，但对真实后台运营人员偏复杂，也不符合不同 API 厂商的实际接入差异。

调研真实 API 控制台后，本次重设计采用更接近主流产品的组织方式：

- 高德 Web 服务 API 以“创建应用、获取 Key”为核心入口，管理员关注应用、Key 和服务能力，而不是手写每个 endpoint 模板：https://lbs.amap.com/api/webservice/summary
- Google Cloud API Keys 管理强调 Key 名称、API 限制、应用限制和轮换：https://docs.cloud.google.com/docs/authentication/api-keys
- Stripe API Keys 区分标准 Key、受限 Key、IP 限制、轮换和备注：https://docs.stripe.com/keys
- Twilio API Keys 强调按具体人员或子系统创建独立 Key，并支持 Restricted Key 降低权限：https://www.twilio.com/docs/iam/api-keys
- OpenAI API Platform 按项目管理 API Key 和权限：https://help.openai.com/en/articles/9186755-managing-projects-in-the-api-platform
- DeepSeek 与 Ollama 等大模型厂商常采用 OpenAI-compatible 接入方式，但需要配置不同 Base URL、模型名和 Key：https://api-docs.deepseek.com/ 与 https://docs.ollama.com/api/openai-compatibility

因此，后台 API 管理应从“通用 endpoint 表单”调整为“能力卡片 + 厂商预设 + 高级配置”的体验。

## 目标

- 降低管理员接入 API 的理解成本。
- 保留当前后端统一 API 管理中心，不推倒重做数据库和运行时。
- 每个模块可以接入不同 API 和不同 Key，仍在一个后台入口集中管理。
- 地图、天气、搜索、大模型、AI 外部检索分别有适合自身业务的配置表单。
- 自定义 API 和底层 endpoint 编辑保留在高级配置中，供开发者或高级管理员使用。
- 默认本地无真实 API Key 时仍可运行，继续回退 mock 或 properties 配置。

## 非目标

- 本阶段不新增真实 Key 加密存储，仍沿用当前第一版明文字段和脱敏返回机制。
- 本阶段不改造数据库表结构。
- 本阶段不把 AI 外部检索配置并入 `external_api_config` 表；先在 UI 层保持风格统一。
- 本阶段不做 API 调用历史、额度统计、费用统计和告警。
- 本阶段不加入脚本执行能力。

## 目标体验

### API 管理首页

页面顶部显示能力分组，而不是两个大型底层表单：

- 地图服务
- 天气服务
- 搜索服务
- 大模型服务
- AI 外部检索

每个能力卡片展示：

- 当前启用 provider
- Key 是否已配置
- 已启用能力数量，例如地理编码、路线规划、POI 搜索
- 最近测试状态
- 操作按钮：配置、测试、启用、停用

管理员进入某个能力后，先选择厂商预设，再填写该厂商必要字段。只有展开“高级配置”时才显示 URL、method、请求模板和响应映射。

### 地图服务

供应商预设：

- 高德地图
- 百度地图
- 腾讯位置服务
- Google Maps
- 自定义

普通配置字段：

- provider
- 显示名称
- API Key
- 安全 Key 或服务端签名密钥，可选
- 启用能力：地理编码、路线规划、POI 搜索
- 默认城市，可选
- 测试地址、起点、终点

预设行为：

- 高德地图自动生成 `geocode` 和 `walking-route` endpoint 模板；历史保存过的 `route` endpoint 继续兼容。
- 自定义 provider 进入高级配置，由管理员或开发者手动维护 endpoint。

### 天气服务

供应商预设：

- 高德天气
- 和风天气
- OpenWeather
- 自定义

普通配置字段：

- provider
- 显示名称
- API Key
- 城市编码策略：城市名、adcode、经纬度
- 默认城市
- 测试城市

预设行为：

- 高德天气自动生成 `weather-live` endpoint 模板。
- 城市编码策略只影响测试变量和请求模板，不改变当前业务 DTO。

### 搜索服务

供应商预设：

- 高德 POI
- Google Places
- SerpAPI
- 自定义

普通配置字段：

- provider
- 显示名称
- API Key
- 搜索类型：POI、网页、地点详情
- 默认城市
- 测试关键词

预设行为：

- 高德 POI 自动生成 `poi-search` endpoint 模板。
- 网页搜索类 provider 第一阶段可以只保存配置，不强制接入旅行生成。

### 大模型服务

供应商预设：

- OpenAI-compatible
- OpenAI
- DeepSeek
- 通义千问
- 智谱
- Ollama 本地模型
- 自定义

普通配置字段：

- provider
- 显示名称
- Base URL
- API Key
- 模型名
- temperature
- max tokens
- 测试提示词

预设行为：

- OpenAI、DeepSeek、Ollama 等都生成 `chat-completions` endpoint。
- DeepSeek 使用 OpenAI API 格式但默认 Base URL 与模型名不同。
- Ollama 默认 Base URL 为 `http://localhost:11434/v1/`，API Key 字段允许填占位值。

### AI 外部检索

AI 外部检索仍使用现有 `/api/admin/ai-retrieval-configs` 后端接口，但 UI 风格和 API 管理保持一致：

- Web Search
- Knowledge Search
- Vector Search
- 自定义

普通配置字段：

- 检索类型
- provider
- 显示名称
- endpoint URL
- 认证方式
- API Key
- 测试 query

高级配置继续包含请求模板和响应映射。

## 数据映射

本阶段不改数据库。预设表单提交时，前端把普通字段转换成当前后端已支持的数据结构。

`external_api_config` 映射：

- `abilityType`：来自能力卡片，例如 `map`、`weather`、`search`、`llm`
- `provider`：来自预设选择，例如 `amap`、`deepseek`、`ollama`
- `displayName`：来自表单显示名称
- `enabled`：来自表单开关
- `priority`：默认 10，可在高级配置中调整
- `remark`：由 UI 写入简短备注，例如 Base URL 或启用能力摘要

普通模式重复保存同一 `abilityType + provider` 时，前端优先更新已有 `external_api_config`，不新增重复 provider；同一配置下的 endpoint 按 `endpointType` 复用，未勾选的预设能力保存为停用 endpoint，避免旧 endpoint 残留影响“测试配置”结果。

`external_api_endpoint` 映射：

- `endpointType`：由预设决定，例如 `geocode`、`walking-route`、`weather-live`、`poi-search`、`chat-completions`
- `url`：由预设 URL 或高级配置输入生成
- `method`：由预设决定，通常为 `GET` 或 `POST`
- `authType`：由预设决定，例如 `query-key` 或 `bearer`
- `apiKey`：来自普通配置表单；每个 endpoint 可独立保存
- `keyParamName`：由预设决定，例如 `key` 或 `Authorization`
- `requestTemplate`：由预设生成，可在高级配置中覆盖
- `responseMapping`：由预设生成，可在高级配置中覆盖
- `enabled`：由普通配置中的能力开关决定

如果一个 provider 下有多个 endpoint，第一阶段可以把同一个 API Key 写入多个 endpoint。后续如果需要每个 endpoint 独立 Key，高级配置仍可单独编辑。

## 前端结构

`admin-frontend/src/services/adminApi.js` 新增纯函数：

- `apiCapabilityCards`：能力卡片定义。
- `apiProviderPresets`：每个能力可选 provider、字段、默认 endpoint 模板。
- `buildApiConfigDraft(capability, providerPreset, form)`：生成当前后端 config payload。
- `buildApiEndpointDrafts(capability, providerPreset, form)`：生成 endpoint payload 列表。
- `summarizeApiConfig(config)`：把后端 config 转成卡片状态。

`admin-frontend/src/AdminApp.vue` 调整：

- API 页面改成左侧能力卡片、右侧配置面板。
- 默认只显示普通字段。
- 使用 `<details>` 或折叠区域承载高级配置。
- 保留现有 endpoint 列表、测试和删除能力，但移动到高级配置区域。
- AI 外部检索页面先不合并路由，只统一视觉和字段组织，避免跨模块改动过大。

## 后端结构

后端接口保持不变：

```text
GET    /api/admin/external-api-configs
POST   /api/admin/external-api-configs
PUT    /api/admin/external-api-configs/{id}
DELETE /api/admin/external-api-configs/{id}
PATCH  /api/admin/external-api-configs/{id}/enable
POST   /api/admin/external-api-configs/{configId}/endpoints
PUT    /api/admin/external-api-configs/{configId}/endpoints/{endpointId}
DELETE /api/admin/external-api-configs/{configId}/endpoints/{endpointId}
POST   /api/admin/external-api-configs/{configId}/endpoints/{endpointId}/test
```

第一阶段不新增后端 preset 接口。前端预设负责把管理员填写的普通字段翻译成现有 DTO。这样能最快修正后台体验，同时避免破坏已经通过测试的 DB-first 运行时链路。

后端后续可选增强：

- 增加 `/api/admin/external-api-presets`，由后端返回内置预设，方便前后端共用。
- 增加配置有效性校验，例如同一 provider 必需 endpoint 是否齐全。
- 增加 Key 加密存储、轮换记录、测试记录和操作日志。

## 错误处理

- 普通配置保存失败时，页面展示后端返回错误消息，不清空表单。
- API Key 留空且编辑已有 endpoint 时，继续沿用当前后端规则：保留原 Key。
- 预设生成多个 endpoint 时，如果任意一个保存失败，页面提示失败 endpoint，并刷新当前 provider 配置。
- endpoint 测试失败只显示 provider、endpointType、状态码和响应预览，不回显明文 Key。
- 未配置真实 API Key 时，业务生成流程继续走 mock 或 properties 兜底。

## 测试策略

前端单元测试：

- `buildApiConfigDraft` 能从地图、天气、搜索、大模型表单生成正确 config payload。
- `buildApiEndpointDrafts` 能为高德地图生成 `geocode` 和 `walking-route` endpoint，并复用历史 `route` 配置。
- `buildApiEndpointDrafts` 能为高德天气生成 `weather-live` endpoint。
- `buildApiEndpointDrafts` 能为高德 POI 生成 `poi-search` endpoint。
- `buildApiEndpointDrafts` 能为 DeepSeek 或 OpenAI-compatible 生成 `chat-completions` endpoint。
- `summarizeApiConfig` 能识别启用 provider、endpoint 数量和 Key 配置状态。
- 空 Key 编辑时 payload 保持 `apiKey: ''`，确保后端保留原 Key。

前端构建验证：

```powershell
cd admin-frontend
npm test
npm run build
```

后端回归验证：

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test
```

浏览器验证：

- 打开 `http://127.0.0.1:5174`。
- 登录后台。
- 进入 API 管理。
- 查看能力卡片是否按地图、天气、搜索、大模型分组。
- 选择高德地图预设，填写测试 Key，保存后能看到 provider 和 endpoint 摘要。
- 展开高级配置，确认仍能编辑、测试、删除 endpoint。

## 实施顺序

1. 在 `admin-frontend/src/services/adminApi.js` 增加能力卡片、provider 预设和 payload 构建函数。
2. 先写前端单元测试覆盖预设到现有后端 DTO 的映射。
3. 重构 `AdminApp.vue` 的 API 管理区，把底层表单改为能力卡片和预设表单。
4. 保留现有 endpoint 高级编辑、测试和删除功能。
5. 调整 `admin-frontend/src/styles.css`，让 API 管理保持后台管理系统风格。
6. 运行前端测试、前端构建和后端回归测试。
7. 使用浏览器验证后台 API 管理页面。

## 自检结论

- 本规格聚焦后台 API 管理体验重构，没有扩大到 Key 加密、统计计费或后端重建。
- 数据映射全部落在当前已存在的 `external_api_config` 和 `external_api_endpoint`。
- 每个能力可以使用不同 provider 和不同 Key，不会误解为全局共用一个 Key。
- 高级配置仍保留通用性，满足后续替换地图、天气、搜索、大模型和自定义 API 的需要。
