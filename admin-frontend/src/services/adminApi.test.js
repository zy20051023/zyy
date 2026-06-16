import { describe, expect, it } from 'vitest'
import * as adminApiModule from './adminApi'
import {
  apiAbilityOptions,
  apiCapabilityCards,
  apiProviderPresets,
  buildApiConfigDraft,
  buildApiEndpointDrafts,
  createAdminClient,
  defaultApiTestVariables,
  defaultEndpointTestVariables,
  findReusableApiConfig,
  findReusableApiEndpoint,
  findStalePresetEndpoints,
  formatApiConfigTestResult,
  formatEndpointTestResult,
  getApiConfigTestIssue,
  getApiConfigUsageState,
  normalizeApiConfigPayload,
  normalizeApiEndpointPayload,
  normalizeApiAbilityForUi,
  getApiPresetSaveIssue,
  hydrateApiPresetFormFromConfig,
  parseJsonObject,
  summarizeApiConfig,
} from './adminApi'

describe('admin API helpers', () => {
  it('requests audit logs with encoded filters and pagination', async () => {
    const originalFetch = globalThis.fetch
    const calls = []
    globalThis.fetch = async (url, options) => {
      calls.push({ url, options })
      return {
        ok: true,
        status: 200,
        json: async () => ({ items: [], total: 0, page: 2, size: 20 })
      }
    }

    try {
      const client = createAdminClient(() => 'admin-token')
      const result = await client.listAuditLogs({
        keyword: '成都 订单',
        action: 'UPDATE',
        targetType: 'travel-plan',
        page: 2,
        size: 20,
        ignored: '',
        emptyValue: null
      })

      expect(result).toEqual({ items: [], total: 0, page: 2, size: 20 })
      expect(calls).toHaveLength(1)
      expect(calls[0].url).toBe(
        'http://localhost:8080/api/admin/audit-logs?keyword=%E6%88%90%E9%83%BD+%E8%AE%A2%E5%8D%95&action=UPDATE&targetType=travel-plan&page=2&size=20'
      )
      expect(calls[0].options.headers.Authorization).toBe('Bearer admin-token')
    } finally {
      globalThis.fetch = originalFetch
    }
  })

  it('requests audit logs without query string when filters are empty', async () => {
    const originalFetch = globalThis.fetch
    const calls = []
    globalThis.fetch = async (url, options) => {
      calls.push({ url, options })
      return {
        ok: true,
        status: 200,
        json: async () => ({ content: [] })
      }
    }

    try {
      const client = createAdminClient(() => '')
      await client.listAuditLogs({ keyword: '', action: undefined, targetType: null })

      expect(calls[0].url).toBe('http://localhost:8080/api/admin/audit-logs')
      expect(calls[0].options.headers.Authorization).toBeUndefined()
    } finally {
      globalThis.fetch = originalFetch
    }
  })

  it('posts API config usability tests with variables', async () => {
    const originalFetch = globalThis.fetch
    const calls = []
    globalThis.fetch = async (url, options) => {
      calls.push({ url, options })
      return {
        ok: true,
        status: 200,
        json: async () => ({
          success: true,
          totalCount: 1,
          passedCount: 1,
          failedCount: 0,
          results: []
        })
      }
    }

    try {
      const client = createAdminClient(() => 'admin-token')
      const result = await client.testApiConfig(12, { city: '成都' })

      expect(result.success).toBe(true)
      expect(calls).toHaveLength(1)
      expect(calls[0].url).toBe('http://localhost:8080/api/admin/external-api-configs/12/test')
      expect(calls[0].options.method).toBe('POST')
      expect(JSON.parse(calls[0].options.body)).toEqual({ variables: { city: '成都' } })
      expect(calls[0].options.headers.Authorization).toBe('Bearer admin-token')
    } finally {
      globalThis.fetch = originalFetch
    }
  })

  it('does not expose legacy admin data, knowledge, or retrieval helpers', () => {
    expect(adminApiModule.dataResources).toBeUndefined()
    expect(adminApiModule.retrievalTypeOptions).toBeUndefined()
    expect(adminApiModule.normalizeResourcePayload).toBeUndefined()
    expect(adminApiModule.normalizeRetrievalConfigPayload).toBeUndefined()
    expect(adminApiModule.buildKnowledgeEnhancementPayloads).toBeUndefined()
    expect(adminApiModule.summarizeKnowledgeEnhancement).toBeUndefined()
    expect(adminApiModule.formatRetrievalTestResult).toBeUndefined()
  })

  it('requests scenic ticket price review endpoints', async () => {
    const originalFetch = globalThis.fetch
    const calls = []
    globalThis.fetch = async (url, options) => {
      calls.push({ url, options })
      return {
        ok: true,
        status: 200,
        json: async () => ([])
      }
    }

    try {
      const client = createAdminClient(() => 'admin-token')
      await client.listScenicTicketPriceCandidates({ reviewStatus: 'PENDING', city: '成都', keyword: '武侯祠' })
      await client.approveScenicTicketPriceCandidate(7, { approvedPrice: 80, free: false, note: '官网价' })
      await client.rejectScenicTicketPriceCandidate(8, { note: '价格不可信' })
      await client.updateScenicSpotTicketPrice(9, { ticketPriceStatus: 'APPROVED_FREE', ticketPrice: 0, note: '开放式景区' })

      expect(calls[0].url).toBe('http://localhost:8080/api/admin/scenic-ticket-price-candidates?reviewStatus=PENDING&city=%E6%88%90%E9%83%BD&keyword=%E6%AD%A6%E4%BE%AF%E7%A5%A0')
      expect(calls[1].url).toBe('http://localhost:8080/api/admin/scenic-ticket-price-candidates/7/approve')
      expect(calls[2].url).toBe('http://localhost:8080/api/admin/scenic-ticket-price-candidates/8/reject')
      expect(calls[3].url).toBe('http://localhost:8080/api/admin/scenic-spots/9/ticket-price')
      expect(calls[1].options.method).toBe('POST')
      expect(calls[2].options.method).toBe('POST')
      expect(calls[3].options.method).toBe('PATCH')
      expect(calls[1].options.headers.Authorization).toBe('Bearer admin-token')
    } finally {
      globalThis.fetch = originalFetch
    }
  })

  it('does not expose legacy admin client methods', () => {
    const client = createAdminClient(() => '')

    expect(client.listData).toBeUndefined()
    expect(client.saveData).toBeUndefined()
    expect(client.deleteData).toBeUndefined()
    expect(client.listKnowledgeDocuments).toBeUndefined()
    expect(client.uploadKnowledgeDocument).toBeUndefined()
    expect(client.enableKnowledgeDocument).toBeUndefined()
    expect(client.disableKnowledgeDocument).toBeUndefined()
    expect(client.deleteKnowledgeDocument).toBeUndefined()
    expect(client.listKnowledgeChunks).toBeUndefined()
    expect(client.enableKnowledgeChunk).toBeUndefined()
    expect(client.disableKnowledgeChunk).toBeUndefined()
    expect(client.deleteKnowledgeChunk).toBeUndefined()
    expect(client.listRetrievalConfigs).toBeUndefined()
    expect(client.saveRetrievalConfig).toBeUndefined()
    expect(client.enableRetrievalConfig).toBeUndefined()
    expect(client.disableRetrievalConfig).toBeUndefined()
    expect(client.deleteRetrievalConfig).toBeUndefined()
    expect(client.testRetrievalConfig).toBeUndefined()
  })

  it('normalizes API config and endpoint payloads with defaults', () => {
    expect(
      normalizeApiConfigPayload({
        abilityType: '',
        provider: 'amap',
        displayName: '高德地图',
        enabled: true,
        priority: '3',
        remark: ''
      })
    ).toEqual({
      abilityType: 'amap-web-service',
      provider: 'amap',
      displayName: '高德地图',
      enabled: true,
      priority: 3,
      remark: ''
    })

    expect(
      normalizeApiEndpointPayload({
        endpointType: 'geocode',
        url: 'https://example.test',
        method: '',
        authType: '',
        apiKey: '',
        keyParamName: '',
        requestTemplate: '',
        responseMapping: '',
        enabled: false
      })
    ).toEqual({
      endpointType: 'geocode',
      url: 'https://example.test',
      method: 'GET',
      authType: 'none',
      apiKey: '',
      keyParamName: 'key',
      requestTemplate: '{}',
      responseMapping: '{}',
      enabled: false
    })
  })

  it('accepts endpoint test variables only when JSON is an object', () => {
    expect(parseJsonObject(defaultEndpointTestVariables(), '测试变量 JSON')).toMatchObject({
      city: '成都',
      cityCode: '510100',
      prompt: '请用一句中文回复：成都两日游适合怎么安排？'
    })
    expect(() => parseJsonObject('[]', '测试变量 JSON')).toThrow('测试变量 JSON 必须是对象。')
  })

  it('formats endpoint test result summaries for the message area', () => {
    expect(
      formatEndpointTestResult({
        success: true,
        message: 'ok',
        provider: 'amap',
        endpointType: 'geocode',
        statusCode: 200,
        responsePreview: '{"status":"1"}'
      })
    ).toBe('测试成功: ok | provider=amap | endpoint=geocode | status=200 | preview={"status":"1"}')
  })

  it('formats endpoint test diagnostics with duration and mapped fields', () => {
    const summary = formatEndpointTestResult({
      success: true,
      message: 'ok',
      provider: 'amap',
      endpointType: 'geocode',
      statusCode: 200,
      durationMs: 42,
      responsePreview: '{"status":"1"}',
      mappedFields: {
        locationPath: '104.1,30.1',
        statusPath: '1'
      }
    })

    expect(summary).toContain('duration=42ms')
    expect(summary).toContain('mapped=locationPath=104.1,30.1,statusPath=1')
  })

  it('formats API config test summaries as concise connection messages', () => {
    const summary = formatApiConfigTestResult({
      success: false,
      message: 'API config test failed: 1/2 endpoints passed; failed endpoints: route.',
      provider: 'amap',
      abilityType: 'map',
      totalCount: 2,
      passedCount: 1,
      failedCount: 1,
      results: [
        { success: true, endpointType: 'geocode' },
        { success: false, endpointType: 'route', message: 'Endpoint test failed: invalid key' }
      ]
    })

    expect(summary).toContain('连接失败')
    expect(summary).toContain('1/2 项能力可用')
    expect(summary).toContain('Endpoint test failed: invalid key')
    expect(summary).not.toContain('provider=')
    expect(summary).not.toContain('ability=')
    expect(summary).not.toContain('failed=route')
  })

  it('formats config-level tests with no enabled endpoint as an actionable setup message', () => {
    const summary = formatApiConfigTestResult({
      success: false,
      message: '没有启用的 Endpoint，请至少启用一个接口能力后再测试。',
      provider: 'deepseek',
      abilityType: 'llm',
      totalCount: 0,
      passedCount: 0,
      failedCount: 0,
      results: []
    })

    expect(summary).toContain('连接未开始')
    expect(summary).toContain('DeepSeek')
    expect(summary).toContain('重新保存配置')
    expect(summary).not.toContain('passed=0/0')
  })

  it('defines capability cards for API management presets', () => {
    expect(apiAbilityOptions.map((item) => item.value)).toEqual(['amap-web-service', 'llm'])
    expect(apiCapabilityCards.map((item) => item.key)).toEqual(['amap-web-service', 'llm'])
    expect(Object.keys(apiProviderPresets)).toEqual(['amap-web-service', 'llm'])
    expect(apiProviderPresets.map).toBeUndefined()
    expect(apiProviderPresets.weather).toBeUndefined()
    expect(apiProviderPresets.search).toBeUndefined()
    expect(apiCapabilityCards.find((item) => item.key === 'amap-web-service')).toMatchObject({
      title: '高德 Web 服务',
      endpointTypes: ['geocode', 'walking-route', 'poi-search', 'weather-live']
    })
    expect(apiProviderPresets.llm.slice(0, 4).map((item) => item.value)).toEqual([
      'deepseek',
      'qwen',
      'zhipu',
      'kimi'
    ])
  })

  it('groups legacy amap map weather and search configs into the unified web service ability', () => {
    expect(normalizeApiAbilityForUi('map')).toBe('amap-web-service')
    expect(normalizeApiAbilityForUi('weather')).toBe('amap-web-service')
    expect(normalizeApiAbilityForUi('search')).toBe('amap-web-service')
    expect(normalizeApiAbilityForUi('llm')).toBe('llm')
  })

  it('builds unified amap web service config and endpoint drafts from one key', () => {
    const preset = apiProviderPresets['amap-web-service'].find((item) => item.value === 'amap')
    const form = {
      displayName: '高德 Web 服务',
      apiKey: 'amap-key',
      enabled: true,
      defaultCity: '成都',
      enabledFeatures: ['geocode', 'route', 'poi-search', 'weather-live'],
      testAddress: '宽窄巷子',
      testOrigin: '104.060000,30.670000',
      testDestination: '104.050000,30.650000'
    }

    expect(buildApiConfigDraft('amap-web-service', preset, form)).toEqual({
      abilityType: 'amap-web-service',
      provider: 'amap',
      displayName: '高德 Web 服务',
      enabled: true,
      priority: 10,
      remark: '启用能力: geocode, route, poi-search, weather-live'
    })

    expect(buildApiEndpointDrafts('amap-web-service', preset, form)).toEqual([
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
        endpointType: 'walking-route',
        url: 'https://restapi.amap.com/v3/direction/walking',
        method: 'GET',
        authType: 'query-key',
        apiKey: 'amap-key',
        keyParamName: 'key',
        requestTemplate: '{"query":{"origin":"{{origin}}","destination":"{{destination}}"}}',
        responseMapping: '{"distancePath":"route.paths[0].distance","durationPath":"route.paths[0].duration"}',
        enabled: true
      },
      {
        endpointType: 'weather-live',
        url: 'https://restapi.amap.com/v3/weather/weatherInfo',
        method: 'GET',
        authType: 'query-key',
        apiKey: 'amap-key',
        keyParamName: 'key',
        requestTemplate: '{"query":{"city":"{{cityCode}}","extensions":"base"}}',
        responseMapping:
          '{"weatherPath":"lives[0].weather","temperaturePath":"lives[0].temperature","windDirectionPath":"lives[0].winddirection","windPowerPath":"lives[0].windpower","reportTimePath":"lives[0].reporttime"}',
        enabled: true
      },
      {
        endpointType: 'poi-search',
        url: 'https://restapi.amap.com/v3/place/text',
        method: 'GET',
        authType: 'query-key',
        apiKey: 'amap-key',
        keyParamName: 'key',
        requestTemplate: '{"query":{"keywords":"{{spotName}}","city":"{{city}}"}}',
        responseMapping:
          '{"itemsPath":"pois","namePath":"name","addressPath":"address","businessAreaPath":"business_area"}',
        enabled: true
      }
    ])
  })

  it('finds reusable configs and endpoints so preset saves update instead of duplicating providers', () => {
    const configs = [
      { id: 1, abilityType: 'llm', provider: 'qwen', enabled: true, endpoints: [] },
      { id: 2, abilityType: 'llm', provider: 'deepseek', enabled: false, endpoints: [] },
      { id: 3, abilityType: 'llm', provider: 'deepseek', enabled: true, endpoints: [] }
    ]

    expect(findReusableApiConfig(configs, 'llm', 'deepseek', 2)?.id).toBe(2)
    expect(findReusableApiConfig(configs, 'llm', 'deepseek', '')?.id).toBe(3)
    expect(findReusableApiConfig(configs, 'map', 'deepseek', '')).toBeNull()

    expect(
      findReusableApiEndpoint(
        {
          endpoints: [
            { id: 10, endpointType: 'geocode' },
            { id: 11, endpointType: 'route' }
          ]
        },
        'route'
      )?.id
    ).toBe(11)
    expect(
      findReusableApiEndpoint(
        {
          endpoints: [
            { id: 10, endpointType: 'geocode' },
            { id: 11, endpointType: 'route' }
          ]
        },
        'walking-route'
      )?.id
    ).toBe(11)
    expect(findReusableApiEndpoint({ endpoints: [] }, 'route')).toBeNull()
  })

  it('finds stale alias endpoints that should be disabled after preset saves', () => {
    const stale = findStalePresetEndpoints(
      {
        endpoints: [
          { id: 10, endpointType: 'geocode', enabled: true },
          { id: 11, endpointType: 'route', enabled: true },
          { id: 12, endpointType: 'walking-route', enabled: true },
          { id: 13, endpointType: 'custom-route', enabled: true }
        ]
      },
      [{ endpointType: 'geocode' }, { endpointType: 'walking-route' }],
      [10, 12]
    )

    expect(stale.map((endpoint) => endpoint.id)).toEqual([11])
  })

  it('blocks save-and-test for key-based presets without a new or saved API key', () => {
    const preset = apiProviderPresets.llm.find((item) => item.value === 'deepseek')

    expect(
      getApiPresetSaveIssue(
        preset,
        { enabled: true, apiKey: '', enabledFeatures: ['chat-completions'] },
        null,
        true
      )
    ).toContain('API Key')

    expect(
      getApiPresetSaveIssue(
        preset,
        { enabled: true, apiKey: '', enabledFeatures: ['chat-completions'] },
        {
          endpoints: [{ endpointType: 'chat-completions', maskedApiKey: 'deep****key' }]
        },
        true
      )
    ).toBe('')

    expect(
      getApiPresetSaveIssue(
        preset,
        { enabled: true, apiKey: 'new-key', enabledFeatures: ['chat-completions'] },
        null,
        true
      )
    ).toBe('')
  })

  it('prevents direct provider tests when the saved provider is not ready to use', () => {
    expect(
      getApiConfigTestIssue({
        provider: 'deepseek',
        displayName: 'DeepSeek',
        abilityType: 'llm',
        enabled: true,
        endpoints: [
          {
            endpointType: 'chat-completions',
            enabled: false,
            authType: 'bearer',
            maskedApiKey: ''
          }
        ]
      })
    ).toBe('DeepSeek 当前还不能检查连接：没有启用“对话补全”，也没有 API Key。请在“接入 API”里补全 API Key，确认已选择“对话补全”，然后重新保存配置。')

    expect(
      getApiConfigTestIssue({
        provider: 'qwen',
        displayName: '通义千问',
        abilityType: 'llm',
        enabled: true,
        endpoints: [
          {
            endpointType: 'chat-completions',
            enabled: true,
            authType: 'bearer',
            maskedApiKey: ''
          }
        ]
      })
    ).toContain('API Key')

    expect(
      getApiConfigTestIssue({
        provider: 'ollama',
        displayName: 'Ollama 本地模型',
        abilityType: 'llm',
        enabled: true,
        endpoints: [
          {
            endpointType: 'chat-completions',
            enabled: true,
            authType: 'none',
            maskedApiKey: ''
          }
        ]
      })
    ).toBe('')
  })

  it('summarizes API provider readiness for a console-style provider list', () => {
    expect(
      getApiConfigUsageState({
        displayName: 'DeepSeek',
        enabled: true,
        endpoints: [
          {
            endpointType: 'chat-completions',
            enabled: false,
            authType: 'bearer',
            maskedApiKey: ''
          }
        ]
      })
    ).toMatchObject({
      level: 'setup',
      label: '待配置',
      canTest: false
    })

    expect(
      getApiConfigUsageState({
        displayName: '通义千问',
        enabled: false,
        endpoints: [
          {
            endpointType: 'chat-completions',
            enabled: true,
            authType: 'bearer',
            maskedApiKey: 'sk-***'
          }
        ]
      })
    ).toMatchObject({
      level: 'standby',
      label: '可检查，未启用',
      canTest: true
    })
  })

  it('lets local Ollama preset save without an API key', () => {
    const preset = apiProviderPresets.llm.find((item) => item.value === 'ollama')
    const endpoint = buildApiEndpointDrafts('llm', preset, {
      enabled: true,
      apiKey: '',
      enabledFeatures: ['chat-completions']
    })[0]

    expect(endpoint.authType).toBe('none')
    expect(getApiPresetSaveIssue(preset, { enabled: true, apiKey: '', enabledFeatures: ['chat-completions'] }, null, true)).toBe('')
  })

  it('builds amap weather endpoint drafts from simple fields', () => {
    const preset = apiProviderPresets['amap-web-service'].find((item) => item.value === 'amap')
    const form = {
      displayName: '高德天气',
      apiKey: 'weather-key',
      enabled: true,
      defaultCity: '成都',
      enabledFeatures: ['weather-live'],
      testCity: '成都'
    }

    expect(buildApiConfigDraft('amap-web-service', preset, form)).toEqual({
      abilityType: 'amap-web-service',
      provider: 'amap',
      displayName: '高德天气',
      enabled: true,
      priority: 10,
      remark: '启用能力: weather-live'
    })

    const drafts = buildApiEndpointDrafts('amap-web-service', preset, form)
    expect(drafts.find((item) => item.endpointType === 'weather-live')).toMatchObject({
      endpointType: 'weather-live',
      apiKey: 'weather-key',
      enabled: true
    })
    expect(drafts.filter((item) => item.enabled).map((item) => item.endpointType)).toEqual(['weather-live'])
  })

  it('builds amap search endpoint drafts from simple fields', () => {
    const preset = apiProviderPresets['amap-web-service'].find((item) => item.value === 'amap')
    const form = {
      displayName: '高德 POI',
      apiKey: 'search-key',
      enabled: true,
      defaultCity: '成都',
      enabledFeatures: ['poi-search'],
      testKeyword: '宽窄巷子'
    }

    expect(buildApiConfigDraft('amap-web-service', preset, form).remark).toBe('启用能力: poi-search')

    const drafts = buildApiEndpointDrafts('amap-web-service', preset, form)
    expect(drafts.find((item) => item.endpointType === 'poi-search')).toMatchObject({
      endpointType: 'poi-search',
      apiKey: 'search-key',
      enabled: true
    })
    expect(drafts.filter((item) => item.enabled).map((item) => item.endpointType)).toEqual(['poi-search'])
  })

  it('builds llm chat completion endpoint drafts for deepseek with a real messages body', () => {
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
      remark: '模型: deepseek-v4-flash；Base URL: https://api.deepseek.com'
    })

    expect(buildApiEndpointDrafts('llm', preset, form)).toEqual([
      {
        endpointType: 'chat-completions',
        url: 'https://api.deepseek.com/chat/completions',
        method: 'POST',
        authType: 'bearer',
        apiKey: 'deepseek-key',
        keyParamName: 'Authorization',
        requestTemplate:
          '{"body":{"model":"deepseek-v4-flash","messages":[{"role":"system","content":"你是旅游助手 API 连通性测试，只返回简短中文。"},{"role":"user","content":"{{prompt}}"}],"temperature":0.4,"max_tokens":900,"stream":false}}',
        responseMapping: '{"contentPath":"choices[0].message.content"}',
        enabled: true
      }
    ])
  })

  it('hydrates the simple provider form from an existing DeepSeek config', () => {
    const preset = apiProviderPresets.llm.find((item) => item.value === 'deepseek')
    const form = hydrateApiPresetFormFromConfig(
      {
        id: 9,
        abilityType: 'llm',
        provider: 'deepseek',
        displayName: '我的 DeepSeek',
        enabled: true,
        priority: 7,
        endpoints: [
          {
            endpointType: 'chat-completions',
            url: 'https://api.deepseek.com/chat/completions',
            enabled: false,
            maskedApiKey: '',
            requestTemplate:
              '{"body":{"model":"deepseek-v4-flash","messages":[{"role":"user","content":"{{prompt}}"}],"temperature":0.2,"max_tokens":500,"stream":false}}'
          }
        ]
      },
      preset,
      { testPrompt: '保留我的测试提示词' }
    )

    expect(form).toMatchObject({
      displayName: '我的 DeepSeek',
      apiKey: '',
      enabled: true,
      priority: 7,
      baseUrl: 'https://api.deepseek.com',
      model: 'deepseek-v4-flash',
      temperature: 0.2,
      maxTokens: 500,
      testPrompt: '保留我的测试提示词',
      enabledFeatures: ['chat-completions']
    })
  })

  it('builds kimi as an OpenAI-compatible Chinese model provider', () => {
    const preset = apiProviderPresets.llm.find((item) => item.value === 'kimi')
    const form = {
      displayName: '',
      apiKey: 'moonshot-key',
      enabled: true,
      baseUrl: '',
      model: '',
      temperature: '0.7',
      maxTokens: '700',
      testPrompt: '生成一句杭州旅行建议'
    }

    expect(buildApiConfigDraft('llm', preset, form)).toMatchObject({
      abilityType: 'llm',
      provider: 'kimi',
      displayName: 'Kimi',
      remark: '模型: kimi-k2.6；Base URL: https://api.moonshot.ai/v1'
    })
    expect(buildApiEndpointDrafts('llm', preset, form)[0]).toMatchObject({
      url: 'https://api.moonshot.ai/v1/chat/completions',
      authType: 'bearer',
      apiKey: 'moonshot-key'
    })
  })

  it('provides simple default test variables for config-level tests', () => {
    expect(defaultApiTestVariables('amap-web-service')).toMatchObject({
      city: '成都',
      cityCode: '510100',
      spotName: '宽窄巷子',
      keywords: '宽窄巷子'
    })
    expect(defaultApiTestVariables('weather')).toMatchObject({
      city: '成都',
      cityCode: '510100'
    })
    expect(defaultApiTestVariables('llm', { testPrompt: '自定义提示' })).toEqual({
      prompt: '自定义提示'
    })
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
      displayName: '高德 Web 服务',
      enabled: true,
      endpointCount: 2,
      enabledEndpointCount: 1,
      hasKey: true,
      endpointTypes: ['geocode', 'route']
    })
  })

})
