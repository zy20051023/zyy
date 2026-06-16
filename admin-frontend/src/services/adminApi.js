export const API_BASE = 'http://localhost:8080/api'

export const ADMIN_TOKEN_KEY = 'travel-assistant-admin-token'
export const ADMIN_USER_KEY = 'travel-assistant-admin-user'

export const apiAbilityOptions = [
  { value: 'amap-web-service', label: '高德 Web 服务' },
  { value: 'llm', label: '大模型 API' }
]

export const apiCapabilityCards = [
  {
    key: 'amap-web-service',
    title: '高德 Web 服务',
    description: '地理编码、路线规划、POI 搜索、实时天气共用一个后端 Web 服务 Key',
    endpointTypes: ['geocode', 'walking-route', 'poi-search', 'weather-live']
  },
  {
    key: 'llm',
    title: '大模型服务',
    description: 'OpenAI-compatible 文案增强',
    endpointTypes: ['chat-completions']
  }
]

export const apiProviderPresets = {
  'amap-web-service': [
    {
      value: 'amap',
      label: '高德 Web 服务',
      defaultDisplayName: '高德 Web 服务',
      endpoints: [
        {
          endpointType: 'geocode',
          featureKey: 'geocode',
          label: '地理编码',
          url: 'https://restapi.amap.com/v3/geocode/geo',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"address":"{{spotAddress}}","city":"{{city}}"}}',
          responseMapping: '{"locationPath":"geocodes[0].location"}'
        },
        {
          endpointType: 'walking-route',
          featureKey: 'route',
          label: '路线规划',
          url: 'https://restapi.amap.com/v3/direction/walking',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"origin":"{{origin}}","destination":"{{destination}}"}}',
          responseMapping: '{"distancePath":"route.paths[0].distance","durationPath":"route.paths[0].duration"}'
        },
        {
          endpointType: 'weather-live',
          featureKey: 'weather-live',
          label: '实时天气',
          url: 'https://restapi.amap.com/v3/weather/weatherInfo',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"city":"{{cityCode}}","extensions":"base"}}',
          responseMapping:
            '{"weatherPath":"lives[0].weather","temperaturePath":"lives[0].temperature","windDirectionPath":"lives[0].winddirection","windPowerPath":"lives[0].windpower","reportTimePath":"lives[0].reporttime"}'
        },
        {
          endpointType: 'poi-search',
          featureKey: 'poi-search',
          label: 'POI 搜索',
          url: 'https://restapi.amap.com/v3/place/text',
          method: 'GET',
          authType: 'query-key',
          keyParamName: 'key',
          requestTemplate: '{"query":{"keywords":"{{spotName}}","city":"{{city}}"}}',
          responseMapping:
            '{"itemsPath":"pois","namePath":"name","addressPath":"address","businessAreaPath":"business_area"}'
        }
      ]
    },
    {
      value: 'custom',
      label: '自定义高德兼容服务',
      defaultDisplayName: '自定义高德兼容服务',
      endpoints: []
    }
  ],
  llm: [
    {
      value: 'deepseek',
      label: 'DeepSeek',
      defaultDisplayName: 'DeepSeek',
      defaultBaseUrl: 'https://api.deepseek.com',
      defaultModel: 'deepseek-v4-flash',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          label: '对话补全',
          path: '/chat/completions',
          method: 'POST',
          authType: 'bearer',
          keyParamName: 'Authorization',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
    {
      value: 'qwen',
      label: '通义千问',
      defaultDisplayName: '通义千问',
      defaultBaseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1',
      defaultModel: 'qwen-plus',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          label: '对话补全',
          path: '/chat/completions',
          method: 'POST',
          authType: 'bearer',
          keyParamName: 'Authorization',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
    {
      value: 'zhipu',
      label: '智谱',
      defaultDisplayName: '智谱',
      defaultBaseUrl: 'https://open.bigmodel.cn/api/paas/v4',
      defaultModel: 'glm-4.7-flash',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          label: '对话补全',
          path: '/chat/completions',
          method: 'POST',
          authType: 'bearer',
          keyParamName: 'Authorization',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
    {
      value: 'kimi',
      label: 'Kimi',
      defaultDisplayName: 'Kimi',
      defaultBaseUrl: 'https://api.moonshot.ai/v1',
      defaultModel: 'kimi-k2.6',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          label: '对话补全',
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
          label: '对话补全',
          path: '/chat/completions',
          method: 'POST',
          authType: 'none',
          keyParamName: 'key',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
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
          label: '对话补全',
          path: '/chat/completions',
          method: 'POST',
          authType: 'bearer',
          keyParamName: 'Authorization',
          responseMapping: '{"contentPath":"choices[0].message.content"}'
        }
      ]
    },
    {
      value: 'openai',
      label: 'OpenAI',
      defaultDisplayName: 'OpenAI',
      defaultBaseUrl: 'https://api.openai.com/v1',
      defaultModel: 'gpt-4o-mini',
      endpoints: [
        {
          endpointType: 'chat-completions',
          featureKey: 'chat-completions',
          label: '对话补全',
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

export function createAdminClient(getToken, onUnauthorized = () => {}) {
  async function request(path, options = {}) {
    const isFormData = typeof FormData !== 'undefined' && options.body instanceof FormData
    const headers = {
      ...(options.body && !isFormData ? { 'Content-Type': 'application/json' } : {}),
      ...(getToken() ? { Authorization: `Bearer ${getToken()}` } : {}),
      ...(options.headers || {})
    }
    const response = await fetch(`${API_BASE}${path}`, { ...options, headers })
    if (response.status === 401) {
      onUnauthorized()
    }
    if (!response.ok) {
      const message = await readErrorMessage(response)
      throw new Error(message || '请求失败，请检查后端服务。')
    }
    if (response.status === 204) {
      return null
    }
    return response.json()
  }

  return {
    login(credentials) {
      return request('/auth/login', {
        method: 'POST',
        headers: {},
        body: JSON.stringify(credentials)
      })
    },
    listApiConfigs() {
      return request('/admin/external-api-configs')
    },
    saveApiConfig(id, payload) {
      return request(`/admin/external-api-configs${id ? `/${id}` : ''}`, {
        method: id ? 'PUT' : 'POST',
        body: JSON.stringify(payload)
      })
    },
    deleteApiConfig(id) {
      return request(`/admin/external-api-configs/${id}`, { method: 'DELETE' })
    },
    enableApiConfig(id) {
      return request(`/admin/external-api-configs/${id}/enable`, { method: 'PATCH' })
    },
    saveApiEndpoint(configId, endpointId, payload) {
      return request(`/admin/external-api-configs/${configId}/endpoints${endpointId ? `/${endpointId}` : ''}`, {
        method: endpointId ? 'PUT' : 'POST',
        body: JSON.stringify(payload)
      })
    },
    deleteApiEndpoint(configId, endpointId) {
      return request(`/admin/external-api-configs/${configId}/endpoints/${endpointId}`, { method: 'DELETE' })
    },
    testApiEndpoint(configId, endpointId, variables) {
      return request(`/admin/external-api-configs/${configId}/endpoints/${endpointId}/test`, {
        method: 'POST',
        body: JSON.stringify({ variables })
      })
    },
    testApiConfig(configId, variables) {
      return request(`/admin/external-api-configs/${configId}/test`, {
        method: 'POST',
        body: JSON.stringify({ variables })
      })
    },
    listOptional(path) {
      return request(path)
    },
    listUsers() {
      return request('/admin/users')
    },
    updateUserStatus(id, enabled) {
      return request(`/admin/users/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ enabled })
      })
    },
    listUserTravelPlans(id) {
      return request(`/admin/users/${id}/travel-plans`)
    },
    listAuditLogs(filters = {}) {
      return request(`/admin/audit-logs${buildQueryString(filters)}`)
    },
    listScenicTicketPriceCandidates(filters = {}) {
      return request(`/admin/scenic-ticket-price-candidates${buildQueryString(filters)}`)
    },
    approveScenicTicketPriceCandidate(id, payload) {
      return request(`/admin/scenic-ticket-price-candidates/${id}/approve`, {
        method: 'POST',
        body: JSON.stringify(payload)
      })
    },
    rejectScenicTicketPriceCandidate(id, payload) {
      return request(`/admin/scenic-ticket-price-candidates/${id}/reject`, {
        method: 'POST',
        body: JSON.stringify(payload)
      })
    },
    updateScenicSpotTicketPrice(id, payload) {
      return request(`/admin/scenic-spots/${id}/ticket-price`, {
        method: 'PATCH',
        body: JSON.stringify(payload)
      })
    }
  }
}

async function readErrorMessage(response) {
  try {
    const data = await response.json()
    return data.message || data.error || ''
  } catch {
    return ''
  }
}

export function normalizeApiConfigPayload(form) {
  return {
    abilityType: form.abilityType || 'amap-web-service',
    provider: form.provider || '',
    displayName: form.displayName || '',
    enabled: Boolean(form.enabled),
    priority: Number(form.priority || 0),
    remark: form.remark || ''
  }
}

export function normalizeApiEndpointPayload(form) {
  return {
    endpointType: form.endpointType || '',
    url: form.url || '',
    method: form.method || 'GET',
    authType: form.authType || 'none',
    apiKey: form.apiKey || '',
    keyParamName: form.keyParamName || 'key',
    requestTemplate: form.requestTemplate || '{}',
    responseMapping: form.responseMapping || '{}',
    enabled: Boolean(form.enabled)
  }
}

export function normalizeApiAbilityForUi(abilityType) {
  const normalized = normalizeToken(abilityType)
  if (['map', 'weather', 'search', 'amap-web-service'].includes(normalized)) {
    return 'amap-web-service'
  }
  return normalized
}

export function buildApiConfigDraft(capability, preset, form) {
  const displayName = form.displayName || preset.defaultDisplayName || preset.label || preset.value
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
  const presetEndpoints = preset.endpoints || []
  const enabledFeatures = Array.isArray(form.enabledFeatures)
    ? form.enabledFeatures
    : presetEndpoints.map((endpoint) => endpoint.featureKey || endpoint.endpointType)
  const apiKey = form.apiKey || ''
  return presetEndpoints
    .map((endpoint) => {
      const featureKey = endpoint.featureKey || endpoint.endpointType
      return {
      endpointType: endpoint.endpointType,
      url: endpoint.url || joinUrl(form.baseUrl || preset.defaultBaseUrl || '', endpoint.path || ''),
      method: endpoint.method || 'GET',
      authType: endpoint.authType || 'none',
      apiKey,
      keyParamName: endpoint.keyParamName || 'key',
      requestTemplate: endpoint.requestTemplate || buildLlmRequestTemplate(preset, form),
      responseMapping: endpoint.responseMapping || '{}',
        enabled: Boolean(form.enabled) && enabledFeatures.includes(featureKey)
      }
    })
}

export function findReusableApiConfig(configs = [], capability, provider, preferredId = '') {
  const normalizedCapability = normalizeToken(capability)
  const normalizedProvider = normalizeToken(provider)
  const matches = configs.filter(
    (config) =>
      normalizeToken(config.abilityType) === normalizedCapability &&
      normalizeToken(config.provider) === normalizedProvider
  )
  if (!matches.length) {
    return null
  }
  const preferredIdText = preferredId === null || preferredId === undefined ? '' : String(preferredId)
  if (preferredIdText) {
    const preferred = matches.find((config) => String(config.id) === preferredIdText)
    if (preferred) {
      return preferred
    }
  }
  return matches.find((config) => config.enabled) || matches[0]
}

export function findReusableApiEndpoint(config, endpointType) {
  const normalizedEndpointType = normalizeToken(endpointType)
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  return (
    endpoints.find((endpoint) => normalizeToken(endpoint.endpointType) === normalizedEndpointType) ||
    endpoints.find((endpoint) => endpointTypesEquivalent(endpoint.endpointType, endpointType)) ||
    null
  )
}

export function findStalePresetEndpoints(config, presetEndpoints = [], savedEndpointIds = []) {
  const savedIdSet = new Set(savedEndpointIds.map((id) => String(id)))
  const presetGroups = new Set(
    (presetEndpoints || [])
      .map((endpoint) => canonicalEndpointType(endpoint.endpointType))
      .filter(Boolean)
  )
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  return endpoints.filter(
    (endpoint) =>
      endpoint?.id &&
      endpoint.enabled &&
      !savedIdSet.has(String(endpoint.id)) &&
      presetGroups.has(canonicalEndpointType(endpoint.endpointType))
  )
}

export function getApiPresetSaveIssue(preset, form = {}, existingConfig = null, testAfterSave = false) {
  if (!preset) {
    return '请先选择一个 API 厂商。'
  }
  const endpoints = preset.endpoints || []
  const selectedEndpointTypes = selectedPresetEndpointTypes(endpoints, form.enabledFeatures)
  if (form.enabled && selectedEndpointTypes.length === 0) {
    return '请至少勾选一个要启用的能力。'
  }
  const missingKeyEndpoint = endpoints
    .filter((endpoint) => selectedEndpointTypes.includes(endpoint.endpointType))
    .find((endpoint) => endpointRequiresApiKey(endpoint) && !hasFormOrSavedApiKey(form.apiKey, existingConfig, endpoint.endpointType))
  if (missingKeyEndpoint && (form.enabled || testAfterSave)) {
    return '该厂商需要 API Key。请先填写密钥；如果是编辑已有配置，确认列表里显示已配置 Key 后再检查连接。'
  }
  return ''
}

export function getApiConfigUsageState(config) {
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  const enabledEndpoints = endpoints.filter((endpoint) => endpoint.enabled)
  const candidateEndpoints = enabledEndpoints.length ? enabledEndpoints : endpoints
  const requiredKeyMissing = candidateEndpoints.some(
    (endpoint) => endpointRequiresApiKey(endpoint) && !hasEndpointSavedApiKey(endpoint)
  )
  const noEnabledEndpoint = endpoints.length > 0 && enabledEndpoints.length === 0
  const noEndpoint = endpoints.length === 0
  const endpointNames = formatEndpointNames(candidateEndpoints, config)

  if (noEndpoint || noEnabledEndpoint || requiredKeyMissing) {
    const reasons = []
    if (noEndpoint) {
      reasons.push('还没有接口能力')
    } else if (noEnabledEndpoint) {
      reasons.push(`没有启用${endpointNames}`)
    }
    if (requiredKeyMissing) {
      reasons.push('没有 API Key')
    }
    return {
      level: 'setup',
      label: '待配置',
      canTest: false,
      reason: joinReasons(reasons),
      endpointCount: endpoints.length,
      enabledEndpointCount: enabledEndpoints.length,
      hasKey: endpoints.some(hasEndpointSavedApiKey)
    }
  }

  if (!config?.enabled) {
    return {
      level: 'standby',
      label: '可检查，未启用',
      canTest: true,
      reason: '接口已配置，可先检查连接，通过后再启用为当前能力的默认方案',
      endpointCount: endpoints.length,
      enabledEndpointCount: enabledEndpoints.length,
      hasKey: endpoints.some(hasEndpointSavedApiKey)
    }
  }

  return {
    level: 'active',
    label: '使用中',
    canTest: true,
    reason: '当前能力正在使用此方案',
    endpointCount: endpoints.length,
    enabledEndpointCount: enabledEndpoints.length,
    hasKey: endpoints.some(hasEndpointSavedApiKey)
  }
}

export function getApiConfigTestIssue(config) {
  const state = getApiConfigUsageState(config)
  if (state.canTest) {
    return ''
  }
  const name = configDisplayName(config)
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  const candidateEndpoints = endpoints.filter((endpoint) => endpoint.enabled).length
    ? endpoints.filter((endpoint) => endpoint.enabled)
    : endpoints
  const endpointNames = formatEndpointNames(candidateEndpoints, config)
  const missingKey = state.reason.includes('API Key')
  const missingEnabled = state.reason.includes('没有启用')
  const hasNoEndpoint = state.reason.includes('还没有接口能力')
  let action = '完善配置'
  if (hasNoEndpoint) {
    action = '换成已适配的服务商，或等待该服务商模板接入'
  } else if (missingKey && missingEnabled) {
    action = `补全 API Key，确认已选择${endpointNames}`
  } else if (missingKey) {
    action = '补全 API Key'
  } else if (missingEnabled) {
    action = `确认已选择${endpointNames}`
  }
  return `${name} 当前还不能检查连接：${state.reason}。请在“接入 API”里${action}，然后重新保存配置。`
}

export function hydrateApiPresetFormFromConfig(config, preset = {}, currentForm = {}) {
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  const selectedEndpoint = endpoints.find((endpoint) => endpoint.enabled) || endpoints[0] || null
  const templateValues = parseRequestTemplateValues(selectedEndpoint?.requestTemplate)
  const remarkValues = parseApiRemark(config?.remark || '')
  return {
    displayName: config?.displayName || preset.defaultDisplayName || preset.label || preset.value || '',
    apiKey: '',
    enabled: Boolean(config?.enabled),
    priority: Number(config?.priority || 10),
    defaultCity: currentForm.defaultCity || remarkValues.defaultCity || '成都',
    cityCodeStrategy: currentForm.cityCodeStrategy || 'city',
    baseUrl:
      inferBaseUrlFromEndpoint(selectedEndpoint, preset) ||
      remarkValues.baseUrl ||
      preset.defaultBaseUrl ||
      '',
    model: templateValues.model || remarkValues.model || preset.defaultModel || '',
    temperature: templateValues.temperature ?? Number(currentForm.temperature || 0.7),
    maxTokens: templateValues.maxTokens ?? Number(currentForm.maxTokens || 700),
    testAddress: currentForm.testAddress || '宽窄巷子',
    testOrigin: currentForm.testOrigin || '104.060000,30.670000',
    testDestination: currentForm.testDestination || '104.050000,30.650000',
    testCity: currentForm.testCity || currentForm.defaultCity || remarkValues.defaultCity || '成都',
    testCityCode: currentForm.testCityCode || '510100',
    testKeyword: currentForm.testKeyword || '宽窄巷子',
    testPrompt: currentForm.testPrompt || '请生成一个成都两日游建议。',
    enabledFeatures: collectPresetFeaturesFromConfig(config, preset)
  }
}

export function summarizeApiConfig(config) {
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  return {
    abilityType: config?.abilityType || '',
    provider: config?.provider || '',
    displayName: apiConfigSummaryDisplayName(config),
    enabled: Boolean(config?.enabled),
    endpointCount: endpoints.length,
    enabledEndpointCount: endpoints.filter((endpoint) => endpoint.enabled).length,
    hasKey: endpoints.some((endpoint) => Boolean(endpoint.maskedApiKey)),
    endpointTypes: endpoints.map((endpoint) => endpoint.endpointType).filter(Boolean)
  }
}

export function parseJsonObject(text, label = 'JSON') {
  const source = text.trim()
  if (!source) return {}
  const parsed = JSON.parse(source)
  if (!parsed || Array.isArray(parsed) || typeof parsed !== 'object') {
    throw new Error(`${label} 必须是对象。`)
  }
  return parsed
}

export function defaultEndpointTestVariables() {
  return JSON.stringify(
    {
      city: '成都',
      cityCode: '510100',
      spotName: '宽窄巷子',
      spotAddress: '成都市青羊区长顺街宽窄巷子',
      origin: '104.060000,30.670000',
      destination: '104.050000,30.650000',
      prompt: '请用一句中文回复：成都两日游适合怎么安排？'
    },
    null,
    2
  )
}

export function defaultApiTestVariables(capability, form = {}) {
  if (capability === 'llm') {
    return {
      prompt: form.testPrompt || '请用一句中文回复：成都两日游适合怎么安排？'
    }
  }
  if (capability === 'weather') {
    return {
      city: form.testCity || form.defaultCity || '成都',
      cityCode: form.testCityCode || '510100'
    }
  }
  if (capability === 'search') {
    return {
      city: form.testCity || form.defaultCity || '成都',
      spotName: form.testKeyword || '宽窄巷子',
      keywords: form.testKeyword || '宽窄巷子'
    }
  }
  return {
    city: form.testCity || form.defaultCity || '成都',
    cityCode: form.testCityCode || '510100',
    spotName: form.testKeyword || '宽窄巷子',
    keywords: form.testKeyword || '宽窄巷子',
    spotAddress: form.testAddress || '成都市青羊区长顺街宽窄巷子',
    origin: form.testOrigin || '104.060000,30.670000',
    destination: form.testDestination || '104.050000,30.650000'
  }
}

export function formatEndpointTestResult(result) {
  const mappedFields = formatMappedFields(result.mappedFields)
  const state = result.success ? '测试成功' : '测试失败'
  return [
    `${state}: ${result.message || ''}`.trim(),
    result.provider ? `provider=${result.provider}` : '',
    result.endpointType ? `endpoint=${result.endpointType}` : '',
    result.statusCode ? `status=${result.statusCode}` : '',
    result.durationMs || result.durationMs === 0 ? `duration=${result.durationMs}ms` : '',
    mappedFields ? `mapped=${mappedFields}` : '',
    result.responsePreview ? `preview=${result.responsePreview}` : ''
  ]
    .filter(Boolean)
    .join(' | ')
}

export function formatApiConfigTestResult(result) {
  const total = Number(result.totalCount || 0)
  const passed = Number(result.passedCount || 0)
  if (total === 0) {
    const name = configDisplayName(result)
    return `连接未开始：${name} 当前没有可检查的调用能力。请在“接入 API”里补全 API Key，选择能力，然后重新保存配置。`
  }
  const failedResults = (Array.isArray(result.results) ? result.results : []).filter((item) => !item.success)
  const firstFailure = failedResults.map((item) => item.message).find(Boolean)
  if (result.success) {
    return `连接成功：${passed}/${total} 项能力可用。`
  }
  return [
    `连接失败：${passed}/${total} 项能力可用。`,
    firstFailure ? `原因：${firstFailure}` : result.message || ''
  ]
    .filter(Boolean)
    .join(' ')
}

export function displayValue(item, key) {
  if (key === 'tags') {
    return item.tagsText || (Array.isArray(item.tags) ? item.tags.join(',') : '')
  }
  return item[key] ?? ''
}

function buildApiRemark(capability, preset, form) {
  if (capability === 'llm') {
    const baseUrl = form.baseUrl || preset.defaultBaseUrl || ''
    const model = form.model || preset.defaultModel || ''
    return [`模型: ${model}`, `Base URL: ${baseUrl}`].filter(Boolean).join('；')
  }
  const parts = []
  if (Array.isArray(form.enabledFeatures) && form.enabledFeatures.length) {
    parts.push(`启用能力: ${form.enabledFeatures.join(', ')}`)
  }
  return parts.join('；')
}

function buildLlmRequestTemplate(preset, form) {
  return JSON.stringify({
    body: {
      model: form.model || preset.defaultModel || '',
      messages: [
        {
          role: 'system',
          content: '你是旅游助手 API 连通性测试，只返回简短中文。'
        },
        {
          role: 'user',
          content: '{{prompt}}'
        }
      ],
      temperature: Number(form.temperature || 0.7),
      max_tokens: Number(form.maxTokens || 700),
      stream: false
    }
  })
}

function joinUrl(baseUrl, path) {
  if (!baseUrl) return path
  return `${baseUrl.replace(/\/$/, '')}/${path.replace(/^\//, '')}`
}

function buildQueryString(params) {
  const searchParams = new URLSearchParams()
  for (const [key, value] of Object.entries(params || {})) {
    if (value !== '' && value !== null && value !== undefined) {
      searchParams.set(key, String(value))
    }
  }
  const query = searchParams.toString()
  return query ? `?${query}` : ''
}

function formatMappedFields(mappedFields) {
  if (!mappedFields || typeof mappedFields !== 'object' || Array.isArray(mappedFields)) {
    return ''
  }
  return Object.entries(mappedFields)
    .map(([key, value]) => `${key}=${formatMappedValue(value)}`)
    .join(',')
}

function formatMappedValue(value) {
  if (value === null || value === undefined) {
    return ''
  }
  return typeof value === 'object' ? JSON.stringify(value) : String(value)
}

function normalizeToken(value) {
  return String(value || '').trim().toLowerCase()
}

function endpointTypesEquivalent(left, right) {
  const normalizedLeft = canonicalEndpointType(left)
  const normalizedRight = canonicalEndpointType(right)
  return Boolean(normalizedLeft && normalizedLeft === normalizedRight)
}

function canonicalEndpointType(value) {
  const aliases = {
    route: 'walking-route',
    'walking-route': 'walking-route'
  }
  const normalized = normalizeToken(value)
  return aliases[normalized] || normalized
}

function selectedPresetEndpointTypes(endpoints = [], enabledFeatures = []) {
  if (!Array.isArray(enabledFeatures) || !enabledFeatures.length) {
    return endpoints.map((endpoint) => endpoint.endpointType).filter(Boolean)
  }
  return endpoints
    .filter((endpoint) => enabledFeatures.includes(endpoint.featureKey || endpoint.endpointType))
    .map((endpoint) => endpoint.endpointType)
    .filter(Boolean)
}

function endpointRequiresApiKey(endpoint) {
  return ['query-key', 'header-key', 'bearer', 'bearer-token'].includes(normalizeToken(endpoint?.authType))
}

function hasEndpointSavedApiKey(endpoint) {
  return Boolean(String(endpoint?.maskedApiKey || '').trim())
}

function hasFormOrSavedApiKey(apiKey, existingConfig, endpointType) {
  if (String(apiKey || '').trim()) {
    return true
  }
  const existingEndpoint = findReusableApiEndpoint(existingConfig, endpointType)
  return Boolean(String(existingEndpoint?.maskedApiKey || '').trim())
}

function configDisplayName(config) {
  const raw = config?.displayName || config?.provider || ''
  const lower = normalizeToken(raw)
  const providerMap = {
    deepseek: 'DeepSeek',
    qwen: '通义千问',
    zhipu: '智谱',
    kimi: 'Kimi',
    ollama: 'Ollama 本地模型',
    amap: '高德',
    'openai-compatible': 'OpenAI-compatible',
    openai: 'OpenAI'
  }
  return providerMap[lower] || raw || '当前配置'
}

function apiConfigSummaryDisplayName(config) {
  if (normalizeApiAbilityForUi(config?.abilityType) === 'amap-web-service' && normalizeToken(config?.provider) === 'amap') {
    return '高德 Web 服务'
  }
  return config?.displayName || config?.provider || ''
}

function formatEndpointNames(endpoints = [], config = null) {
  const names = endpoints
    .map((endpoint) => endpointDisplayName(endpoint, config))
    .filter(Boolean)
  return names.length ? `“${names.join('、')}”` : '接口能力'
}

function endpointDisplayName(endpoint, config = null) {
  const preset = findProviderPreset(config?.abilityType, config?.provider)
  const presetEndpoint = (preset?.endpoints || []).find(
    (item) => item.endpointType === endpoint?.endpointType || item.featureKey === endpoint?.endpointType
  )
  const labels = {
    geocode: '地理编码',
    route: '路线规划',
    'walking-route': '路线规划',
    'poi-search': 'POI 搜索',
    'weather-live': '实时天气',
    'chat-completions': '对话补全'
  }
  return presetEndpoint?.label || labels[endpoint?.endpointType] || endpoint?.endpointType || ''
}

function findProviderPreset(abilityType, provider) {
  const presets = apiProviderPresets[abilityType] || []
  return presets.find((preset) => preset.value === provider) || null
}

function joinReasons(reasons) {
  if (!reasons.length) return ''
  if (reasons.length === 1) return reasons[0]
  return `${reasons.slice(0, -1).join('、')}，也${reasons[reasons.length - 1]}`
}

function parseApiRemark(remark) {
  const result = {}
  for (const part of String(remark || '').split(/[；;]/)) {
    const [rawKey, ...rawValueParts] = part.split(':')
    const key = String(rawKey || '').trim().toLowerCase()
    const value = rawValueParts.join(':').trim()
    if (!value) continue
    if (key === 'base url') result.baseUrl = value
    if (key === '模型') result.model = value
    if (key === '默认城市') result.defaultCity = value
  }
  return result
}

function parseRequestTemplateValues(template) {
  try {
    const parsed = JSON.parse(template || '{}')
    const body = parsed.body && typeof parsed.body === 'object' ? parsed.body : {}
    return {
      model: typeof body.model === 'string' ? body.model : '',
      temperature: numberOrNull(body.temperature),
      maxTokens: numberOrNull(body.max_tokens)
    }
  } catch {
    return {
      model: '',
      temperature: null,
      maxTokens: null
    }
  }
}

function numberOrNull(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

function inferBaseUrlFromEndpoint(endpoint, preset = {}) {
  const url = endpoint?.url || ''
  if (!url) return preset.defaultBaseUrl || ''
  const presetEndpoint = (preset.endpoints || []).find((item) => item.endpointType === endpoint.endpointType)
  const path = presetEndpoint?.path || endpointPathForType(endpoint.endpointType)
  if (path && url.endsWith(path)) {
    return url.slice(0, -path.length).replace(/\/$/, '')
  }
  return preset.defaultBaseUrl || ''
}

function endpointPathForType(endpointType) {
  const paths = {
    'chat-completions': '/chat/completions'
  }
  return paths[endpointType] || ''
}

function collectPresetFeaturesFromConfig(config, preset = {}) {
  const endpoints = Array.isArray(config?.endpoints) ? config.endpoints : []
  const presetEndpoints = preset.endpoints || []
  const enabledEndpointTypes = new Set(
    endpoints
      .filter((endpoint) => endpoint.enabled)
      .map((endpoint) => canonicalEndpointType(endpoint.endpointType))
      .filter(Boolean)
  )
  const existingEndpointTypes = new Set(
    endpoints
      .map((endpoint) => canonicalEndpointType(endpoint.endpointType))
      .filter(Boolean)
  )
  const sourceTypes = enabledEndpointTypes.size ? enabledEndpointTypes : existingEndpointTypes
  const features = presetEndpoints
    .filter((endpoint) => sourceTypes.has(canonicalEndpointType(endpoint.endpointType)))
    .map((endpoint) => endpoint.featureKey || endpoint.endpointType)
    .filter(Boolean)
  return features.length
    ? features
    : presetEndpoints.map((endpoint) => endpoint.featureKey || endpoint.endpointType).filter(Boolean)
}
