# 历史文档提示

本文档已被 `docs/superpowers/plans/2026-06-08-light-admin-poi-planning.md` 和核心文档覆盖。当前项目已取消“AI 知识增强”模块，后续开发不得按本文档继续实现该模块。

# AI 知识增强简化设计

## 背景

当前后台有一个一级菜单 `AI 外部检索配置`，页面要求管理员填写 `provider`、`endpointUrl`、`authType`、`requestTemplate`、`responseMapping` 等字段。这个入口过于开发者化，普通管理员很难判断应该怎么配置。

参考 OpenAI Web Search、Dify Knowledge、Dify External Knowledge API、Open WebUI Agentic Search 等产品后，后台体验应调整为：管理员配置“AI 是否使用本地知识库、是否允许联网搜索”，而不是直接维护 HTTP 请求模板。自定义外部检索 API 仍保留，但应放入高级配置。

## 目标

- 取消左侧一级菜单 `AI 外部检索配置`。
- 新增左侧一级菜单 `AI 知识增强`。
- 普通区只展示管理员能理解的配置：
  - 本地知识库增强：开/关
  - AI 联网搜索：开/关
  - 搜索方式：模型内置搜索、第三方搜索 API、不启用
  - 引用来源显示：开/关
  - 测试问题
- 高级配置折叠区保留现有外部检索源 CRUD、测试、Key 脱敏和模板字段。
- 不改后端表结构，继续复用 `/api/admin/ai-retrieval-configs`。
- 默认本地运行不依赖真实搜索 API 或真实大模型联网能力。

## 非目标

- 本阶段不实现真实联网搜索。
- 本阶段不把检索结果接入行程生成。
- 本阶段不新增向量数据库。
- 本阶段不新增后端配置表。

## 页面设计

### 普通配置区

页面标题为 `AI 知识增强`。

顶部展示三个状态卡：

- 本地知识库：显示启用/未启用、已上传文档数量。
- 联网搜索：显示启用/未启用、当前模式。
- 高级检索源：显示已配置数量。

主表单字段：

- 本地知识库增强：checkbox
- AI 联网搜索：checkbox
- 搜索方式：select
  - `model-web-search`：模型内置搜索
  - `external-search-api`：第三方搜索 API
  - `disabled`：不启用
- 引用来源显示：checkbox
- 测试问题：文本输入

保存普通配置时，前端将普通配置转换为现有 `ai_retrieval_config` 记录：

- 本地知识库增强 -> `retrievalType=knowledge-search`
- 联网搜索 + 模型内置搜索 -> `retrievalType=web-search`、`provider=model-web-search`
- 联网搜索 + 第三方搜索 API -> 不自动创建 provider，提示进入高级配置维护
- 不启用 -> 不创建新配置，只可停用已有配置

第一阶段可以将普通配置保存在浏览器本地状态并通过现有配置列表推导显示；不新增后端全局开关表。

### 高级配置区

使用 `<details>` 默认折叠。

折叠标题：`高级检索源配置`。

展开后保留现有功能：

- 检索类型
- provider
- 显示名称
- endpoint URL
- auth type
- API Key
- key 参数名
- request template
- response mapping
- remark
- 测试查询
- 测试变量 JSON
- 检索源列表
- 编辑、启停、测试、删除

## 数据映射

现有后端请求结构不变。

普通配置 helper：

`buildKnowledgeEnhancementPayload(form)`：

- 当 `localKnowledgeEnabled=true`，生成：
  - `retrievalType: "knowledge-search"`
  - `provider: "local-knowledge"`
  - `displayName: "本地知识库"`
  - `endpointUrl: "local://knowledge"`
  - `authType: "none"`
  - `enabled: true`
  - `requestTemplate: "{\"query\":\"{{query}}\",\"city\":\"{{city}}\"}"`
  - `responseMapping: "{\"itemsPath\":\"chunks\",\"titlePath\":\"title\",\"contentPath\":\"content\"}"`

- 当 `webSearchEnabled=true` 且 `searchMode="model-web-search"`，生成：
  - `retrievalType: "web-search"`
  - `provider: "model-web-search"`
  - `displayName: "模型内置联网搜索"`
  - `endpointUrl: "model://web-search"`
  - `authType: "none"`
  - `enabled: true`
  - `requestTemplate: "{\"query\":\"{{query}}\"}"`
  - `responseMapping: "{\"itemsPath\":\"results\",\"titlePath\":\"title\",\"contentPath\":\"content\"}"`

`summarizeKnowledgeEnhancement(configs, documents)`：

- 统计本地知识库是否启用。
- 统计联网搜索是否启用。
- 统计高级检索源数量。
- 统计知识库文档数量。

## 测试策略

前端单元测试：

- 本地知识库开关能生成 `knowledge-search/local-knowledge` payload。
- 模型内置联网搜索能生成 `web-search/model-web-search` payload。
- 摘要函数能从配置列表和知识库文档列表推导状态。

前端验证：

```powershell
cd admin-frontend
npm test
npm run build
```

后端回归：

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test
```

浏览器验证：

- 左侧菜单显示 `AI 知识增强`。
- 左侧菜单不再显示 `AI 外部检索配置`。
- 普通区只显示简单开关、搜索方式和测试问题。
- 高级配置展开后仍可看到外部检索源表单和列表。
