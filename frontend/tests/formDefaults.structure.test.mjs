import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, resolve } from 'node:path'
import assert from 'node:assert/strict'

const __dirname = dirname(fileURLToPath(import.meta.url))
const appVue = readFileSync(resolve(__dirname, '../src/App.vue'), 'utf8')

const defaultFormStart = appVue.indexOf('const form = reactive({')
assert.notEqual(defaultFormStart, -1, 'default form definition should exist')
const defaultForm = appVue.slice(defaultFormStart, appVue.indexOf('})', defaultFormStart) + 2)
const defaultOptionsStart = appVue.indexOf('const options = reactive({')
assert.notEqual(defaultOptionsStart, -1, 'default options definition should exist')
const defaultOptions = appVue.slice(defaultOptionsStart, appVue.indexOf('})', defaultOptionsStart) + 2)

assert.ok(defaultOptions.includes('cities: []'), '城市候选默认应为空，只展示后端返回的真实城市，用户也可以手动输入')
assert.ok(defaultForm.includes("destinationCity: ''"), '目的城市默认应为空，让用户自己输入')
assert.ok(defaultForm.includes("startDate: ''"), '出发日期默认应为空')
assert.ok(defaultForm.includes("peopleType: ''"), '人员类型默认不应替用户选择')
assert.ok(defaultForm.includes("arrivalTransport: ''"), '到达方式默认不应替用户选择')
assert.ok(defaultForm.includes("cityTransport: ''"), '市内交通默认不应替用户选择')
assert.ok(defaultForm.includes('scenicPreferences: []'), '景点偏好默认不能自动勾选')
assert.ok(defaultForm.includes("specialNeeds: ''"), '特殊需求默认应为空，让用户自己补充真实需求')
assert.ok(defaultForm.includes("foodPreference: ''"), '美食偏好默认不应替用户选择')
assert.ok(defaultForm.includes("hotelPreference: ''"), '住宿偏好默认不应替用户选择')
assert.ok(defaultForm.includes("travelStyle: ''"), '游玩节奏默认不应替用户选择')

for (const marker of [
  '<option value="">请选择人员类型</option>',
  '<option value="">请选择到达方式</option>',
  '<option value="">请选择市内交通</option>',
  '<option value="">不预设游玩节奏</option>',
  '<option value="">不预设美食偏好</option>',
  '<option value="">不预设住宿偏好</option>'
]) {
  assert.ok(appVue.includes(marker), `下拉框需要提供空选项：${marker}`)
}

console.log('frontend form defaults do not preselect user preferences')
