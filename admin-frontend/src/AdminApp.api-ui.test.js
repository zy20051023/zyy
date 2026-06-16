import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'

const source = readFileSync(new URL('./AdminApp.vue', import.meta.url), 'utf8')

describe('API management page structure', () => {
  it('includes a scenic ticket price review section in the admin shell', () => {
    expect(source).toContain("activeMenu === 'ticketPrices'")
    expect(source).toContain('景点票价审核')
    expect(source).toContain('审核通过')
    expect(source).toContain('拒绝候选')
    expect(source).toContain('手工回写正式票价')
  })

  it('keeps the main API page focused on access and existing configurations', () => {
    const apiSection = extractSection(source, "activeMenu === 'api'", "activeMenu === 'users'")

    expect(apiSection).toContain('接入 API')
    expect(apiSection).toContain('我已有的 API')
    expect(apiSection).toContain('检查连接')
    expect(apiSection).toContain('api-module-nav')
    expect(apiSection).toContain('按类型查看')
    expect(apiSection).toContain('groupedApiConfigs')
    expect(apiSection).toContain('savedKeyText(config)')
    expect(apiSection).toContain('savedKeyText(selectedProviderConfig)')
    expect(apiSection).not.toContain('保存并测试')
    expect(apiSection).not.toContain('测试提示词')
    expect(apiSection).not.toContain('测试城市')
    expect(apiSection).not.toContain('测试地址')
    expect(apiSection).not.toContain('默认城市')
    expect(apiSection).not.toContain('测试变量 JSON')
    expect(apiSection).not.toContain('Endpoint')
    expect(apiSection).not.toContain('高级配置')
  })

  it('removes legacy data, knowledge, and retrieval modules from the admin app shell', () => {
    expect(source).not.toContain("activeMenu === 'data'")
    expect(source).not.toContain("activeMenu === 'knowledge'")
    expect(source).not.toContain("activeMenu === 'retrieval'")
    expect(source).not.toContain('dataResources')
    expect(source).not.toContain('知识库管理')
    expect(source).not.toContain('AI 知识增强')
    expect(source).not.toContain('数据管理')
    expect(source).not.toContain('retrievalTypeOptions')
    expect(source).not.toContain('buildKnowledgeEnhancementPayloads')
    expect(source).not.toContain('normalizeRetrievalConfigPayload')
    expect(source).not.toContain('normalizeResourcePayload')
  })
})

function extractSection(text, startMarker, endMarker) {
  const start = text.indexOf(startMarker)
  const end = text.indexOf(endMarker, start + startMarker.length)
  expect(start).toBeGreaterThan(-1)
  expect(end).toBeGreaterThan(start)
  return text.slice(start, end)
}
