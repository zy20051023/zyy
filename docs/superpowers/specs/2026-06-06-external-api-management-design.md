# 历史文档提示

本文档只保留为历史记录。当前项目已改为轻后台：后台仅保留 API 管理、用户管理、操作日志；高德 POI、天气、地理编码、路线共用一个高德 Web 服务 Key。不得再按本文档把 API 管理放回数据管理入口。

# 统一外部 API 管理中心设计

## 背景

项目已经接入天气、地图、搜索和大模型的第一版外部能力，但当前配置主要散落在 `application.properties` 与各能力客户端中。随着后续支持不同厂商和不同接口，继续按单个 provider 写死配置会让管理员无法按真实部署情况灵活接入 API。

本设计目标是在后端新增独立的 API 管理模块，并在后台管理页提供统一入口。管理员可以集中维护地图、天气、搜索、大模型等所有外部 API，但每个能力、每个 provider、每个 endpoint 都可以拥有自己的 Key、URL 和解析规则。

## 目标

- 后台统一管理所有第三方 API 配置。
- 支持 `map`、`weather`、`search`、`llm` 四类外部能力。
- 每个能力可以配置多套 provider 方案，例如高德地图、百度地图、腾讯地图。
- 每套 provider 方案下可以配置多个 endpoint，例如地图的地理编码和路线接口。
- 每个 endpoint 可独立配置 `apiKey`、认证方式、URL、请求模板和响应字段映射。
- 管理员启用或修改配置后，下次生成行程立即生效，不需要重启后端。
- 未配置、配置不完整或第三方调用失败时，继续回退到 mock 或 properties 默认配置，不中断行程生成。

## 非目标

- 第一版不做任意脚本执行能力。
- 第一版不要求所有第三方 API 都完全零代码适配。
- 第一版 API Key 先按明文字段保存，文档明确后续需要加密或接入密钥管理。
- 第一版不替换现有 `WeatherClient`、`MapClient`、`SearchClient`、`LlmClient` 对业务层暴露的接口。

## 数据模型

### `external_api_config`

能力级配置，一条记录代表一套 API provider 方案。

字段：

- `id`
- `abilityType`：固定为 `map`、`weather`、`search`、`llm`
- `provider`：例如 `amap`、`baidu`、`tencent`、`openai-compatible`
- `displayName`：后台展示名称
- `enabled`：是否启用
- `priority`：同能力多方案排序，第一版主要用于后续扩展
- `remark`：备注
- `createdAt`
- `updatedAt`

约束：

- 同一个 `abilityType` 第一版最多允许一个启用的 provider 方案。
- 管理员可以保存多套方案，但启用新方案时，系统自动关闭同类能力下其他方案。

### `external_api_endpoint`

具体接口配置。一套 provider 方案下可以有多个 endpoint，每个 endpoint 可以单独配置 Key。

字段：

- `id`
- `configId`
- `endpointType`：例如 `geocode`、`walking-route`、`weather-live`、`poi-search`、`chat-completions`
- `url`
- `method`：`GET` 或 `POST`
- `authType`：`query-key`、`bearer-token`、`none`
- `apiKey`
- `keyParamName`：例如高德为 `key`
- `requestTemplate`：JSON 字符串
- `responseMapping`：JSON 字符串
- `enabled`
- `createdAt`
- `updatedAt`

说明：

- 地图的 `geocode` 和 `walking-route` 可以共用同一个 Key，也可以分别配置不同 Key。
- 天气、搜索、大模型也分别维护自己的 endpoint 和 Key。
- API 管理中心是统一入口，不是统一使用一个全局 Key。

## 请求模板与响应映射

第一版只支持可控模板能力：

- 占位符替换，例如 `{{city}}`、`{{spotName}}`、`{{origin}}`、`{{destination}}`
- query 参数拼接
- JSON body 拼接
- JSON 字段路径读取

不支持执行管理员输入的脚本。

地图请求模板示例：

```json
{
  "query": {
    "address": "{{spotAddress}}",
    "city": "{{city}}"
  }
}
```

地图响应映射示例：

```json
{
  "locationPath": "geocodes[0].location",
  "distancePath": "route.paths[0].distance",
  "durationPath": "route.paths[0].duration"
}
```

大模型 endpoint 示例：

```json
{
  "model": "gpt-4o-mini",
  "maxTokens": 700
}
```

## 后台管理

后台“数据管理”新增 `API 管理` 页签，和景点、酒店、美食管理放在同一后台入口下，并继续使用现有管理员 Token 保护。

页面按能力分组：

- 地图 API
- 天气 API
- 搜索 API
- 大模型 API

管理员操作：

- 新增 API 方案
- 编辑 API 方案
- 启用或停用 API 方案
- 新增和编辑 endpoint
- 删除未启用方案或 endpoint
- 测试 endpoint 配置

Key 显示规则：

- 后台列表中 Key 默认脱敏显示。
- 编辑时允许输入新 Key。
- 如果管理员保存时 Key 留空，可以保留原 Key。

## 后端接口

新增后台接口：

```text
GET    /api/admin/external-api-configs
POST   /api/admin/external-api-configs
GET    /api/admin/external-api-configs/{id}
PUT    /api/admin/external-api-configs/{id}
DELETE /api/admin/external-api-configs/{id}
PATCH  /api/admin/external-api-configs/{id}/enable

POST   /api/admin/external-api-configs/{configId}/endpoints
PUT    /api/admin/external-api-configs/{configId}/endpoints/{endpointId}
DELETE /api/admin/external-api-configs/{configId}/endpoints/{endpointId}
POST   /api/admin/external-api-configs/{configId}/endpoints/{endpointId}/test
```

所有接口都走现有 `/api/admin/**` 鉴权拦截器。

## 运行时调用

业务层调用路径保持不变：

```text
TravelPlanService
-> ExternalInfoService
-> WeatherClient / MapClient / SearchClient / LlmClient
```

各 client 的配置来源调整为：

1. 查询数据库中当前能力启用的 `external_api_config`
2. 读取该配置下启用的 endpoint
3. 按 endpoint 的 URL、method、authType、apiKey、requestTemplate 发起请求
4. 按 responseMapping 解析响应
5. 组装现有 DTO 返回给业务层

回退规则：

- 没有启用配置：使用现有 mock 或 properties 默认配置
- 配置缺少必要 endpoint：返回提醒，不中断行程生成
- 第三方 API 调用失败：返回提醒，不中断行程生成
- responseMapping 无法解析字段：返回提醒，不中断行程生成

## 各能力第一版接入边界

### 地图

支持：

- `geocode` endpoint
- `walking-route` 或 `route` endpoint
- 坐标字段、距离字段、耗时字段映射

第一版仍只对推荐列表前两个景点生成路线摘要。

### 天气

支持：

- `weather-live` endpoint
- 城市编码或城市名参数模板
- 天气、温度、风向、风力、更新时间字段映射

已有城市 adcode 解析继续保留，后续可迁移到 API 管理模块或城市字典。

### 搜索

支持：

- `poi-search` endpoint
- 关键词和城市参数模板
- POI 名称、地址、商圈字段映射

第一版继续对推荐列表前两个景点做搜索补全。

### 大模型

支持：

- `chat-completions` endpoint
- `bearer-token` 认证
- model 与 maxTokens 配置
- OpenAI-compatible 响应解析

第一版仍只增强行程概览和提示，不替换结构化行程。

## 测试策略

后端测试：

- API 配置 CRUD
- 同类能力只允许启用一个 provider
- endpoint 独立 Key 保存与脱敏返回
- 配置缺失自动回退 mock
- 地图模板化 geocode + route 调用
- 天气模板化调用
- 搜索模板化调用
- 大模型配置读取与 OpenAI-compatible 调用
- 后台接口管理员 Token 保护

前端验证：

- `npm run build`
- 后台 API 管理页可以新增、编辑、启用、测试配置
- 无任何 API Key 时，行程生成仍可正常返回 mock 外部信息

## 实施顺序

1. 新增数据模型、Repository、Service、后台 API。
2. 新增后台 API 管理页签。
3. 实现 endpoint 模板渲染和响应字段路径读取工具。
4. 地图 client 接入配置中心。
5. 天气、搜索、大模型 client 接入配置中心。
6. 更新文档和验证完整本地运行。
