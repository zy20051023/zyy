# external 模块说明

该模块专门管理外部 API 能力，避免天气、地图、搜索、大模型等第三方接口逻辑散落在业务代码中。

## 包结构

```text
external
├─ api      后台 API 配置中心、运行时解析、模板渲染和 JSON 路径读取
├─ client   第三方 API 原始调用客户端，以及 DB-first managed client
├─ config   外部 API 配置项，例如开关、provider、api key
├─ dto      外部 API 补全后返回给业务层的数据结构
└─ service  对业务层暴露的统一补全服务
```

## 当前实现

- `ExternalInfoProperties`：统一读取 `external-info.*` 配置
- `ExternalInfoDto`：返回天气、路线、数据来源和提醒
- `ExternalInfoService`：业务层调用的统一接口
- `MockExternalInfoService`：无 API Key 时使用的模拟实现
- `external.api.model.ExternalApiConfig`：能力级 provider 配置实体
- `external.api.model.ExternalApiEndpoint`：endpoint 级 URL、认证、Key、模板、映射配置实体
- `external.api.service.ExternalApiConfigService`：后台 CRUD、启用互斥、Key 保留和脱敏
- `external.api.runtime.ExternalApiRuntimeService`：运行时读取启用配置并按模板调用 endpoint
- `external.api.util.ExternalApiTemplateRenderer`：请求模板占位符渲染
- `external.api.util.JsonPathReader`：响应字段路径读取，例如 `geocodes[0].location`
- `WeatherClient`：天气能力抽象接口
- `ManagedWeatherClient`：优先读取 API 管理中心配置，失败时回退到原天气客户端
- `MockWeatherClient`：默认天气建议实现，无需 API Key
- `AmapWeatherClient`：高德天气 API 实现，需配置 `external-info.weather-provider=amap` 和 `AMAP_WEATHER_KEY`
- `WeatherClientFactory`：返回 DB-first managed 天气客户端，内部 fallback 仍按 properties 选择真实天气或 mock 天气
- `MapClient`：地图路线能力抽象接口
- `ManagedMapClient`：优先读取 API 管理中心配置，失败时回退到原地图客户端
- `MockMapClient`：默认路线建议实现，无需 API Key
- `AmapMapClient`：高德地理编码和步行路线 API 实现，需配置 `external-info.map-provider=amap` 和 `AMAP_MAP_KEY`
- `MapClientFactory`：返回 DB-first managed 地图客户端，内部 fallback 仍按 properties 选择真实地图或 mock 地图
- `SearchClient`：搜索补全能力抽象接口
- `ManagedSearchClient`：优先读取 API 管理中心配置，失败时回退到原搜索客户端
- `MockSearchClient`：默认搜索提醒实现，无需 API Key
- `AmapSearchClient`：高德 POI 关键字搜索 API 实现，需配置 `external-info.search-enabled=true`、`external-info.search-provider=amap` 和 `AMAP_SEARCH_KEY`
- `SearchClientFactory`：返回 DB-first managed 搜索客户端，内部 fallback 仍按 properties 选择真实搜索或 mock 搜索
- `LlmClient`：大模型文案增强能力抽象接口
- `ManagedLlmClient`：优先读取 API 管理中心配置，失败时回退到原大模型客户端
- `MockLlmClient`：默认大模型兜底文案实现，无需 API Key
- `OpenAiCompatibleLlmClient`：兼容 OpenAI Chat Completions 的大模型实现，需配置 `external-info.llm-enabled=true`、`external-info.llm-provider=openai-compatible` 和 `OPENAI_API_KEY`
- `LlmClientFactory`：返回 DB-first managed 大模型客户端，内部 fallback 仍按 properties 选择真实大模型或 mock 大模型

## API 管理中心

后台 `API 管理` 页签调用 `/api/admin/external-api-configs` 系列接口，继续使用现有管理员 Token 保护。

数据模型：

- `external_api_config`：`abilityType`、`provider`、`displayName`、`enabled`、`priority`、`remark`
- `external_api_endpoint`：`endpointType`、`url`、`method`、`authType`、`apiKey`、`keyParamName`、`requestTemplate`、`responseMapping`、`enabled`

规则：

- 同一个 `abilityType` 第一版只允许一个 provider 启用；启用新 provider 会自动停用同类其他 provider。
- 每个 endpoint 可独立配置 API Key，不使用一个全局 Key。
- 列表返回时 Key 只返回脱敏值；编辑 endpoint 时 `apiKey` 留空会保留原 Key。
- 无启用配置、配置缺失、调用失败或映射失败时，managed client 会回退到原 properties/mock 客户端。

请求模板示例：

```json
{
  "query": {
    "city": "{{city}}",
    "address": "{{spotAddress}}"
  }
}
```

响应映射示例：

```json
{
  "locationPath": "geocodes[0].location",
  "distancePath": "route.paths[0].distance",
  "durationPath": "route.paths[0].duration"
}
```

第一版模板只支持占位符替换、query/body 构造和 JSON 路径读取，不执行管理员输入的脚本。

Endpoint 测试：

```http
POST /api/admin/external-api-configs/{configId}/endpoints/{endpointId}/test
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```

```json
{
  "variables": {
    "city": "Chengdu",
    "spotName": "SpotA",
    "spotAddress": "AddressA",
    "origin": "104.060000,30.670000",
    "destination": "104.050000,30.650000",
    "prompt": "Please return a short travel suggestion."
  }
}
```

配置测试：

```http
POST /api/admin/external-api-configs/{configId}/test
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```

配置测试会对该 config 下所有已启用 endpoint 逐个发起真实测试调用，并返回 `success`、`provider`、`abilityType`、`totalCount`、`passedCount`、`failedCount` 和每个 endpoint 的诊断 `results`。如果没有启用 endpoint，会返回 `success=false` 和 `No enabled endpoint is configured.`。

测试接口会按指定 config/endpoint 的 URL、method、authType、apiKey、requestTemplate 发起真实调用，并返回 `success`、`provider`、`endpointType`、`statusCode`、`responsePreview`、`durationMs`、`mappedFields`。返回体不会包含明文 `apiKey`；测试失败时返回 `success=false` 和错误信息，不影响行程生成兜底流程。`authType` 支持 `query-key`、`header-key`、`bearer` 和兼容旧值 `bearer-token`；GET 扁平模板会作为 query 参数，POST 扁平模板会作为 JSON body。

## 天气配置

默认天气 provider 为 `mock`，本地运行不需要 API Key。切换高德天气时设置：

```properties
external-info.weather-provider=amap
external-info.weather-api-key=${AMAP_WEATHER_KEY:}
external-info.weather-default-city-code=510100
external-info.weather-city-codes=南京:320100,苏州:320500,西安:610100
```

内置城市 adcode 配置使用 ASCII 属性名，例如 `external-info.weather-city-code-chengdu=510100`。当前内置成都、重庆、北京、厦门、杭州、上海、广州、深圳、南京、苏州、西安、武汉、长沙、青岛、大理、丽江、三亚、天津。`ExternalInfoProperties.resolveWeatherCityCode` 负责把用户输入的中文城市名解析到对应 adcode，未覆盖城市回退到 `weather-default-city-code`；需要追加或覆盖时使用 `external-info.weather-city-codes=城市:adcode,城市:adcode`。

## 地图配置

默认地图 provider 为 `mock`，本地运行不需要 API Key。切换高德地图时设置：

```properties
external-info.map-provider=amap
external-info.map-api-key=${AMAP_MAP_KEY:}
external-info.map-geo-endpoint=https://restapi.amap.com/v3/geocode/geo
external-info.map-walking-endpoint=https://restapi.amap.com/v3/direction/walking
```

地图第一版对推荐列表前两个景点做高德地理编码，再调用步行路线接口估算距离和耗时。异常会由 `MockExternalInfoService` 捕获并返回提醒，不中断行程生成。

## 搜索配置

默认搜索开关为关闭，本地运行不需要 API Key。切换高德 POI 搜索时设置：

```properties
external-info.search-enabled=true
external-info.search-provider=amap
external-info.search-api-key=${AMAP_SEARCH_KEY:}
external-info.search-endpoint=https://restapi.amap.com/v3/place/text
```

搜索第一版对推荐列表前两个景点做高德 POI 关键字搜索，返回地址、商圈和官方开放信息确认提醒。异常会由 `MockExternalInfoService` 捕获并返回提醒，不中断行程生成。

## 大模型配置

默认大模型开关为关闭，本地运行不需要 API Key。切换 OpenAI-compatible 接口时设置：

```properties
external-info.llm-enabled=true
external-info.llm-provider=openai-compatible
external-info.llm-api-key=${OPENAI_API_KEY:}
external-info.llm-endpoint=https://api.openai.com/v1/chat/completions
external-info.llm-model=gpt-4o-mini
external-info.llm-max-tokens=700
```

大模型第一版只增强 `TravelPlanDto.overview` 和 `tips`，不替换结构化行程。异常会由 `TravelPlanService` 捕获并追加提醒，不中断行程生成。

## 后续真实 API 接入方式

建议新增：

- 更细粒度的搜索校验服务
- 更完整的大模型结构化行程生成与 JSON schema 校验

业务层仍然只依赖 `ExternalInfoService`，不要直接调用第三方客户端。

## 高德 Key 约定

高德天气、地理编码、路径规划、POI 搜索都属于后端 Web 服务 API 能力，可以共用一个 Web 服务 Key：

```properties
external-info.amap-web-service-key=${AMAP_WEB_SERVICE_KEY:}
```

如需拆分不同 Key，也可以继续使用：

```properties
external-info.weather-api-key=${AMAP_WEATHER_KEY:}
external-info.map-api-key=${AMAP_MAP_KEY:}
external-info.search-api-key=${AMAP_SEARCH_KEY:}
```

专用 Key 优先级高于共用 Key。前端地图展示使用的是高德 JS API Key 和安全密钥，不要和后端 Web 服务 Key 混用。
