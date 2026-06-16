# Frontend Map Command Center Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将用户端重构为浅色未来地图指挥台风的 AI 旅游工作台，突出地图、路线、AI 规划和情报面板。

**Architecture:** 保持 `frontend/src/App.vue` 作为页面编排入口，先重构信息架构，再用 `frontend/src/styles.css` 统一视觉系统和响应式布局。功能语义不变，优先通过模板分区、视觉优先级和卡片/导航系统升级，把当前“左表单 + 右结果”改造成“顶部摘要 + 左配置 + 中地图 + 右情报”的桌面工作台。

**Tech Stack:** Vue 3（`<script setup>`）、Vite、原生 CSS、现有高德 JS 集成、Node 结构测试脚本

---

## File Structure

### Modify
- `frontend/src/App.vue`
  - 重组页面骨架、导航语义、模块层级和空状态文案
  - 保留现有数据获取、地图加载、用户登录、保存行程逻辑
- `frontend/src/styles.css`
  - 重写设计 token、工作台布局、卡片系统、导航系统、地图主舞台、情报栏和响应式规则
- `frontend/tests/planDisplay.structure.test.mjs`
  - 调整结构断言，匹配新的工作台命名与主模块布局

### Verify only
- `frontend/tests/mapConfig.structure.test.mjs`
  - 确认地图配置兼容性不被破坏

---

### Task 1: 重构工作台信息架构

**Files:**
- Modify: `frontend/src/App.vue`
- Test: `frontend/tests/planDisplay.structure.test.mjs`

- [ ] **Step 1: 写出新的结构测试断言**

```js
import { readFileSync } from 'node:fs'
import assert from 'node:assert/strict'

const source = readFileSync(new URL('../src/App.vue', import.meta.url), 'utf8')

assert.ok(source.includes('旅行任务配置'))
assert.ok(source.includes('路线总览'))
assert.ok(source.includes('景点节点'))
assert.ok(source.includes('预算情报'))
assert.ok(source.includes('历史档案'))
assert.ok(source.includes('map-stage'))
assert.ok(source.includes('intel-panel'))
```

- [ ] **Step 2: 运行结构测试，确认先失败**

Run:
```bash
cd frontend && npm run test:plan-display
```

Expected: FAIL，提示缺少新命名或新布局标记。

- [ ] **Step 3: 重构 `App.vue` 顶层布局骨架**

将当前主体结构改成：

```vue
<main v-else class="app-shell command-center-shell">
  <header class="workspace-header">
    <div class="workspace-brand">...</div>
    <div class="workspace-summary">...</div>
    <div class="workspace-actions">...</div>
  </header>

  <section class="workspace-grid">
    <aside class="mission-panel">...</aside>
    <section class="map-stage">...</section>
    <aside class="intel-panel">...</aside>
  </section>
</main>
```

同时把原有模块内容重新归位：
- 左侧 `mission-panel`：登录态、表单、生成按钮
- 中间 `map-stage`：地图、路线、点位
- 右侧 `intel-panel`：AI 理解、时间线、景点、住吃、预算、历史档案

- [ ] **Step 4: 重命名模块导航与标题语义**

在 `App.vue` 中调整 `planModules`：

```js
const planModules = computed(() => [
  { key: 'route', label: '路线总览', meta: `${plan.value?.dayPlans?.length || 0} 天` },
  { key: 'spots', label: '景点节点', meta: `${plan.value?.scenicSpots?.length || 0} 个` },
  { key: 'stayFood', label: '住吃配置', meta: `${plan.value?.hotels?.length || 0}/${plan.value?.foods?.length || 0}` },
  { key: 'budget', label: '预算情报', meta: `${totalBudgetAmount.value} 元` },
  { key: 'saved', label: '历史档案', meta: `${savedPlans.value.length} 条` }
])
```

保留 key，不改现有业务切换逻辑。

- [ ] **Step 5: 运行结构测试，确认通过**

Run:
```bash
cd frontend && npm run test:plan-display
```

Expected: PASS，输出类似 `plan display structure is compact`。

- [ ] **Step 6: 提交这一阶段**

```bash
git add frontend/src/App.vue frontend/tests/planDisplay.structure.test.mjs
git commit -m "feat: restructure frontend into map command center layout"
```

---

### Task 2: 建立浅色未来地图指挥台视觉系统

**Files:**
- Modify: `frontend/src/styles.css`

- [ ] **Step 1: 先写下需要替换的视觉 token**

在 `styles.css` 顶部把现有 token 改成浅色科技工作台体系：

```css
:root {
  --bg: #eef4f7;
  --bg-elevated: rgba(255, 255, 255, 0.78);
  --panel: rgba(255, 255, 255, 0.88);
  --panel-strong: #ffffff;
  --line: rgba(111, 141, 156, 0.22);
  --line-strong: rgba(54, 88, 108, 0.18);
  --ink: #12222d;
  --muted: #607584;
  --teal: #0d8d86;
  --teal-glow: rgba(13, 141, 134, 0.22);
  --indigo: #284e7a;
  --amber: #c78a2c;
  --danger: #c45b4b;
  --shadow: 0 18px 48px rgba(17, 34, 45, 0.10);
}
```

- [ ] **Step 2: 为新的工作台布局写主样式**

在 `styles.css` 中新增/替换：

```css
.command-center-shell {
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(13, 141, 134, 0.10), transparent 28%),
    radial-gradient(circle at top right, rgba(40, 78, 122, 0.10), transparent 24%),
    linear-gradient(180deg, #f7fbfc, #eef4f7 42%, #edf3f6 100%);
}

.workspace-grid {
  display: grid;
  gap: 18px;
  grid-template-columns: 360px minmax(0, 1.2fr) 420px;
  padding: 18px 24px 24px;
}

.mission-panel,
.map-stage,
.intel-panel,
.workspace-header {
  border: 1px solid var(--line);
  background: var(--panel);
  backdrop-filter: blur(18px);
  box-shadow: var(--shadow);
}
```

- [ ] **Step 3: 升级卡片、按钮、标签、导航系统**

重写这些类：
- `.primary-button`
- `.ghost-button`
- `.module-tabs`
- `.feature-card`
- `.meta-line`
- `.plan-stat-row`
- `.source-metric-grid`

参考样式：

```css
.primary-button {
  background: linear-gradient(135deg, #0d8d86, #1a6da8);
  box-shadow: 0 14px 28px rgba(13, 141, 134, 0.24);
}

.module-tabs button.active {
  background: linear-gradient(135deg, rgba(13, 141, 134, 0.14), rgba(40, 78, 122, 0.16));
  border-color: rgba(13, 141, 134, 0.24);
  color: var(--ink);
}

.feature-card {
  background: linear-gradient(180deg, rgba(255,255,255,0.94), rgba(247,251,252,0.92));
  border: 1px solid var(--line);
}
```

- [ ] **Step 4: 强化地图主舞台与右侧情报栏气质**

至少重写这些区域：
- `.route-map-card`
- `.map-header`
- `.map-fallback`
- `.map-route-line`
- `.map-marker`
- `.timeline-section`
- `.ai-understanding-panel`

目标：
- 地图有“未来导航台”气质
- AI 理解面板成为高对比情报卡
- 时间线和点位语言统一

- [ ] **Step 5: 运行前端构建验证样式变更**

Run:
```bash
cd frontend && npm run build
```

Expected: build 成功，输出 `✓ built in ...`。

- [ ] **Step 6: 提交这一阶段**

```bash
git add frontend/src/styles.css
git commit -m "feat: add futuristic map command center visual system"
```

---

### Task 3: 升级地图主舞台与 AI 情报模块表达

**Files:**
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/styles.css`

- [ ] **Step 1: 重写顶部工作台摘要区**

在 `App.vue` 中新增全局摘要字段展示：

```vue
<header class="workspace-header">
  <div class="workspace-brand">
    <p class="eyebrow">AI TRAVEL WORKBENCH</p>
    <h1>未来旅行地图指挥台</h1>
  </div>
  <div class="workspace-summary">
    <article>城市 / 天数 / 人数 / 预算</article>
  </div>
  <div class="workspace-actions">重新生成 / 保存 / 历史</div>
</header>
```

让当前行程上下文在第一屏可扫。

- [ ] **Step 2: 重写中间地图区文案和状态语义**

把：
- “路线预览”
- “地图点位”
- “当前景点缺少可解析坐标”
这些状态文案，改成更统一的工作台表达：

```js
return '城市路线主舞台已就绪，建议结合实时交通二次确认。'
return '当前行程暂无可投影点位。'
return '已根据推荐景点生成路线草图。'
```

- [ ] **Step 3: 强化 AI 理解区与情报模块层级**

在 `App.vue` 中调整结果区顺序：
1. 全局概览
2. AI 理解与规划策略
3. 路线主舞台
4. 时间线 / 景点 / 预算 / 住吃 / 历史

并给每个模块加入更明确的中文标题：
- `AI 规划策略`
- `路线总览`
- `景点节点`
- `预算情报`

- [ ] **Step 4: 优化空状态与未生成状态**

把未生成时的提示从普通占位改成工作台空状态：

```vue
<div class="empty-state-content">
  <p class="eyebrow">Travel Command Center</p>
  <strong>先配置你的城市任务</strong>
  <span>输入城市、预算、偏好与补充说明，AI 会基于真实候选地点生成路线与情报面板。</span>
</div>
```

- [ ] **Step 5: 运行结构测试和构建**

Run:
```bash
cd frontend && npm run test:plan-display && npm run build
```

Expected: 两个命令都成功。

- [ ] **Step 6: 提交这一阶段**

```bash
git add frontend/src/App.vue frontend/src/styles.css
git commit -m "feat: upgrade map stage and AI intelligence panels"
```

---

### Task 4: 收口响应式与整体验证

**Files:**
- Modify: `frontend/src/styles.css`
- Verify: `frontend/tests/mapConfig.structure.test.mjs`
- Verify: `frontend/tests/planDisplay.structure.test.mjs`

- [ ] **Step 1: 调整桌面优先的响应式规则**

在 `styles.css` 中重写媒体查询：

```css
@media (max-width: 1280px) {
  .workspace-grid {
    grid-template-columns: 320px minmax(0, 1fr);
  }

  .intel-panel {
    grid-column: 1 / -1;
  }
}

@media (max-width: 900px) {
  .workspace-grid,
  .plan-stat-row,
  .source-metric-grid,
  .module-tabs,
  .module-columns,
  .plan-support-grid {
    grid-template-columns: 1fr;
  }
}
```

保证：
- 桌面端三栏完整
- 中尺寸降为两层
- 小屏不炸布局

- [ ] **Step 2: 运行地图结构测试**

Run:
```bash
cd frontend && npm run test:map-config
```

Expected: PASS，输出 `frontend map config env names are supported`。

- [ ] **Step 3: 运行完整前端验证**

Run:
```bash
cd frontend && npm run test:plan-display && npm run test:map-config && npm run build
```

Expected:
- `plan display structure is compact`
- `frontend map config env names are supported`
- `vite build` 成功

- [ ] **Step 4: 目测检查关键页面状态**

Run:
```bash
cd frontend && npm run dev
```

人工确认：
- 未登录页是否有未来旅行入口气质
- 已登录未生成状态是否像工作台空面板
- 生成后地图是否成为视觉中心
- AI 理解、时间线、景点卡、预算区是否层级清晰
- 小窗口下是否仍能正常排版

- [ ] **Step 5: 提交最终前端改版**

```bash
git add frontend/src/App.vue frontend/src/styles.css frontend/tests/planDisplay.structure.test.mjs
git commit -m "feat: redesign frontend as AI travel map command center"
```

---

## Self-Review

- 规格覆盖检查：
  - 顶部摘要、左配置、中地图、右情报：Task 1 + Task 3
  - 浅色未来地图指挥台视觉系统：Task 2
  - 地图主舞台强化、AI 情报化表达：Task 3
  - 桌面端优先响应式与验证：Task 4
- 占位符检查：无 TBD / TODO / “类似上一步” 之类描述
- 类型/命名一致性检查：统一使用 `workspace-header / mission-panel / map-stage / intel-panel` 与 `路线总览 / 景点节点 / 预算情报 / 历史档案`

Plan complete and saved to `docs/superpowers/plans/2026-06-10-frontend-map-command-center.md`. Two execution options:

1. Subagent-Driven (recommended) - I dispatch a fresh subagent per task, review between tasks, fast iteration

2. Inline Execution - Execute tasks in this session using executing-plans, batch execution with checkpoints

Which approach?