<template>
  <main v-if="!isLoggedIn" class="login-page">
    <section class="login-panel">
      <div>
        <span class="eyebrow">Travel Admin</span>
        <h1>旅游助手后台管理系统</h1>
        <p>管理员独立入口，连接本地后端 API 服务。</p>
      </div>

      <form class="login-form" @submit.prevent="login">
        <label>
          账号
          <input v-model.trim="loginForm.username" autocomplete="username" required type="text" />
        </label>
        <label>
          密码
          <input v-model="loginForm.password" autocomplete="current-password" required type="password" />
        </label>
        <button class="primary-button" :disabled="loginLoading" type="submit">
          {{ loginLoading ? '登录中...' : '登录后台' }}
        </button>
        <p v-if="loginMessage" class="message error">{{ loginMessage }}</p>
      </form>
    </section>
  </main>

  <main v-else class="admin-shell">
    <aside class="sidebar">
      <div class="brand">
        <strong>旅游后台</strong>
        <span>Admin Console</span>
      </div>
      <nav class="side-nav" aria-label="后台菜单">
        <button
          v-for="item in menuItems"
          :key="item.key"
          :class="{ active: activeMenu === item.key }"
          type="button"
          @click="switchMenu(item.key)"
        >
          <span class="nav-icon">{{ item.icon }}</span>
          {{ item.label }}
        </button>
      </nav>
    </aside>

    <section class="workspace">
      <header class="topbar">
        <div>
          <span class="crumb">后台管理 / {{ currentMenuLabel }}</span>
          <h1>{{ currentMenuLabel }}</h1>
        </div>
        <div class="session">
          <span>{{ adminUser || '系统管理员' }}</span>
          <button class="ghost-button" type="button" @click="logout">退出</button>
        </div>
      </header>

      <section v-if="activeMenu === 'dashboard'" class="page-content">
        <div class="metric-grid">
          <article class="metric-card">
            <span>用户数量</span>
            <strong>{{ users.length }}</strong>
          </article>
          <article class="metric-card">
            <span>API 方案</span>
            <strong>{{ apiConfigs.length }}</strong>
          </article>
          <article class="metric-card">
            <span>调用能力</span>
            <strong>{{ endpointCount }}</strong>
          </article>
        </div>
        <article class="panel">
          <div class="panel-heading">
            <div>
              <h2>工作台</h2>
              <p>快速查看本地后台服务状态和待配置模块。</p>
            </div>
            <button class="ghost-button" :disabled="loading" type="button" @click="refreshCurrentPage">刷新</button>
          </div>
          <div class="status-list">
            <p><strong>API_BASE</strong><span>{{ API_BASE }}</span></p>
            <p><strong>后端服务</strong><span>{{ loading ? '检查中' : '按页面请求结果显示' }}</span></p>
            <p><strong>登录态</strong><span>后台专用 localStorage key，与用户端分离</span></p>
          </div>
        </article>
      </section>

      <section v-else-if="activeMenu === 'api'" class="page-content api-console-page api-simple-page">
        <div class="api-simple-head">
          <div>
            <span class="eyebrow">API Center</span>
            <h2>统一 API 管理</h2>
            <p>按业务模块接入不同服务商，密钥由后台统一保存和使用。</p>
          </div>
          <div class="api-module-nav" aria-label="按类型查看">
            <button
              v-for="card in capabilitySummaries"
              :key="card.key"
              :class="{ active: selectedApiCapability === card.key }"
              type="button"
              @click="selectApiCapability(card.key)"
            >
              <strong>{{ card.title }}</strong>
              <span>{{ card.summary?.displayName || '未接入' }}</span>
            </button>
          </div>
          <div class="api-console-stats" aria-label="API 接入状态">
            <span><strong>{{ apiConfigs.length }}</strong> 已接入</span>
            <span><strong>{{ readyApiProviderCount }}</strong> 可检查</span>
            <span><strong>{{ selectedCapabilityConfigs.length }}</strong> 当前类型</span>
          </div>
        </div>

        <div class="api-simple-layout">
          <form class="panel form-panel api-access-panel" @submit.prevent="saveApiPresetConfig">
            <div class="panel-heading">
              <div>
                <span class="eyebrow">Connect</span>
                <h2>接入 API</h2>
                <p>{{ selectedCapabilityCard.title }} · {{ selectedApiProviderLabel }}</p>
              </div>
              <button class="ghost-button" type="button" @click="resetApiPresetForm">恢复默认</button>
            </div>

            <label class="wide">
              服务商
              <select v-model="selectedApiProvider" @change="selectApiProvider(selectedApiProvider)">
                <option v-for="preset in selectedProviderOptions" :key="preset.value" :value="preset.value">
                  {{ preset.label }}
                </option>
              </select>
            </label>

            <div v-if="selectedProviderConfig" class="provider-current-state">
              <strong>{{ apiConfigUsageState(selectedProviderConfig).label }}</strong>
              <span>{{ apiConfigUsageState(selectedProviderConfig).reason }}</span>
            </div>

            <div class="form-grid">
              <label>
                配置名称
                <input v-model.trim="apiPresetForm.displayName" required type="text" />
              </label>
              <label>
                API Key
                <input v-model="apiPresetForm.apiKey" autocomplete="off" :placeholder="apiKeyPlaceholder" type="password" />
                <small v-if="selectedProviderConfig" class="saved-api-key-hint">
                  已保存 {{ savedKeyText(selectedProviderConfig) }}，留空不会覆盖原密钥。
                </small>
              </label>
              <label v-if="selectedApiCapability === 'llm'">
                Base URL
                <input v-model.trim="apiPresetForm.baseUrl" required type="url" />
              </label>
              <label v-if="selectedApiCapability === 'llm'">
                模型名
                <input v-model.trim="apiPresetForm.model" required type="text" />
              </label>
              <label class="wide feature-checks simple-feature-checks">
                可用能力
                <span v-for="item in selectedProviderPreset?.endpoints || []" :key="featureKey(item)">
                  <input v-model="apiPresetForm.enabledFeatures" :value="featureKey(item)" type="checkbox" />
                  {{ item.label || featureLabel(item) }}
                </span>
                <span v-if="!(selectedProviderPreset?.endpoints || []).length">该服务商暂未内置标准模板，请先选择已适配的服务商。</span>
              </label>
              <label class="wide inline-check">
                <input v-model="apiPresetForm.enabled" type="checkbox" />
                设为当前类型默认使用
              </label>
            </div>
            <div class="form-actions">
              <button class="primary-button" :disabled="loading" type="submit">保存配置</button>
              <button class="ghost-button" :disabled="loading" type="button" @click="saveAndTestApiPresetConfig">
                检查连接
              </button>
            </div>
          </form>

          <article class="panel api-owned-panel">
            <div class="panel-heading">
              <div>
                <span class="eyebrow">Connected</span>
                <h2>我已有的 API</h2>
                <p>已保存的服务商和密钥状态，不会在页面明文显示。</p>
              </div>
              <button class="ghost-button" :disabled="loading" type="button" @click="loadApiConfigs">刷新</button>
            </div>
            <AdminMessage :message="pageMessage" />
            <div class="api-owned-list">
              <section v-for="group in groupedApiConfigs" :key="group.key" class="api-owned-group">
                <div class="api-owned-group-head">
                  <div>
                    <strong>{{ group.title }}</strong>
                    <span>{{ group.configs.length }} 个配置</span>
                  </div>
                  <button class="table-button" type="button" @click="selectApiCapability(group.key)">接入此类型</button>
                </div>
                <article
                  v-for="config in group.configs"
                  :key="config.id"
                  class="api-owned-card"
                  :class="{ selected: selectedApiConfigId === config.id }"
                >
                  <div class="api-owned-topline">
                    <div>
                      <strong>{{ config.displayName || config.provider }}</strong>
                      <span>{{ abilityLabel(config.abilityType) }} · {{ providerName(config) }}</span>
                    </div>
                    <span :class="['status-pill', apiConfigUsageState(config).level]">
                      {{ apiConfigUsageState(config).label }}
                    </span>
                  </div>
                  <div class="api-owned-meta">
                    <span>{{ savedKeyText(config) }}</span>
                    <span>已选 {{ abilityUsageText(config) }} 项能力</span>
                    <span>{{ config.enabled ? '默认使用' : '备用' }}</span>
                  </div>
                  <p>{{ apiConfigUsageState(config).reason }}</p>
                  <div class="row-actions">
                    <button class="table-button" type="button" @click="selectApiConfig(config)">编辑</button>
                    <button class="table-button" type="button" @click="testApiConfig(config)">检查连接</button>
                    <button class="table-button" type="button" @click="enableApiConfig(config)">设为默认</button>
                    <button class="table-button danger" type="button" @click="deleteApiConfig(config)">删除</button>
                  </div>
                </article>
                <div v-if="group.configs.length === 0" class="empty-state small">这个类型还没有接入 API</div>
              </section>
              <div v-if="loading" class="empty-state">加载中...</div>
            </div>
          </article>
        </div>
      </section>

      <section v-else-if="activeMenu === 'ticketPrices'" class="page-content">
        <article class="panel">
          <div class="panel-heading">
            <div>
              <h2>景点票价审核</h2>
              <p>高德景点只作为候选线索，审核通过后才会写入正式门票状态。</p>
            </div>
            <button class="ghost-button" :disabled="loading" type="button" @click="loadScenicTicketPriceCandidates">刷新</button>
          </div>

          <form class="filter-bar" @submit.prevent="loadScenicTicketPriceCandidates">
            <label>
              审核状态
              <select v-model="ticketCandidateFilters.reviewStatus">
                <option value="PENDING">待审核</option>
                <option value="APPROVED">已通过</option>
                <option value="REJECTED">已拒绝</option>
              </select>
            </label>
            <label>
              城市
              <input v-model.trim="ticketCandidateFilters.city" placeholder="如：成都" type="text" />
            </label>
            <label>
              景点关键词
              <input v-model.trim="ticketCandidateFilters.keyword" placeholder="如：武侯祠" type="search" />
            </label>
            <div class="filter-actions">
              <button class="primary-button" :disabled="loading" type="submit">筛选</button>
              <button class="ghost-button" :disabled="loading" type="button" @click="resetTicketDecisionForm">重置表单</button>
            </div>
          </form>

          <AdminMessage :message="pageMessage" />

          <div class="api-simple-layout">
            <div class="table-wrap">
              <table class="admin-table">
                <thead>
                  <tr>
                    <th>景点</th>
                    <th>城市</th>
                    <th>候选价</th>
                    <th>评分</th>
                    <th>状态</th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="item in scenicTicketCandidates"
                    :key="item.id"
                    :class="{ selected: String(selectedTicketCandidateId) === String(item.id) }"
                    @click="selectedTicketCandidateId = item.id"
                  >
                    <td>
                      <strong>{{ item.spotName }}</strong>
                      <span class="muted-line">{{ item.amapType || '景点候选' }}</span>
                    </td>
                    <td>{{ item.city || '-' }}</td>
                    <td>{{ item.candidatePrice ? `${item.candidatePrice} 元` : '待确认' }}</td>
                    <td>{{ item.eligibilityScore }}/{{ item.confidenceScore }}</td>
                    <td><span class="status-pill setup">{{ item.reviewStatus }}</span></td>
                  </tr>
                </tbody>
              </table>
              <div v-if="!loading && scenicTicketCandidates.length === 0" class="empty-state">暂无票价候选</div>
            </div>

            <article class="panel" v-if="selectedTicketCandidate">
              <div class="panel-heading compact">
                <div>
                  <h2>{{ selectedTicketCandidate.spotName }}</h2>
                  <p>{{ selectedTicketCandidate.city }} · {{ selectedTicketCandidate.address || '地址待确认' }}</p>
                </div>
                <span class="status-pill setup">{{ selectedTicketCandidate.reviewStatus }}</span>
              </div>

              <div class="status-list">
                <p><strong>高德类型</strong><span>{{ selectedTicketCandidate.amapType || '-' }}</span></p>
                <p><strong>候选价格</strong><span>{{ selectedTicketCandidate.candidatePrice ? `${selectedTicketCandidate.candidatePrice} 元` : '待确认' }}</span></p>
                <p><strong>候选说明</strong><span>{{ selectedTicketCandidate.rawSourceText || '-' }}</span></p>
                <p><strong>本地景点</strong><span>{{ selectedTicketCandidate.scenicSpotId || '未匹配' }}</span></p>
              </div>

              <div class="form-grid">
                <label>
                  审核票价
                  <input v-model="ticketDecisionForm.approvedPrice" min="0" type="number" />
                </label>
                <label class="inline-check">
                  <input v-model="ticketDecisionForm.free" type="checkbox" />
                  直接标记为免费开放
                </label>
                <label class="wide">
                  审核备注
                  <textarea v-model="ticketDecisionForm.note" rows="3"></textarea>
                </label>
              </div>
              <div class="row-actions">
                <button class="primary-button" :disabled="loading" type="button" @click="approveTicketCandidate">审核通过</button>
                <button class="table-button danger" :disabled="loading" type="button" @click="rejectTicketCandidate">拒绝候选</button>
              </div>

              <div class="form-grid">
                <label>
                  手工状态
                  <select v-model="ticketDecisionForm.manualStatus">
                    <option value="APPROVED_PAID">确认付费</option>
                    <option value="APPROVED_FREE">免费开放</option>
                    <option value="UNKNOWN">待确认</option>
                  </select>
                </label>
                <label>
                  手工票价
                  <input v-model="ticketDecisionForm.manualPrice" min="0" type="number" />
                </label>
                <label class="wide">
                  手工备注
                  <textarea v-model="ticketDecisionForm.manualNote" rows="3"></textarea>
                </label>
              </div>
              <div class="row-actions">
                <button class="ghost-button" :disabled="loading" type="button" @click="applyManualTicketPrice">手工回写正式票价</button>
              </div>
            </article>
          </div>
        </article>
      </section>

      <section v-else-if="activeMenu === 'users'" class="page-content">
        <article class="panel">
          <div class="panel-heading">
            <div>
              <h2>用户列表</h2>
              <p>查看用户账号、启停状态，并打开该用户保存的历史行程。</p>
            </div>
            <button class="ghost-button" :disabled="loading" type="button" @click="loadUsers">刷新</button>
          </div>
          <AdminMessage :message="pageMessage" />
          <div class="table-wrap">
            <table class="admin-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>账号</th>
                  <th>昵称</th>
                  <th>状态</th>
                  <th>创建时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="user in users" :key="user.id">
                  <td>{{ user.id }}</td>
                  <td>{{ user.username }}</td>
                  <td>{{ user.displayName || '-' }}</td>
                  <td>
                    <span class="status-pill" :class="user.enabled ? 'enabled' : 'disabled'">
                      {{ user.enabled ? '启用' : '停用' }}
                    </span>
                  </td>
                  <td>{{ formatDateTime(user.createdAt) }}</td>
                  <td class="row-actions">
                    <button class="table-button" type="button" @click="loadUserPlans(user)">查看行程</button>
                    <button class="table-button" type="button" @click="toggleUserStatus(user)">
                      {{ user.enabled ? '停用' : '启用' }}
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
            <div v-if="!loading && users.length === 0" class="empty-state">暂无用户</div>
            <div v-if="loading" class="empty-state">加载中...</div>
          </div>
        </article>

        <article v-if="selectedUser" class="panel">
          <div class="panel-heading compact">
            <div>
              <h2>{{ selectedUser.displayName || selectedUser.username }} 的行程</h2>
              <p>共 {{ userPlans.length }} 条保存记录</p>
            </div>
            <button class="ghost-button" :disabled="loading" type="button" @click="loadUserPlans(selectedUser)">刷新</button>
          </div>
          <div class="table-wrap">
            <table class="admin-table">
              <thead>
                <tr>
                  <th>标题</th>
                  <th>城市</th>
                  <th>天数</th>
                  <th>收藏</th>
                  <th>更新时间</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="plan in userPlans" :key="plan.id">
                  <td>{{ plan.title }}</td>
                  <td>{{ plan.city }}</td>
                  <td>{{ plan.days }}</td>
                  <td>{{ plan.favorite ? '是' : '否' }}</td>
                  <td>{{ formatDateTime(plan.updatedAt || plan.createdAt) }}</td>
                </tr>
              </tbody>
            </table>
            <div v-if="!loading && userPlans.length === 0" class="empty-state">该用户暂无保存行程</div>
          </div>
        </article>
      </section>

      <section v-else-if="activeMenu === 'audit'" class="page-content">
        <article class="panel">
          <div class="panel-heading">
            <div>
              <h2>操作日志</h2>
              <p>查看后台关键操作记录，可按关键词、操作类型和目标类型筛选。</p>
            </div>
            <button class="ghost-button" :disabled="loading" type="button" @click="loadAuditLogs">刷新</button>
          </div>

          <form class="filter-bar" @submit.prevent="searchAuditLogs">
            <label>
              关键词
              <input v-model.trim="auditFilters.keyword" placeholder="摘要、描述或目标 ID" type="search" />
            </label>
            <label>
              操作
              <input v-model.trim="auditFilters.action" placeholder="CREATE / UPDATE / DELETE" type="text" />
            </label>
            <label>
              目标类型
              <input v-model.trim="auditFilters.targetType" placeholder="user / travel-plan" type="text" />
            </label>
            <div class="filter-actions">
              <button class="primary-button" :disabled="loading" type="submit">筛选</button>
              <button class="ghost-button" :disabled="loading" type="button" @click="resetAuditFilters">重置</button>
            </div>
          </form>

          <AdminMessage :message="pageMessage" />
          <div class="table-wrap">
            <table class="admin-table audit-table">
              <thead>
                <tr>
                  <th>操作</th>
                  <th>目标</th>
                  <th>操作者</th>
                  <th>时间</th>
                  <th>摘要</th>
                  <th>描述</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="log in auditLogs" :key="log.id || `${log.action}-${log.targetType}-${log.targetId}-${log.createdAt}`">
                  <td>{{ log.action || '-' }}</td>
                  <td>
                    <strong>{{ log.targetType || '-' }}</strong>
                    <span class="muted-line">{{ log.targetId || '-' }}</span>
                  </td>
                  <td>{{ log.operatorRole || log.operatorUsername || log.operatorId || '-' }}</td>
                  <td>{{ formatDateTime(log.createdAt) }}</td>
                  <td class="summary-cell">{{ log.summary || '-' }}</td>
                  <td class="summary-cell">{{ log.description || '-' }}</td>
                </tr>
              </tbody>
            </table>
            <div v-if="!loading && auditLogs.length === 0" class="empty-state">暂无操作日志</div>
            <div v-if="loading" class="empty-state">加载中...</div>
          </div>

          <div class="pager-row">
            <span>第 {{ auditPage.page }} 页 · 共 {{ auditTotal }} 条</span>
            <div class="row-actions">
              <button class="ghost-button" :disabled="loading || auditPage.page <= 1" type="button" @click="changeAuditPage(auditPage.page - 1)">上一页</button>
              <button class="ghost-button" :disabled="loading || !hasNextAuditPage" type="button" @click="changeAuditPage(auditPage.page + 1)">下一页</button>
            </div>
          </div>
        </article>
      </section>

    </section>
  </main>
</template>

<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  ADMIN_TOKEN_KEY,
  ADMIN_USER_KEY,
  API_BASE,
  apiAbilityOptions,
  apiCapabilityCards,
  apiProviderPresets,
  buildApiConfigDraft,
  buildApiEndpointDrafts,
  createAdminClient,
  defaultApiTestVariables,
  findReusableApiEndpoint,
  findStalePresetEndpoints,
  formatApiConfigTestResult,
  getApiConfigTestIssue,
  getApiConfigUsageState,
  getApiPresetSaveIssue,
  hydrateApiPresetFormFromConfig,
  normalizeApiAbilityForUi,
  summarizeApiConfig,
} from './services/adminApi'

const menuItems = [
  { key: 'dashboard', label: '工作台', icon: '▦' },
  { key: 'api', label: 'API 管理', icon: '⌘' },
  { key: 'ticketPrices', label: '票价审核', icon: '¥' },
  { key: 'users', label: '用户管理', icon: '◎' },
  { key: 'audit', label: '操作日志', icon: '□' }
]

const adminToken = ref(localStorage.getItem(ADMIN_TOKEN_KEY) || '')
const adminUser = ref(normalizeAdminName(localStorage.getItem(ADMIN_USER_KEY)))
const activeMenu = ref('dashboard')
const apiConfigs = ref([])
const users = ref([])
const selectedUser = ref(null)
const userPlans = ref([])
const auditLogs = ref([])
const auditTotal = ref(0)
const scenicTicketCandidates = ref([])
const selectedTicketCandidateId = ref('')
const loading = ref(false)
const loginLoading = ref(false)
const loginMessage = ref('')
const pageMessage = ref('')
const selectedApiConfigId = ref('')
const selectedApiCapability = ref('amap-web-service')
const selectedApiProvider = ref('amap')

const loginForm = reactive({
  username: 'admin',
  password: ''
})
const apiPresetForm = reactive({
  displayName: '',
  apiKey: '',
  enabled: true,
  priority: 10,
  defaultCity: '成都',
  cityCodeStrategy: 'city',
  baseUrl: '',
  model: '',
  temperature: 0.7,
  maxTokens: 700,
  testAddress: '宽窄巷子',
  testOrigin: '104.060000,30.670000',
  testDestination: '104.050000,30.650000',
  testCity: '成都',
  testCityCode: '510100',
  testKeyword: '宽窄巷子',
  testPrompt: '请生成一个成都两日游建议。',
  enabledFeatures: ['geocode', 'route', 'poi-search', 'weather-live']
})
const auditFilters = reactive({
  keyword: '',
  action: '',
  targetType: ''
})
const ticketCandidateFilters = reactive({
  reviewStatus: 'PENDING',
  city: '',
  keyword: ''
})
const ticketDecisionForm = reactive({
  approvedPrice: '',
  free: false,
  note: '',
  manualStatus: 'APPROVED_PAID',
  manualPrice: '',
  manualNote: ''
})
const auditPage = reactive({
  page: 1,
  size: 20
})

const isLoggedIn = computed(() => Boolean(adminToken.value))
const currentMenuLabel = computed(() => menuItems.find((item) => item.key === activeMenu.value)?.label || '')
const endpointCount = computed(() => apiConfigs.value.reduce((sum, config) => sum + (config.endpoints?.length || 0), 0))
const readyApiProviderCount = computed(() => apiConfigs.value.filter((config) => getApiConfigUsageState(config).canTest).length)
const selectedCapabilityCard = computed(
  () => apiCapabilityCards.find((item) => item.key === selectedApiCapability.value) || apiCapabilityCards[0]
)
const selectedProviderOptions = computed(() => apiProviderPresets[selectedApiCapability.value] || [])
const selectedProviderPreset = computed(
  () => selectedProviderOptions.value.find((item) => item.value === selectedApiProvider.value) || selectedProviderOptions.value[0]
)
const selectedApiProviderLabel = computed(() => selectedProviderPreset.value?.label || selectedApiProvider.value || 'API 厂商')
const selectedCapabilityConfigs = computed(() =>
  apiConfigs.value.filter((config) => isConfigInCapability(config, selectedApiCapability.value))
)
const selectedProviderConfig = computed(() =>
  findReusableApiConfigForUi(apiConfigs.value, selectedApiCapability.value, selectedApiProvider.value, selectedApiConfigId.value)
)
const apiKeyPlaceholder = computed(() => {
  const endpoints = selectedProviderPreset.value?.endpoints || []
  if (endpoints.length && endpoints.every((endpoint) => endpoint.authType === 'none')) {
    return '该厂商不需要 API Key'
  }
  if (selectedProviderConfig.value?.endpoints?.some((endpoint) => endpoint.maskedApiKey)) {
    return '已保存 Key，留空表示不更换'
  }
  return '粘贴服务商后台生成的 API Key'
})
const capabilitySummaries = computed(() =>
  apiCapabilityCards.map((card) => {
    const enabledConfig = apiConfigs.value.find((config) => isConfigInCapability(config, card.key) && config.enabled)
    const configs = apiConfigs.value.filter((config) => isConfigInCapability(config, card.key))
    return {
      ...card,
      configCount: configs.length,
      readyCount: configs.filter((config) => getApiConfigUsageState(config).canTest).length,
      summary: enabledConfig ? summarizeApiConfig(enabledConfig) : null
    }
  })
)
const groupedApiConfigs = computed(() =>
  apiCapabilityCards.map((card) => ({
    key: card.key,
    title: card.title,
    configs: apiConfigs.value.filter((config) => isConfigInCapability(config, card.key))
  }))
)
const hasNextAuditPage = computed(() => auditPage.page * auditPage.size < auditTotal.value)
const selectedTicketCandidate = computed(() =>
  scenicTicketCandidates.value.find((item) => String(item.id) === String(selectedTicketCandidateId.value)) || null
)

const adminClient = createAdminClient(
  () => adminToken.value,
  () => logout()
)

onMounted(async () => {
  resetApiPresetForm()
  if (isLoggedIn.value) {
    await refreshCurrentPage()
  }
})

async function login() {
  loginLoading.value = true
  loginMessage.value = ''
  try {
    const data = await adminClient.login(loginForm)
    adminToken.value = data.token
    adminUser.value = normalizeAdminName(data.displayName || data.username)
    localStorage.setItem(ADMIN_TOKEN_KEY, adminToken.value)
    localStorage.setItem(ADMIN_USER_KEY, adminUser.value)
    loginForm.password = ''
    await refreshCurrentPage()
  } catch (err) {
    loginMessage.value = err.message || '登录失败，请检查账号密码。'
  } finally {
    loginLoading.value = false
  }
}

function logout() {
  adminToken.value = ''
  adminUser.value = ''
  apiConfigs.value = []
  users.value = []
  selectedUser.value = null
  userPlans.value = []
  auditLogs.value = []
  auditTotal.value = 0
  scenicTicketCandidates.value = []
  selectedTicketCandidateId.value = ''
  pageMessage.value = ''
  localStorage.removeItem(ADMIN_TOKEN_KEY)
  localStorage.removeItem(ADMIN_USER_KEY)
}

function normalizeAdminName(value) {
  const name = (value || '').trim()
  if (!name || /[çÃå¤æ]/.test(name)) {
    return '系统管理员'
  }
  return name
}

async function switchMenu(key) {
  activeMenu.value = key
  pageMessage.value = ''
  await refreshCurrentPage()
}

async function refreshCurrentPage() {
  if (activeMenu.value === 'api') {
    await loadApiConfigs()
  } else if (activeMenu.value === 'ticketPrices') {
    await loadScenicTicketPriceCandidates()
  } else if (activeMenu.value === 'users') {
    await loadUsers()
  } else if (activeMenu.value === 'audit') {
    await loadAuditLogs()
  }
}

async function loadApiConfigs() {
  await runWithLoading(async () => {
    apiConfigs.value = await adminClient.listApiConfigs()
    const selectedStillExists = apiConfigs.value.some((config) => config.id === selectedApiConfigId.value)
    if (!selectedStillExists) {
      const enabledConfig = apiConfigs.value.find((config) => config.enabled)
      const firstConfig = apiConfigs.value[0]
      const nextConfig = enabledConfig || firstConfig
      if (nextConfig) {
        selectedApiCapability.value = normalizeApiAbilityForUi(nextConfig.abilityType || selectedApiCapability.value)
        selectedApiProvider.value = nextConfig.provider || selectedApiProvider.value
        selectedApiConfigId.value = nextConfig.id
        hydrateApiPresetForm(nextConfig)
      }
    }
  }, 'API 配置加载失败。')
}

async function saveApiPresetConfig() {
  await saveApiPresetConfigInternal(false)
}

async function saveAndTestApiPresetConfig() {
  await saveApiPresetConfigInternal(true)
}

async function saveApiPresetConfigInternal(testAfterSave) {
  const preset = selectedProviderPreset.value
  if (!preset) {
    pageMessage.value = '请先选择一个 API 厂商。'
    return
  }
  await runWithLoading(async () => {
    const existingConfig = findReusableApiConfigForUi(
      apiConfigs.value,
      selectedApiCapability.value,
      preset.value,
      selectedApiConfigId.value
    )
    const saveIssue = getApiPresetSaveIssue(preset, apiPresetForm, existingConfig, testAfterSave)
    if (saveIssue) {
      pageMessage.value = saveIssue
      return
    }
    const configPayload = buildApiConfigDraft(selectedApiCapability.value, preset, apiPresetForm)
    const saved = await adminClient.saveApiConfig(existingConfig?.id || null, configPayload)
    selectedApiConfigId.value = saved?.id || selectedApiConfigId.value
    const endpoints = buildApiEndpointDrafts(selectedApiCapability.value, preset, apiPresetForm)
    const savedEndpointIds = []
    for (const endpoint of endpoints) {
      const existingEndpoint = findReusableApiEndpoint(existingConfig, endpoint.endpointType)
      const savedEndpoint = await adminClient.saveApiEndpoint(saved.id, existingEndpoint?.id || null, endpoint)
      if (savedEndpoint?.id) {
        savedEndpointIds.push(savedEndpoint.id)
      }
    }
    for (const staleEndpoint of findStalePresetEndpoints(existingConfig, endpoints, savedEndpointIds)) {
      await adminClient.saveApiEndpoint(saved.id, staleEndpoint.id, {
        endpointType: staleEndpoint.endpointType,
        url: staleEndpoint.url,
        method: staleEndpoint.method,
        authType: staleEndpoint.authType,
        apiKey: '',
        keyParamName: staleEndpoint.keyParamName,
        requestTemplate: staleEndpoint.requestTemplate,
        responseMapping: staleEndpoint.responseMapping,
        enabled: false
      })
    }
    apiConfigs.value = await adminClient.listApiConfigs()
    const current = apiConfigs.value.find((config) => config.id === saved.id)
    if (current) {
      selectedApiConfigId.value = current.id
      hydrateApiPresetForm(current)
    }
    if (testAfterSave) {
      const result = await adminClient.testApiConfig(saved.id, defaultApiTestVariables(selectedApiCapability.value, apiPresetForm))
      pageMessage.value = `${configPayload.displayName} 已保存。${formatApiConfigTestResult(result)}`
    } else {
      pageMessage.value = `${configPayload.displayName} 配置已保存。`
    }
  }, 'API 预设保存失败，请检查 Key、Base URL 和启用能力。')
}

function selectApiCapability(key) {
  selectedApiCapability.value = key
  const presets = apiProviderPresets[key] || []
  const enabledConfig = apiConfigs.value.find((config) => isConfigInCapability(config, key) && config.enabled)
  const firstConfig = apiConfigs.value.find((config) => isConfigInCapability(config, key))
  const selectedConfig = enabledConfig || firstConfig || null
  selectedApiProvider.value = selectedConfig?.provider || presets[0]?.value || 'custom'
  selectedApiConfigId.value = selectedConfig?.id || ''
  if (selectedConfig) {
    hydrateApiPresetForm(selectedConfig)
  } else {
    resetApiPresetForm()
  }
}

function selectApiProvider(value) {
  selectedApiProvider.value = value
  const existingConfig = findReusableApiConfigForUi(apiConfigs.value, selectedApiCapability.value, value)
  selectedApiConfigId.value = existingConfig?.id || ''
  if (existingConfig) {
    hydrateApiPresetForm(existingConfig)
  } else {
    resetApiPresetForm()
  }
}

function selectApiConfig(config) {
  selectedApiConfigId.value = config.id
  selectedApiCapability.value = normalizeApiAbilityForUi(config.abilityType || selectedApiCapability.value)
  selectedApiProvider.value = config.provider || selectedApiProvider.value
  hydrateApiPresetForm(config)
  pageMessage.value = `已载入“${config.displayName || config.provider}”，可填写或更换 API Key 后保存配置。`
}

function configureProviderRow(row) {
  selectedApiProvider.value = row.preset.value
  if (row.config) {
    selectApiConfig(row.config)
    return
  }
  selectedApiConfigId.value = ''
  resetApiPresetForm()
  pageMessage.value = `正在配置“${row.preset.label}”。填写 API Key 后保存配置。`
}

async function enableApiConfig(config) {
  await runWithLoading(async () => {
    await adminClient.enableApiConfig(config.id)
    selectedApiConfigId.value = config.id
    pageMessage.value = 'API 方案已启用，同能力下其他方案会由后端处理。'
    apiConfigs.value = await adminClient.listApiConfigs()
  }, '启用失败。')
}

async function deleteApiConfig(config) {
  if (!window.confirm(`确认删除 API 方案“${config.displayName || config.provider}”吗？`)) return
  await runWithLoading(async () => {
    await adminClient.deleteApiConfig(config.id)
    pageMessage.value = 'API 方案已删除。'
    if (selectedApiConfigId.value === config.id) selectedApiConfigId.value = ''
    apiConfigs.value = await adminClient.listApiConfigs()
  }, 'API 方案删除失败。')
}

function resetApiPresetForm() {
  const preset = selectedProviderPreset.value || {}
  apiPresetForm.displayName = preset.defaultDisplayName || preset.label || ''
  apiPresetForm.apiKey = ''
  apiPresetForm.enabled = true
  apiPresetForm.priority = 10
  apiPresetForm.defaultCity = '成都'
  apiPresetForm.cityCodeStrategy = 'city'
  apiPresetForm.baseUrl = preset.defaultBaseUrl || ''
  apiPresetForm.model = preset.defaultModel || ''
  apiPresetForm.temperature = 0.7
  apiPresetForm.maxTokens = 700
  apiPresetForm.testAddress = '宽窄巷子'
  apiPresetForm.testOrigin = '104.060000,30.670000'
  apiPresetForm.testDestination = '104.050000,30.650000'
  apiPresetForm.testCity = '成都'
  apiPresetForm.testCityCode = '510100'
  apiPresetForm.testKeyword = '宽窄巷子'
  apiPresetForm.testPrompt = '请生成一个成都两日游建议。'
  apiPresetForm.enabledFeatures = (preset.endpoints || []).map((endpoint) => endpoint.featureKey)
}

function hydrateApiPresetForm(config) {
  const abilityType = normalizeApiAbilityForUi(config.abilityType || selectedApiCapability.value)
  const preset =
    (apiProviderPresets[abilityType] || []).find((item) => item.value === config.provider) ||
    selectedProviderPreset.value ||
    {}
  const hydrated = hydrateApiPresetFormFromConfig(config, preset, apiPresetForm)
  Object.assign(apiPresetForm, hydrated)
}

async function testApiConfig(config) {
  const issue = getApiConfigTestIssue(config)
  if (issue) {
    selectedApiConfigId.value = config.id
    selectedApiProvider.value = config.provider || selectedApiProvider.value
    hydrateApiPresetForm(config)
    pageMessage.value = issue
    return
  }
  await runWithLoading(async () => {
    const variables = defaultApiTestVariables(config.abilityType || selectedApiCapability.value, apiPresetForm)
    const result = await adminClient.testApiConfig(config.id, variables)
    selectedApiConfigId.value = config.id
    selectedApiProvider.value = config.provider || selectedApiProvider.value
    pageMessage.value = formatApiConfigTestResult(result)
  }, '连接检查失败。')
}

async function loadScenicTicketPriceCandidates() {
  await runWithLoading(async () => {
    scenicTicketCandidates.value = await adminClient.listScenicTicketPriceCandidates(ticketCandidateFilters)
    const current = scenicTicketCandidates.value.find((item) => String(item.id) === String(selectedTicketCandidateId.value))
    selectedTicketCandidateId.value = current?.id || scenicTicketCandidates.value[0]?.id || ''
  }, '票价候选加载失败。')
}

async function approveTicketCandidate() {
  if (!selectedTicketCandidate.value) return
  await runWithLoading(async () => {
    await adminClient.approveScenicTicketPriceCandidate(selectedTicketCandidate.value.id, {
      approvedPrice: ticketDecisionForm.free ? null : Number(ticketDecisionForm.approvedPrice || 0),
      free: Boolean(ticketDecisionForm.free),
      note: ticketDecisionForm.note
    })
    pageMessage.value = '票价候选已通过。'
    resetTicketDecisionForm()
    await loadScenicTicketPriceCandidates()
  }, '票价候选审核通过失败。')
}

async function rejectTicketCandidate() {
  if (!selectedTicketCandidate.value) return
  await runWithLoading(async () => {
    await adminClient.rejectScenicTicketPriceCandidate(selectedTicketCandidate.value.id, {
      note: ticketDecisionForm.note,
      free: false,
      approvedPrice: null
    })
    pageMessage.value = '票价候选已拒绝。'
    resetTicketDecisionForm()
    await loadScenicTicketPriceCandidates()
  }, '票价候选拒绝失败。')
}

async function applyManualTicketPrice() {
  if (!selectedTicketCandidate.value?.scenicSpotId) {
    pageMessage.value = '当前候选还没有匹配到本地景点，暂时不能手工回写。'
    return
  }
  await runWithLoading(async () => {
    await adminClient.updateScenicSpotTicketPrice(selectedTicketCandidate.value.scenicSpotId, {
      ticketPriceStatus: ticketDecisionForm.manualStatus,
      ticketPrice: Number(ticketDecisionForm.manualPrice || 0),
      note: ticketDecisionForm.manualNote
    })
    pageMessage.value = '已手工更新景点正式票价。'
    resetTicketDecisionForm()
    await loadScenicTicketPriceCandidates()
  }, '手工更新景点票价失败。')
}

function resetTicketDecisionForm() {
  ticketDecisionForm.approvedPrice = ''
  ticketDecisionForm.free = false
  ticketDecisionForm.note = ''
  ticketDecisionForm.manualStatus = 'APPROVED_PAID'
  ticketDecisionForm.manualPrice = ''
  ticketDecisionForm.manualNote = ''
}

async function loadUsers() {
  await runWithLoading(async () => {
    users.value = await adminClient.listUsers()
    if (selectedUser.value) {
      const current = users.value.find((user) => user.id === selectedUser.value.id)
      selectedUser.value = current || null
      if (!current) userPlans.value = []
    }
  }, '用户列表加载失败。')
}

async function toggleUserStatus(user) {
  await runWithLoading(async () => {
    const updated = await adminClient.updateUserStatus(user.id, !user.enabled)
    users.value = users.value.map((item) => (item.id === updated.id ? updated : item))
    if (selectedUser.value?.id === updated.id) {
      selectedUser.value = updated
    }
    pageMessage.value = `用户“${updated.displayName || updated.username}”已${updated.enabled ? '启用' : '停用'}。`
  }, '用户状态更新失败。')
}

async function loadUserPlans(user) {
  selectedUser.value = user
  await runWithLoading(async () => {
    userPlans.value = await adminClient.listUserTravelPlans(user.id)
  }, '用户行程加载失败。')
}

async function loadAuditLogs() {
  await runWithLoading(async () => {
    const result = await adminClient.listAuditLogs({
      ...auditFilters,
      page: auditPage.page,
      size: auditPage.size
    })
    const pageData = normalizePageResult(result)
    auditLogs.value = pageData.items
    auditTotal.value = pageData.total
    auditPage.page = pageData.page
    auditPage.size = pageData.size
  }, '操作日志加载失败。')
}

async function searchAuditLogs() {
  auditPage.page = 1
  await loadAuditLogs()
}

async function resetAuditFilters() {
  auditFilters.keyword = ''
  auditFilters.action = ''
  auditFilters.targetType = ''
  auditPage.page = 1
  await loadAuditLogs()
}

async function changeAuditPage(page) {
  auditPage.page = Math.max(1, page)
  await loadAuditLogs()
}

async function runWithLoading(action, fallbackMessage) {
  loading.value = true
  pageMessage.value = ''
  try {
    await action()
  } catch (err) {
    pageMessage.value = err.message || fallbackMessage
  } finally {
    loading.value = false
  }
}

function abilityLabel(value) {
  const abilityType = normalizeApiAbilityForUi(value)
  return apiAbilityOptions.find((item) => item.value === abilityType)?.label || value || '-'
}

function isConfigInCapability(config, capability) {
  return normalizeApiAbilityForUi(config?.abilityType) === capability
}

function findReusableApiConfigForUi(configs, capability, provider, preferredId = '') {
  const providerText = String(provider || '').trim().toLowerCase()
  const matches = configs.filter(
    (config) => isConfigInCapability(config, capability) && String(config.provider || '').trim().toLowerCase() === providerText
  )
  if (!matches.length) return null
  const preferredIdText = preferredId === null || preferredId === undefined ? '' : String(preferredId)
  return matches.find((config) => String(config.id) === preferredIdText) || matches.find((config) => config.enabled) || matches[0]
}

function apiConfigUsageState(config) {
  return getApiConfigUsageState(config)
}

function abilityUsageText(config) {
  const state = getApiConfigUsageState(config)
  return `${state.enabledEndpointCount}/${state.endpointCount}`
}

function savedKeyText(config) {
  const keys = (config?.endpoints || [])
    .map((endpoint) => endpoint.maskedApiKey)
    .filter(Boolean)
  if (!keys.length) {
    return '密钥 未配置'
  }
  return `密钥 ${keys[0]}`
}

function providerName(config) {
  const abilityType = normalizeApiAbilityForUi(config?.abilityType)
  const preset = (apiProviderPresets[abilityType] || []).find((item) => item.value === config?.provider)
  return preset?.label || config?.provider || '-'
}

function featureKey(item) {
  return item?.featureKey || item?.endpointType || item?.label || ''
}

function featureLabel(item) {
  const value = featureKey(item)
  const labels = {
    geocode: '地理编码',
    route: '路线规划',
    'walking-route': '路线规划',
    'poi-search': '地点搜索',
    'weather-live': '实时天气',
    'chat-completions': '对话补全'
  }
  return labels[value] || value || '能力'
}

function formatDateTime(value) {
  if (!value) return '-'
  return new Date(value).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function normalizePageResult(result) {
  const items = Array.isArray(result)
    ? result
    : result?.items || result?.content || result?.records || result?.data || []
  const total = Number(result?.total ?? result?.totalElements ?? items.length)
  const page = Number(result?.page ?? result?.number ?? auditPage.page)
  const size = Number(result?.size ?? auditPage.size)
  return {
    items: Array.isArray(items) ? items : [],
    total: Number.isFinite(total) ? total : 0,
    page: Number.isFinite(page) && page > 0 ? page : auditPage.page,
    size: Number.isFinite(size) && size > 0 ? size : auditPage.size
  }
}

const AdminMessage = {
  props: {
    message: {
      type: String,
      default: ''
    }
  },
  setup(props) {
    return () => (props.message ? h('p', { class: 'message' }, props.message) : null)
  }
}
</script>
