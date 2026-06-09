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
  stylesCss.includes('.amap-container.measuring'),
  'map CSS must keep the container measurable during initialization'
)
assert.ok(
  stylesCss.includes('height: clamp(360px, 50vh, 560px);'),
  'map should use a responsive height instead of a small fixed box'
)

console.log('frontend map config env names are supported')
