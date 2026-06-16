import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, resolve } from 'node:path'
import assert from 'node:assert/strict'

const __dirname = dirname(fileURLToPath(import.meta.url))
const appVue = readFileSync(resolve(__dirname, '../src/App.vue'), 'utf8')
const stylesCss = readFileSync(resolve(__dirname, '../src/styles.css'), 'utf8')

assert.ok(
  appVue.includes('VITE_AMAP_JS_KEY'),
  'frontend map must read the browser-side AMap JS API key'
)
assert.ok(
  appVue.includes('VITE_AMAP_JS_SECURITY_JSCODE'),
  'frontend map must read the documented AMap JS security code env var'
)
assert.ok(
  appVue.includes('VITE_AMAP_SECURITY_JSCODE'),
  'frontend map should keep backward compatibility with the old env var name'
)
assert.ok(
  appVue.includes('@click="switchPlanModule(item.key)"'),
  'module tabs must use switchPlanModule so route map can re-render after tab switches'
)
assert.ok(
  appVue.includes('async function switchPlanModule'),
  'route map switch handling must be explicit and testable'
)
assert.ok(
  appVue.includes("if (key === 'route'"),
  'switching back to the route module must trigger map recovery'
)
assert.ok(
  appVue.includes('const amapRendering = ref(false)'),
  'map must track the rendering phase so the container can be measured before AMap initializes'
)
assert.ok(
  appVue.includes(":class=\"{ visible: amapReady, measuring: amapRendering }\""),
  'AMap container must be measurable while the map is being initialized'
)
assert.ok(
  appVue.includes('await waitForMapLayout()'),
  'map rendering must wait for browser layout before fitting the viewport'
)
assert.ok(
  appVue.includes('fitAmapToRoute(points, markers)'),
  'route map must fit to resolved points instead of relying on a fixed startup zoom'
)
assert.ok(
  appVue.includes('function fitAmapToRoute'),
  'adaptive map viewport logic must live in a testable helper'
)
assert.ok(
  appVue.includes('function adaptiveMinimumZoom'),
  'map viewport fitting must avoid an over-zoomed-out route for compact city trips'
)
assert.ok(
  appVue.includes('function orderedRouteSpots'),
  'route map must order scenic points by the generated daily schedule, not only by recommendation list order'
)
assert.ok(
  appVue.includes('const routeMapResources = computed(() =>'),
  'route map must normalize scenic, hotel, and food resources before matching the daily schedule'
)
assert.ok(
  appVue.includes('plan.value.hotels'),
  'route map resources must include hotel candidates for arrival and stay schedule items'
)
assert.ok(
  appVue.includes("String(hotel?.priceConfidence || '').toUpperCase() === 'UNKNOWN'"),
  'route map must exclude hotels whose price and booking readiness are still unknown'
)
assert.ok(
  appVue.includes('.filter((item) => item?.name)'),
  'route map resource filtering must tolerate excluded hotel resources'
)
assert.ok(
  appVue.includes('plan.value.foods'),
  'route map resources must include food candidates so restaurant stops are not dropped'
)
assert.ok(
  appVue.includes('const schedule = orderedScheduleItems(activeRouteDayPlan.value?.schedule)'),
  'routeMapPoints must derive map points from the selected day schedule only, sorted by time'
)
assert.ok(
  appVue.includes('const mapPoints = orderedRoutePoints(routeMapResources.value, schedule, false, true)'),
  'routeMapPoints must use selected day schedule order and allow schedule-only POI fallbacks'
)
assert.ok(
  !appVue.includes('if (!routeMapResources.value.length) {'),
  'routeMapPoints must not skip schedule-only map fallbacks just because recommendation resources are empty'
)
assert.ok(
  !appVue.includes('dayPoints.length ? dayPoints : orderedRoutePoints(routeMapResources.value, schedule)'),
  'routeMapPoints must not fall back to the full resource pool when the selected day has no matched POIs'
)
assert.ok(
  appVue.includes('function schedulePointFromItem'),
  'route map must create geocodable points for schedule POIs that are not in recommendation cards'
)
assert.ok(
  appVue.includes('point.geocodeQuery || point.address || point.name'),
  'route geocoding must use a dedicated query for schedule-only map points'
)
assert.ok(
  appVue.includes('function hasRouteNameOverlap'),
  'route map matching must understand shortened schedule titles such as Disney park vs full POI names'
)
assert.ok(
  stylesCss.includes('.amap-container.measuring'),
  'map CSS must keep the container measurable during initialization'
)
assert.ok(
  appVue.includes('v-if="amapRendering" class="map-loading-state"'),
  'map must show an explicit loading state instead of a blank measuring container'
)
assert.ok(
  appVue.includes('const AMAP_SCRIPT_TIMEOUT_MS = 12000'),
  'map script loading must time out so blank loading does not hang forever'
)
assert.ok(
  appVue.includes('const AMAP_GEOCODE_TIMEOUT_MS = 8000'),
  'route geocoding must also time out so loading does not hang on unresolved points'
)
assert.ok(
  appVue.includes('const geocoded = await withTimeout('),
  'route geocoding should be wrapped in a timeout guard'
)
assert.ok(
  appVue.includes('正在加载高德地图与路线坐标...'),
  'map rendering should expose a loading status message while resolving AMap assets'
)
assert.ok(
  appVue.includes('正在解析当天路线坐标...'),
  'map rendering should expose a loading status message while resolving geocoding'
)
assert.ok(
  stylesCss.includes('.map-loading-state'),
  'map loading state should have dedicated styling instead of a blank white panel'
)
assert.ok(
  stylesCss.includes('height: clamp(360px, 50vh, 560px);'),
  'map should use a responsive height instead of a small fixed box'
)
assert.ok(
  stylesCss.includes('.route-top-stage {\n  order: -1;'),
  'route map must be visually promoted before route summaries and timeline content'
)
assert.ok(
  stylesCss.includes('grid-column: 1 / -1;'),
  'route map must span the route workspace instead of being squeezed into a lower grid cell'
)

console.log('frontend map config env names are supported')
