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
  'saved-plans-drawer',
  'AI 理解摘要',
  'class="ai-understanding-panel"',
  'class="weather-forecast-grid"',
  'class="weather-forecast-card"',
  'class="route-day-tabs"',
  'v-for="day in routeDayTabs"',
  '@click="selectRouteDay(day.day)"',
  'v-for="day in visibleDayPlans"',
  'hotelPriceText(hotel)'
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

const contextMarkers = [
  'const activeTripContext = computed(() => {',
  '<strong>{{ activeTripContext.days }} 天 / {{ activeTripCompanionsLabel }}</strong>',
  '<strong>{{ activeTripBudgetLabel }}</strong>',
  '<strong>{{ activeTripTransportLabel }}</strong>',
  '<strong>{{ activeTripStyleLabel }}</strong>',
  'const aiUnderstandingItems = computed(() => {',
  'const weatherForecastCards = computed(() => {',
  'const activeRouteDay = ref(1)',
  'const routeDayTabs = computed(() => {',
  'const activeRouteDayPlan = computed(() => {',
  'const visibleDayPlans = computed(() => activeRouteDayPlan.value ? [activeRouteDayPlan.value] : [])',
  'v-for="item in orderedScheduleItems(day.schedule)"',
  'function orderedScheduleItems(schedule)',
  'async function selectRouteDay(day) {',
  'function resetActiveRouteDay() {',
  'const schedule = orderedScheduleItems(activeRouteDayPlan.value?.schedule)',
  "mapStatus.value = `${activeTripContext.value.city || '当前城市'}当天暂无可展示点位，请先生成包含真实地点的行程。`",
  "const geocoder = new AMap.Geocoder({ city: activeTripContext.value.city || '全国' })",
  "const geocoded = await withTimeout(",
  "geocodePoint(geocoder, `${activeTripContext.value.city || ''}${point.geocodeQuery || point.address || point.name}`)",
  "'AMAP_GEOCODE_TIMEOUT'"
]

for (const marker of contextMarkers) {
  assert.ok(appVue.includes(marker), `missing stable trip context marker: ${marker}`)
}

const directFormMarkers = [
  '<strong>{{ plan.days }} 天 / {{ form.peopleCount }} 人</strong>',
  '<strong>{{ form.budget }} 元</strong>',
  '<strong>{{ form.arrivalTransport }} · {{ form.cityTransport }}</strong>',
  '<strong>{{ form.travelStyle }}</strong>',
  '约 {{ hotel.pricePerNight }} 元/晚',
  'v-for="day in plan.dayPlans"',
  'orderedRouteSpots(plan.value.scenicSpots, plan.value.dayPlans || [])',
  "mapStatus.value = `${form.destinationCity || '当前城市'}暂无可展示点位，请先补充真实景点数据或启用外部搜索。`",
  "const geocoder = new AMap.Geocoder({ city: plan.value?.city || form.destinationCity })",
  "const geocoded = await geocodePoint(geocoder, `${plan.value?.city || form.destinationCity}${point.address || point.name}`)"
]

for (const marker of directFormMarkers) {
  assert.ok(!appVue.includes(marker), `result display should not depend on live form state: ${marker}`)
}

console.log('plan display structure uses stable active trip context')
