# API Management Preset Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redesign the admin API management page from low-level endpoint editing into capability cards, provider presets, and an advanced endpoint editor while reusing the existing backend API.

**Architecture:** Keep `backend/` unchanged for this phase. Add provider preset definitions and payload builders in `admin-frontend/src/services/adminApi.js`, cover them with Vitest, then refactor only the `activeMenu === 'api'` area in `admin-frontend/src/AdminApp.vue`. Preserve existing endpoint edit/test/delete behavior inside an advanced section.

**Tech Stack:** Vue 3, Vite, Vitest, existing Spring Boot admin external API endpoints.

---

### Task 1: Add API Preset Helpers

**Files:**
- Modify: `admin-frontend/src/services/adminApi.js`
- Test: `admin-frontend/src/services/adminApi.test.js`

- [ ] **Step 1: Write failing tests for provider presets**

Append these tests inside the existing `describe('admin API helpers', () => { ... })` block in `admin-frontend/src/services/adminApi.test.js`, and add the imported helper names at the top:

```javascript
import {
  apiCapabilityCards,
  apiProviderPresets,
  buildApiConfigDraft,
  buildApiEndpointDrafts,
  summarizeApiConfig
} from './adminApi'

it('defines capability cards for API management presets', () => {
  expect(apiCapabilityCards.map((item) => item.key)).toEqual(['map', 'weather', 'search', 'llm'])
  expect(apiCapabilityCards.find((item) => item.key === 'map')).toMatchObject({
    title: '地图服务',
    endpointTypes: ['geocode', 'route', 'poi-search']
  })
})

it('builds amap map config and endpoint drafts from simple fields', () => {
  const preset = apiProviderPresets.map.find((item) => item.value === 'amap')
  const form = {
    displayName: '高德地图',
    apiKey: 'amap-key',
    enabled: true,
    defaultCity: '成都',
    enabledFeatures: ['geocode', 'route'],
    testAddress: '宽窄巷子',
    testOrigin: '104.060000,30.670000',
    testDestination: '104.050000,30.650000'
  }

  expect(buildApiConfigDraft('map', preset, form)).toEqual({
    abilityType: 'map',
    provider: 'amap',
    displayName: '高德地图',
    enabled: true,
    priority: 10,
    remark: '默认城市: 成都；启用能力: geocode, route'
  })

  expect(buildApiEndpointDrafts('map', preset, form)).toEqual([
    {
      endpointType: 'geocode',
      url: 'https://restapi.amap.com/v3/geocode/geo',
      method: 'GET',
      authType: 'query-key',
      apiKey: 'amap-key',
      keyParamName: 'key',
      requestTemplate: '{"query":{"address":"{{spotAddress}}","city":"{{city}}"}}',
      responseMapping: '{"locationPath":"geocodes[0].location"}',
      enabled: true
    },
    {
      endpointType: 'route',
      url: 'https://restapi.amap.com/v3/direction/walking',
      method: 'GET',
      authType: 'query-key',
      apiKey: 'amap-key',
      keyParamName: 'key',
      requestTemplate: '{"query":{"origin":"{{origin}}","destination":"{{destination}}"}}',
      responseMapping: '{"distancePath":"route.paths[0].distance","durationPath":"route.paths[0].duration"}',
      enabled: true
    }
  ])
})

it('builds llm chat completion endpoint drafts for deepseek', () => {
  const preset = apiProviderPresets.llm.find((item) => item.value === 'deepseek')
  const form = {
    displayName: 'DeepSeek',
    apiKey: 'deepseek-key',
    enabled: true,
    baseUrl: '',
    model: '',
    temperature: '0.4',
    maxTokens: '900',
    testPrompt: '生成一个成都两日游建议'
  }

  expect(buildApiConfigDraft('llm', preset, form)).toEqual({
    abilityType: 'llm',
    provider: 'deepseek',
    displayName: 'DeepSeek',
    enabled: true,
    priority: 10,
    remark: '模型: deepseek-chat；Base URL: https://api.deepseek.com'
  })

  expect(buildApiEndpointDrafts('llm', preset, form)).toEqual([
    {
      endpointType: 'chat-completions',
      url: 'https://api.deepseek.com/chat/completions',
      method: 'POST',
      authType: 'bearer',
      apiKey: 'deepseek-key',
      keyParamName: 'Authorization',
      requestTemplate: '{"model":"deepseek-chat","temperature":0.4,"maxTokens":900}',
      responseMapping: '{"contentPath":"choices[0].message.content"}',
      enabled: true
    }
  ])
})

it('summarizes API configs for capability cards', () => {
  expect(
    summarizeApiConfig({
      abilityType: 'map',
      provider: 'amap',
      displayName: '高德地图',
      enabled: true,
      endpoints: [
        { endpointType: 'geocode', enabled: true, maskedApiKey: 'ama***key' },
        { endpointType: 'route', enabled: false, maskedApiKey: '' }
      ]
    })
  ).toEqual({
    abilityType: 'map',
    provider: 'amap',
    displayName: '高德地图',
    enabled: true,
    endpointCount: 2,
    enabledEndpointCount: 1,
    hasKey: true,
    endpointTypes: ['geocode', 'route']
  })
})
```

- [ ] **Step 2: Run tests and verify they fail**

Run:

```powershell
cd admin-frontend
npm test
```

Expected: Vitest fails because `apiCapabilityCards`, `apiProviderPresets`, `buildApiConfigDraft`, `buildApiEndpointDrafts`, and `summarizeApiConfig` are not exported.

- [ ] **Step 3: Implement preset helpers**

Add the following exports to `admin-frontend/src/services/adminApi.js` after `apiAbilityOptions`:

```javascript
export const apiCapabilityCards = [
  {
    key: 'map',
    title: '地图服务',
    description: '地理编码、路线规划、POI 搜索',
    endpointTypes: ['geocode', 'route', 'poi-search']
  },
  {
    key: 'weather',
    title: '天气服务',
    description: '实时天气、城市编码、出行提醒',
    endpointTypes: ['weather-live']
  },
  {
    key: 'search',
    title: '搜索服务',
    description: 'POI 搜索、地点详情、网页检索',
    endpointTypes: ['poi-search']
  },
  {
    key: 'llm',
    title: '大模型服务',
    description: 'OpenAI-compatible 文案增强',
    endpointTypes: ['chat-completions']
  }
]

export const apiProviderPresets = {
  map: [
    {
      value: 'amap',
      label: '高德地图',
      defaultDisplayName: '高德地图',
      defaultBaseUrl: '',
      endpoints: [
        {
          endpointType: 'geocode',
          featureKey: 'geocode',
          url: 'https://restapi.amap.com/v3/geocode/geo',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"address":"{{spotAddress}}","city":"{{city}}"}}',
          responseMapping: '{"locationPath":"geocodes[0].location"}'
        },
        {
          endpointType: 'route',
          featureKey: 'route',
          url: 'https://restapi.amap.com/v3/direction/walking',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"origin":"{{origin}}","destination":"{{destination}}"}}',
          responseMapping: '{"distancePath":"route.paths[0].distance","durationPath":"route.paths[0].duration"}'
        },
        {
          endpointType: 'poi-search',
          featureKey: 'poi-search',
          url: 'https://restapi.amap.com/v3/place/text',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"keywords":"{{spotName}}","city":"{{city}}"}}',
          responseMapping: '{"itemsPath":"pois","namePath":"name","addressPath":"address","businessAreaPath":"business_area"}'
        }
      ]
    },
    {
      value: 'custom',
      label: '自定义地图',
      defaultDisplayName: '自定义地图',
      endpoints: []
    }
  ],
  weather: [
    {
      value: 'amap',
      label: '高德天气',
      defaultDisplayName: '高德天气',
      endpoints: [
        {
          endpointType: 'weather-live',
          featureKey: 'weather-live',
          url: 'https://restapi.amap.com/v3/weather/weatherInfo',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"city":"{{cityCode}}","extensions":"base"}}',
          responseMapping: '{"weatherPath":"lives[0].weather","temperaturePath":"lives[0].temperature","windDirectionPath":"lives[0].winddirection","windPowerPath":"lives[0].windpower","reportTimePath":"lives[0].reporttime"}'
        }
      ]
    },
    {
      value: 'custom',
      label: '自定义天气',
      defaultDisplayName: '自定义天气',
      endpoints: []
    }
  ],
  search: [
    {
      value: 'amap',
      label: '高德 POI',
      defaultDisplayName: '高德 POI',
      endpoints: [
        {
          endpointType: 'poi-search',
          featureKey: 'poi-search',
          url: 'https://restapi.amap.com/v3/place/text',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"keywords":"{{spotName}}","city":"{{city}}"}}',
          responseMapping: '{"itemsPath":"pois","namePath":"name","addressPath":"address","businessAreaPath":"business_area"}'
        }
      ]
    },
    {
      value: 'custom',
      label: '自定义搜索',
      defaultDisplayName: '自定义搜索',
      endpoints: []
    }
  ],
  llm: [
    {
      value: 'openai-compatible',
      label: 'OpenAI-compatible',
      defaultDisplayName: 'OpenAI-compatible',
      defaultBaseUrl: 'https://api.openai.com/v1',
      defaultModel: 'gpt-4o-mini',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          path: '/chat/completions',
          method: 'POST',
          authType: 'bearer',
          keyParamName: 'Authorization',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
    {
      value: 'deepseek',
      label: 'DeepSeek',
      defaultDisplayName: 'DeepSeek',
      defaultBaseUrl: 'https://api.deepseek.com',
      defaultModel: 'deepseek-chat',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          path: '/chat/completions',
          method: 'POST',
          authType: 'bearer',
          keyParamName: 'Authorization',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
    {
      value: 'ollama',
      label: 'Ollama 本地模型',
      defaultDisplayName: 'Ollama 本地模型',
      defaultBaseUrl: 'http://localhost:11434/v1',
      defaultModel: 'llama3.1',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          path: '/chat/completions',
          method: 'POST',
          authType: 'bearer',
          keyParamName: 'Authorization',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
    {
      value: 'custom',
      label: '自定义大模型',
      defaultDisplayName: '自定义大模型',
      endpoints: []
    }
  ]
}

export function buildApiConfigDraft(capability, preset, form) {
  const displayName = form.displayName || preset.defaultDisplayName || preset.label
  return {
    abilityType: capability,
    provider: preset.value,
    displayName,
    enabled: Boolean(form.enabled),
    priority: Number(form.priority || 10),
    remark: buildApiRemark(capability, preset, form)
  }
}

export function buildApiEndpointDrafts(capability, preset, form) {
  const enabledFeatures = Array.isArray(form.enabledFeatures) ? form.enabledFeatures : []
  const apiKey = form.apiKey || ''
  return (preset.endpoints || [])
    .filter((endpoint) => !enabledFeatures.length || enabledFeatures.includes(endpoint.featureKey))
    .map((endpoint) => ({
      endpointType: endpoint.endpointType,
      url: endpoint.url || joinUrl(form.baseUrl || preset.defaultBaseUrl || '', endpoint.path || ''),
      method: endpoint.method || 'GET',
      authType: endpoint.authType || 'none',
      apiKey,
      keyParamName: endpoint.keyParamName || 'key',
      requestTemplate: endpoint.requestTemplate || buildLlmRequestTemplate(preset, form),
      responseMapping: endpoint.responseMapping || '{}',
      enabled: Boolean(form.enabled)
    }))
}

export function summarizeApiConfig(config) {
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  return {
    abilityType: config?.abilityType || '',
    provider: config?.provider || '',
    displayName: config?.displayName || config?.provider || '',
    enabled: Boolean(config?.enabled),
    endpointCount: endpoints.length,
    enabledEndpointCount: endpoints.filter((endpoint) => endpoint.enabled).length,
    hasKey: endpoints.some((endpoint) => Boolean(endpoint.maskedApiKey)),
    endpointTypes: endpoints.map((endpoint) => endpoint.endpointType).filter(Boolean)
  }
}

function buildApiRemark(capability, preset, form) {
  if (capability === 'llm') {
    const baseUrl = form.baseUrl || preset.defaultBaseUrl || ''
    const model = form.model || preset.defaultModel || ''
    return [`模型: ${model}`, `Base URL: ${baseUrl}`].filter(Boolean).join('；')
  }
  const parts = []
  if (form.defaultCity) parts.push(`默认城市: ${form.defaultCity}`)
  if (Array.isArray(form.enabledFeatures) && form.enabledFeatures.length) {
    parts.push(`启用能力: ${form.enabledFeatures.join(', ')}`)
  }
  return parts.join('；')
}

function buildLlmRequestTemplate(preset, form) {
  return JSON.stringify({
    model: form.model || preset.defaultModel || '',
    temperature: Number(form.temperature || 0.7),
    maxTokens: Number(form.maxTokens || 700)
  })
}

function joinUrl(baseUrl, path) {
  if (!baseUrl) return path
  return `${baseUrl.replace(/\/$/, '')}/${path.replace(/^\//, '')}`
}
```

- [ ] **Step 4: Run tests and verify they pass**

Run:

```powershell
cd admin-frontend
npm test
```

Expected: all Vitest tests pass.

### Task 2: Refactor API Management State

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`

- [ ] **Step 1: Add imports for preset helpers**

Extend the existing import from `./services/adminApi` with:

```javascript
  apiCapabilityCards,
  apiProviderPresets,
  buildApiConfigDraft,
  buildApiEndpointDrafts,
  summarizeApiConfig,
```

- [ ] **Step 2: Replace low-level API form state with preset state**

Keep the existing `endpointForm` for advanced editing. Add these state values near the existing API state:

```javascript
const selectedApiCapability = ref('map')
const selectedApiProvider = ref('amap')
const apiPresetForm = reactive({
  displayName: '',
  apiKey: '',
  enabled: true,
  priority: 10,
  defaultCity: '成都',
  cityCodeStrategy: 'city',
  baseUrl: '',
  model: '',
  temperature: 0.7,
  maxTokens: 700,
  testAddress: '宽窄巷子',
  testOrigin: '104.060000,30.670000',
  testDestination: '104.050000,30.650000',
  testCity: '成都',
  testKeyword: '宽窄巷子',
  testPrompt: '请生成一个成都两日游建议。',
  enabledFeatures: ['geocode', 'route']
})
```

- [ ] **Step 3: Add computed helpers**

Add these computed values after the existing computed declarations:

```javascript
const selectedCapabilityCard = computed(
  () => apiCapabilityCards.find((item) => item.key === selectedApiCapability.value) || apiCapabilityCards[0]
)
const selectedProviderOptions = computed(() => apiProviderPresets[selectedApiCapability.value] || [])
const selectedProviderPreset = computed(
  () => selectedProviderOptions.value.find((item) => item.value === selectedApiProvider.value) || selectedProviderOptions.value[0]
)
const selectedCapabilityConfigs = computed(() =>
  apiConfigs.value.filter((config) => config.abilityType === selectedApiCapability.value)
)
const capabilitySummaries = computed(() =>
  apiCapabilityCards.map((card) => {
    const enabledConfig = apiConfigs.value.find((config) => config.abilityType === card.key && config.enabled)
    const configs = apiConfigs.value.filter((config) => config.abilityType === card.key)
    return {
      ...card,
      configCount: configs.length,
      summary: enabledConfig ? summarizeApiConfig(enabledConfig) : null
    }
  })
)
```

- [ ] **Step 4: Add functions for selecting capability and provider**

Add these functions near the API management functions:

```javascript
function selectApiCapability(key) {
  selectedApiCapability.value = key
  const presets = apiProviderPresets[key] || []
  selectedApiProvider.value = presets[0]?.value || 'custom'
  resetApiPresetForm()
  const enabledConfig = apiConfigs.value.find((config) => config.abilityType === key && config.enabled)
  if (enabledConfig) {
    selectedApiConfigId.value = enabledConfig.id
  }
}

function selectApiProvider(value) {
  selectedApiProvider.value = value
  resetApiPresetForm()
}

function resetApiPresetForm() {
  const preset = selectedProviderPreset.value || {}
  apiPresetForm.displayName = preset.defaultDisplayName || preset.label || ''
  apiPresetForm.apiKey = ''
  apiPresetForm.enabled = true
  apiPresetForm.priority = 10
  apiPresetForm.defaultCity = '成都'
  apiPresetForm.cityCodeStrategy = 'city'
  apiPresetForm.baseUrl = preset.defaultBaseUrl || ''
  apiPresetForm.model = preset.defaultModel || ''
  apiPresetForm.temperature = 0.7
  apiPresetForm.maxTokens = 700
  apiPresetForm.testAddress = '宽窄巷子'
  apiPresetForm.testOrigin = '104.060000,30.670000'
  apiPresetForm.testDestination = '104.050000,30.650000'
  apiPresetForm.testCity = '成都'
  apiPresetForm.testKeyword = '宽窄巷子'
  apiPresetForm.testPrompt = '请生成一个成都两日游建议。'
  apiPresetForm.enabledFeatures = (preset.endpoints || []).map((endpoint) => endpoint.featureKey)
}
```

- [ ] **Step 5: Add save function for presets**

Add this function near `saveApiConfig`:

```javascript
async function saveApiPresetConfig() {
  const preset = selectedProviderPreset.value
  if (!preset) {
    pageMessage.value = '请先选择一个 API 厂商。'
    return
  }
  await runWithLoading(async () => {
    const configPayload = buildApiConfigDraft(selectedApiCapability.value, preset, apiPresetForm)
    const saved = await adminClient.saveApiConfig(null, configPayload)
    selectedApiConfigId.value = saved.id
    const endpoints = buildApiEndpointDrafts(selectedApiCapability.value, preset, apiPresetForm)
    for (const endpoint of endpoints) {
      await adminClient.saveApiEndpoint(saved.id, null, endpoint)
    }
    apiConfigs.value = await adminClient.listApiConfigs()
    pageMessage.value = `${configPayload.displayName} 配置已保存。`
  }, 'API 预设保存失败，请检查 Key、Base URL 和启用能力。')
}
```

- [ ] **Step 6: Initialize preset defaults**

Call `resetApiPresetForm()` inside `onMounted` before `refreshCurrentPage()`:

```javascript
onMounted(async () => {
  resetResourceForm()
  resetApiPresetForm()
  if (isLoggedIn.value) {
    await refreshCurrentPage()
  }
})
```

- [ ] **Step 7: Run frontend tests**

Run:

```powershell
cd admin-frontend
npm test
```

Expected: tests still pass.

### Task 3: Refactor API Management Template

**Files:**
- Modify: `admin-frontend/src/AdminApp.vue`

- [ ] **Step 1: Replace API page template with capability/preset layout**

Replace only the `<section v-else-if="activeMenu === 'api'" class="page-content"> ... </section>` block with this structure:

```vue
<section v-else-if="activeMenu === 'api'" class="page-content">
  <div class="api-capability-grid">
    <button
      v-for="card in capabilitySummaries"
      :key="card.key"
      class="api-capability-card"
      :class="{ active: selectedApiCapability === card.key }"
      type="button"
      @click="selectApiCapability(card.key)"
    >
      <span>{{ card.title }}</span>
      <strong>{{ card.summary?.displayName || '未启用' }}</strong>
      <small>
        {{ card.summary ? `${card.summary.enabledEndpointCount}/${card.summary.endpointCount} endpoint` : card.description }}
      </small>
      <em :class="card.summary?.enabled ? 'enabled' : 'disabled'">
        {{ card.summary?.enabled ? '启用中' : '未启用' }}
      </em>
    </button>
  </div>

  <div class="content-grid api-layout">
    <form class="panel form-panel" @submit.prevent="saveApiPresetConfig">
      <div class="panel-heading compact">
        <div>
          <h2>{{ selectedCapabilityCard.title }}</h2>
          <p>{{ selectedCapabilityCard.description }}</p>
        </div>
        <button class="ghost-button" type="button" @click="resetApiPresetForm">重置</button>
      </div>

      <div class="provider-selector">
        <button
          v-for="preset in selectedProviderOptions"
          :key="preset.value"
          :class="{ active: selectedApiProvider === preset.value }"
          type="button"
          @click="selectApiProvider(preset.value)"
        >
          {{ preset.label }}
        </button>
      </div>

      <div class="form-grid">
        <label>
          显示名称
          <input v-model.trim="apiPresetForm.displayName" required type="text" />
        </label>
        <label>
          API Key
          <input v-model="apiPresetForm.apiKey" autocomplete="off" placeholder="编辑已有 Key 时可留空" type="password" />
        </label>
        <label v-if="selectedApiCapability !== 'llm'">
          默认城市
          <input v-model.trim="apiPresetForm.defaultCity" type="text" />
        </label>
        <label v-if="selectedApiCapability === 'weather'">
          城市编码策略
          <select v-model="apiPresetForm.cityCodeStrategy">
            <option value="city">城市名</option>
            <option value="adcode">adcode</option>
            <option value="location">经纬度</option>
          </select>
        </label>
        <label v-if="selectedApiCapability === 'llm'">
          Base URL
          <input v-model.trim="apiPresetForm.baseUrl" required type="url" />
        </label>
        <label v-if="selectedApiCapability === 'llm'">
          模型名
          <input v-model.trim="apiPresetForm.model" required type="text" />
        </label>
        <label v-if="selectedApiCapability === 'llm'">
          Temperature
          <input v-model="apiPresetForm.temperature" max="2" min="0" step="0.1" type="number" />
        </label>
        <label v-if="selectedApiCapability === 'llm'">
          Max Tokens
          <input v-model="apiPresetForm.maxTokens" min="1" type="number" />
        </label>
        <label class="wide feature-checks">
          启用能力
          <span v-for="endpoint in selectedProviderPreset?.endpoints || []" :key="endpoint.featureKey">
            <input v-model="apiPresetForm.enabledFeatures" :value="endpoint.featureKey" type="checkbox" />
            {{ endpoint.endpointType }}
          </span>
          <span v-if="!(selectedProviderPreset?.endpoints || []).length">自定义 provider 请在高级配置中维护 endpoint。</span>
        </label>
        <label class="wide inline-check">
          <input v-model="apiPresetForm.enabled" type="checkbox" />
          保存后启用此方案
        </label>
      </div>

      <div class="form-actions">
        <button class="primary-button" :disabled="loading" type="submit">保存预设配置</button>
      </div>
    </form>

    <article class="panel">
      <div class="panel-heading compact">
        <div>
          <h2>{{ selectedCapabilityCard.title }}方案</h2>
          <p>共 {{ selectedCapabilityConfigs.length }} 个 provider</p>
        </div>
        <button class="ghost-button" :disabled="loading" type="button" @click="loadApiConfigs">刷新</button>
      </div>
      <AdminMessage :message="pageMessage" />
      <div class="api-provider-list">
        <article
          v-for="config in selectedCapabilityConfigs"
          :key="config.id"
          class="api-provider-row"
          :class="{ selected: selectedApiConfigId === config.id }"
        >
          <div>
            <strong>{{ config.displayName || config.provider }}</strong>
            <span>{{ config.provider }} · {{ (config.endpoints || []).length }} endpoint</span>
          </div>
          <span class="status-pill" :class="config.enabled ? 'enabled' : 'disabled'">
            {{ config.enabled ? '已启用' : '未启用' }}
          </span>
          <div class="row-actions">
            <button class="table-button" type="button" @click="selectApiConfig(config)">选择</button>
            <button class="table-button" type="button" @click="enableApiConfig(config)">启用</button>
            <button class="table-button danger" type="button" @click="deleteApiConfig(config)">删除</button>
          </div>
        </article>
        <div v-if="!loading && selectedCapabilityConfigs.length === 0" class="empty-state">暂无配置</div>
      </div>
    </article>
  </div>

  <details class="panel advanced-panel">
    <summary>高级配置</summary>
    <div class="content-grid api-layout">
      <form class="form-panel" @submit.prevent="saveEndpoint">
        <div class="panel-heading compact">
          <div>
            <h2>{{ editingEndpointId ? '编辑 Endpoint' : '新增 Endpoint' }}</h2>
            <p>选择方案后维护具体调用端点。</p>
          </div>
          <button class="ghost-button" type="button" @click="resetEndpointForm">清空</button>
        </div>
        <div class="form-grid">
          <label>
            所属方案
            <select v-model="selectedApiConfigId" required>
              <option disabled value="">请选择 API 方案</option>
              <option v-for="config in selectedCapabilityConfigs" :key="config.id" :value="config.id">
                {{ config.displayName || config.provider }}
              </option>
            </select>
          </label>
          <label>
            Endpoint 类型
            <input v-model.trim="endpointForm.endpointType" required type="text" />
          </label>
          <label class="wide">
            URL
            <input v-model.trim="endpointForm.url" required type="url" />
          </label>
          <label>
            Method
            <select v-model="endpointForm.method">
              <option>GET</option>
              <option>POST</option>
              <option>PUT</option>
              <option>DELETE</option>
            </select>
          </label>
          <label>
            Auth Type
            <select v-model="endpointForm.authType">
              <option value="none">none</option>
              <option value="query-key">query-key</option>
              <option value="header-key">header-key</option>
              <option value="bearer">bearer</option>
            </select>
          </label>
          <label>
            API Key
            <input v-model="endpointForm.apiKey" autocomplete="off" placeholder="编辑时留空表示不覆盖" type="password" />
          </label>
          <label>
            Key 参数名
            <input v-model.trim="endpointForm.keyParamName" type="text" />
          </label>
          <label class="wide">
            Request Template
            <textarea v-model="endpointForm.requestTemplate" rows="4"></textarea>
          </label>
          <label class="wide">
            Response Mapping
            <textarea v-model="endpointForm.responseMapping" rows="4"></textarea>
          </label>
          <label class="wide inline-check">
            <input v-model="endpointForm.enabled" type="checkbox" />
            启用此 endpoint
          </label>
          <label class="wide">
            测试变量 JSON
            <textarea v-model="endpointTestVariables" rows="6"></textarea>
          </label>
        </div>
        <div class="form-actions">
          <button class="primary-button" :disabled="loading || !selectedApiConfigId" type="submit">
            {{ editingEndpointId ? '保存 Endpoint' : '新增 Endpoint' }}
          </button>
        </div>
      </form>
      <div class="advanced-endpoints">
        Endpoint 表格按 `selectedCapabilityConfigs` 分组展示，保留 `editEndpoint`、`testEndpoint` 和 `deleteEndpoint` 操作。
      </div>
    </div>
  </details>
</section>
```

Do not keep the old `saveApiConfig` low-level provider form in the normal path.

- [ ] **Step 2: Ensure existing endpoint functions still have template callers**

Check that the resulting template still calls these functions:

```text
selectApiConfig
editEndpoint
testEndpoint
deleteEndpoint
saveEndpoint
resetEndpointForm
```

- [ ] **Step 3: Run frontend build**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: Vite build succeeds. If Vue compilation fails, fix the template syntax before continuing.

### Task 4: Update Styles

**Files:**
- Modify: `admin-frontend/src/styles.css`

- [ ] **Step 1: Add API preset layout styles**

Append these styles:

```css
.api-capability-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.api-capability-card {
  min-height: 118px;
  border: 1px solid #d7dde8;
  border-radius: 8px;
  background: #fff;
  color: #1f2937;
  display: grid;
  gap: 8px;
  padding: 16px;
  text-align: left;
  cursor: pointer;
}

.api-capability-card.active {
  border-color: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.12);
}

.api-capability-card span {
  font-size: 14px;
  color: #64748b;
}

.api-capability-card strong {
  font-size: 18px;
  color: #0f172a;
}

.api-capability-card small {
  min-height: 18px;
  color: #475569;
}

.api-capability-card em {
  font-style: normal;
  font-size: 12px;
}

.provider-selector {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.provider-selector button {
  border: 1px solid #d7dde8;
  border-radius: 6px;
  background: #fff;
  color: #334155;
  cursor: pointer;
  padding: 8px 12px;
}

.provider-selector button.active {
  border-color: #2563eb;
  background: #eff6ff;
  color: #1d4ed8;
}

.feature-checks {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.feature-checks > span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 28px;
}

.api-provider-list {
  display: grid;
  gap: 10px;
}

.api-provider-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  align-items: center;
  gap: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px;
}

.api-provider-row.selected {
  border-color: #2563eb;
  background: #f8fbff;
}

.api-provider-row strong,
.api-provider-row span {
  display: block;
}

.advanced-panel summary {
  cursor: pointer;
  font-weight: 700;
}

@media (max-width: 980px) {
  .api-capability-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .api-provider-row {
    grid-template-columns: 1fr;
  }
}
```

- [ ] **Step 2: Run build again**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: build succeeds.

### Task 5: Full Verification

**Files:**
- Read: `docs/superpowers/specs/2026-06-06-api-management-preset-redesign.md`
- Verify commands only.

- [ ] **Step 1: Run admin frontend tests**

Run:

```powershell
cd admin-frontend
npm test
```

Expected: all tests pass.

- [ ] **Step 2: Run admin frontend build**

Run:

```powershell
cd admin-frontend
npm run build
```

Expected: Vite build succeeds.

- [ ] **Step 3: Run backend regression tests**

Run:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" test
```

Expected: Maven test summary reports 0 failures and 0 errors.

- [ ] **Step 4: Start or reuse local services**

Check ports:

```powershell
Get-NetTCPConnection -State Listen -LocalPort 8080,5174 -ErrorAction SilentlyContinue
```

If services are not running, start them in separate terminals:

```powershell
cd backend
mvn "-Dmaven.repo.local=.m2" spring-boot:run
```

```powershell
cd admin-frontend
npm run dev -- --host 127.0.0.1 --port 5174
```

Expected: backend listens on 8080 and admin frontend listens on 5174.

- [ ] **Step 5: Browser smoke test**

Use the in-app browser to open:

```text
http://127.0.0.1:5174
```

Expected:

- Admin login page renders.
- After login, `API 管理` displays capability cards.
- Selecting `地图服务` shows provider presets and simple fields.
- `高级配置` can expand and still shows endpoint edit/test/delete controls.
- Browser console has no new runtime errors.

- [ ] **Step 6: Re-read spec coverage**

Open `docs/superpowers/specs/2026-06-06-api-management-preset-redesign.md` and verify every listed goal is covered:

- Ability cards exist.
- Provider presets exist.
- Advanced config is still available.
- Backend APIs are unchanged.
- Existing no-key fallback remains untouched.

Expected: no uncovered required item.
