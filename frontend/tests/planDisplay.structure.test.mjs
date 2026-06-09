import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, resolve } from 'node:path'
import assert from 'node:assert/strict'

const __dirname = dirname(fileURLToPath(import.meta.url))
const appVue = readFileSync(resolve(__dirname, '../src/App.vue'), 'utf8')
const template = appVue.slice(appVue.indexOf('<template>'), appVue.indexOf('</template>'))

const requiredMarkers = [
  'class="plan-flow"',
  'class="journey-overview"',
  'class="plan-primary"',
  'class="plan-support-grid"',
  'class="weather-note"',
  'class="spot-list user-list"',
  'saved-plans-drawer'
]

for (const marker of requiredMarkers) {
  assert.ok(appVue.includes(marker), `missing compact plan display marker: ${marker}`)
}

const removedMarkers = [
  'class="external-card"',
  'class="plan-dashboard"',
  'class="plan-side-panel"',
  'class="data-strip"',
  '<h3>外部信息补全</h3>',
  '外部数据已接入',
  '外部数据未启用',
  '搜索补全：',
  'class="two-column"'
]

for (const marker of removedMarkers) {
  assert.ok(!template.includes(marker), `legacy clutter marker should be removed from template: ${marker}`)
}

console.log('plan display structure is compact')
