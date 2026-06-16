import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, resolve } from 'node:path'
import assert from 'node:assert/strict'
import vm from 'node:vm'

const __dirname = dirname(fileURLToPath(import.meta.url))
const appVue = readFileSync(resolve(__dirname, '../src/App.vue'), 'utf8')
const script = appVue.slice(appVue.indexOf('<script setup>'))

function extractFunction(name) {
  const start = script.indexOf(`function ${name}(`)
  assert.notEqual(start, -1, `missing function ${name}`)
  const braceStart = script.indexOf('{', start)
  let depth = 0
  let end = braceStart
  for (; end < script.length; end += 1) {
    const char = script[end]
    if (char === '{') depth += 1
    if (char === '}') {
      depth -= 1
      if (depth === 0) {
        end += 1
        break
      }
    }
  }
  return script.slice(start, end)
}

const context = vm.createContext({ console })
const helperNames = [
  'cleanTravelText',
  'normalizeRouteSpotName',
  'isGenericRouteToken',
  'hasRouteNameOverlap',
  'findScheduledSpot'
]

const helperSource = helperNames.map(extractFunction).join('\n\n') + `
this.findScheduledSpot = findScheduledSpot
`
new vm.Script(helperSource).runInContext(context)

const scenic = { name: '成都金融城双子塔', address: '高新区锦晖西一街55号' }

assert.equal(
  context.findScheduledSpot([scenic], { title: '老成都豌城鲜三样面' }),
  null,
  'shared city-name fragments must not cause unrelated food stops to match scenic POIs'
)

assert.deepEqual(
  context.findScheduledSpot([scenic], { title: '双子塔' }),
  scenic,
  'shortened but relevant scenic titles should still match the intended POI'
)

console.log('map name matching ignores misleading city-name overlap')
