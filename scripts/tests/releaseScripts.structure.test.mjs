import assert from 'node:assert/strict'
import { existsSync, readFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = dirname(fileURLToPath(import.meta.url))
const root = resolve(__dirname, '../..')

function readProjectFile(relativePath) {
  const absolutePath = resolve(root, relativePath)
  assert.ok(existsSync(absolutePath), `${relativePath} should exist`)
  return readFileSync(absolutePath, 'utf8')
}

const startScript = readProjectFile('scripts/start-local.ps1')
assert.ok(startScript.includes('-Dmaven.repo.local=.m2'), 'backend must use project-local Maven cache')
assert.match(startScript, /\.npm-cache/, 'frontend installs must use project-local npm cache')
assert.match(startScript, /Start-Process/, 'local startup should launch services without global installs')
assert.ok(startScript.includes('runtime') && startScript.includes('logs'), 'service logs should stay inside the project')

const stopScript = readProjectFile('scripts/stop-local.ps1')
assert.ok(stopScript.includes('runtime') && stopScript.includes('pids'), 'stop script should read project-local pid files')
assert.match(stopScript, /Stop-Process/, 'stop script should stop started local services')

const checkScript = readProjectFile('scripts/check-release.ps1')
assert.ok(
  /node\s+scripts[\\/]tests[\\/]releaseScripts\.structure\.test\.mjs/.test(checkScript),
  'release check should verify release scripts and documentation'
)
assert.ok(checkScript.includes('Invoke-Expression'), 'release check should execute command lines in the current shell')
assert.ok(checkScript.includes('$LASTEXITCODE'), 'release check should fail fast when a command exits non-zero')

for (const expectedCommand of [
  'mvn "-Dmaven.repo.local=.m2" clean test',
  'npm run test:map-config',
  'npm run test:plan-display',
  'npm run build',
  'npm test'
]) {
  assert.ok(checkScript.includes(expectedCommand), `release check should include: ${expectedCommand}`)
}

const readme = readProjectFile('README.md')
assert.ok(/scripts[\\/]+start-local\.ps1/.test(readme), 'README should document local startup script')
assert.ok(/scripts[\\/]+check-release\.ps1/.test(readme), 'README should document release check script')

const testPlan = readProjectFile('docs/07-上线前测试计划.md')
assert.ok(/scripts[\\/]+check-release\.ps1/.test(testPlan), 'test plan should document release check script')

console.log('release scripts are documented and keep runtime artifacts local')
