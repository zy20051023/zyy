<template>
  <main v-if="!isUserLoggedIn" class="auth-page">
    <section class="auth-panel">
      <div class="auth-copy">
        <p class="eyebrow">AI 智能旅游助手</p>
        <h1>{{ userAuthMode === 'login' ? '登录后规划你的旅行' : '创建旅行助手账号' }}</h1>
        <p>登录后进入完整行程规划系统，可以生成旅行计划、保存历史行程并收藏常用方案。</p>
      </div>

      <form class="auth-card" @submit.prevent="submitUserAuth">
        <div class="auth-card-head">
          <strong>{{ userAuthMode === 'login' ? '用户登录' : '用户注册' }}</strong>
          <button class="text-button" type="button" @click="toggleUserAuthMode">
            {{ userAuthMode === 'login' ? '去注册' : '去登录' }}
          </button>
        </div>
        <label>
          账号
          <input v-model.trim="userForm.username" autocomplete="username" required type="text" />
        </label>
        <label v-if="userAuthMode === 'register'">
          昵称
          <input v-model.trim="userForm.displayName" autocomplete="name" type="text" />
        </label>
        <label>
          密码
          <input
            v-model="userForm.password"
            :autocomplete="userAuthMode === 'login' ? 'current-password' : 'new-password'"
            required
            type="password"
          />
        </label>
        <button class="primary-button" :disabled="userLoading" type="submit">
          {{ userLoading ? '处理中...' : userAuthMode === 'login' ? '登录并进入' : '注册并进入' }}
        </button>
        <p v-if="userMessage" class="user-message">{{ userMessage }}</p>
      </form>
    </section>
  </main>

  <main v-else class="app-shell">
    <section class="planner-panel">
      <div class="panel-heading">
        <p class="eyebrow">AI 智能旅游助手</p>
        <h1>把旅行想法变成可执行行程</h1>
        <p>输入人员、城市、预算、交通和偏好，系统会推荐景点、酒店、美食，并安排路线、时间和旅行建议。</p>
      </div>

      <section class="user-panel">
        <div class="user-session">
          <div>
            <strong>{{ currentUserDisplay }}</strong>
            <span>{{ savedPlans.length }} 个历史行程</span>
          </div>
          <div class="session-actions">
            <button class="ghost-button" :disabled="savedPlansLoading" type="button" @click="loadSavedPlans">刷新</button>
            <button class="ghost-button" type="button" @click="logoutUser">退出</button>
          </div>
        </div>
      </section>

      <form class="travel-form" @submit.prevent="generatePlan">
        <label>
          目的城市
          <input
            v-model.trim="form.destinationCity"
            list="destination-city-options"
            placeholder="输入任意城市，例如：南京、三亚、东京"
            required
            type="text"
          />
          <datalist id="destination-city-options">
            <option v-for="city in options.cities" :key="city" :value="city"></option>
          </datalist>
        </label>

        <label>
          出发日期
          <input v-model="form.startDate" type="date" />
        </label>

        <label>
          出行天数
          <input v-model.number="form.days" min="1" max="10" type="number" />
        </label>

        <label>
          出行人数
          <input v-model.number="form.peopleCount" min="1" type="number" />
        </label>

        <label>
          人员类型
          <select v-model="form.peopleType">
            <option value="">请选择人员类型</option>
            <option v-for="item in options.peopleTypes" :key="item" :value="item">{{ item }}</option>
          </select>
        </label>

        <label>
          总预算
          <input v-model.number="form.budget" min="300" step="100" type="number" />
        </label>

        <label>
          到达方式
          <select v-model="form.arrivalTransport">
            <option value="">请选择到达方式</option>
            <option v-for="item in options.arrivalTransports" :key="item" :value="item">{{ item }}</option>
          </select>
        </label>

        <label>
          市内交通
          <select v-model="form.cityTransport">
            <option value="">请选择市内交通</option>
            <option v-for="item in options.cityTransports" :key="item" :value="item">{{ item }}</option>
          </select>
        </label>

        <label>
          游玩节奏
          <select v-model="form.travelStyle">
            <option value="">不预设游玩节奏</option>
            <option v-for="item in options.travelStyles" :key="item" :value="item">{{ item }}</option>
          </select>
        </label>

        <label>
          美食偏好
          <select v-model="form.foodPreference">
            <option value="">不预设美食偏好</option>
            <option v-for="item in options.foodPreferences" :key="item" :value="item">{{ item }}</option>
          </select>
        </label>

        <label>
          住宿偏好
          <select v-model="form.hotelPreference">
            <option value="">不预设住宿偏好</option>
            <option v-for="item in options.hotelPreferences" :key="item" :value="item">{{ item }}</option>
          </select>
        </label>

        <label class="wide">
          特殊需求
          <textarea v-model="form.specialNeeds" rows="3" placeholder="例如：不想走太多路、带小孩、饮食清淡、需要午休"></textarea>
        </label>

        <div class="preference-group wide">
          <span>景点偏好</span>
          <div class="chips">
            <label v-for="item in options.scenicPreferences" :key="item" class="chip">
              <input v-model="form.scenicPreferences" type="checkbox" :value="item" />
              {{ item }}
            </label>
          </div>
        </div>

        <button class="primary-button wide" :disabled="loading" type="submit">
          {{ loading ? '正在生成行程...' : '生成智能行程' }}
        </button>
      </form>

    </section>

    <section class="result-panel">
        <div v-if="error" class="empty-state error-state">{{ error }}</div>

        <div v-else-if="!plan" class="empty-state">
          <strong>等待生成行程</strong>
          <span>填写左侧信息后，这里会展示路线、每日安排和必要补充信息。</span>
        </div>

        <div v-else class="plan-result">
          <section class="journey-overview">
            <div class="result-header">
              <div>
                <p class="eyebrow">{{ plan.city }} · {{ plan.days }} 天</p>
                <h2>{{ plan.title }}</h2>
                <p class="result-summary">{{ displayOverview }}</p>
              </div>
              <div class="result-actions">
                <button class="ghost-button" @click="generatePlan">重新生成</button>
                <button v-if="isUserLoggedIn" class="ghost-button" :disabled="savingPlan" @click="saveCurrentPlan">
                  {{ savingPlan ? '保存中...' : '保存行程' }}
                </button>
              </div>
            </div>
            <p v-if="savedPlanMessage" class="save-message">{{ savedPlanMessage }}</p>

            <div class="plan-stat-row">
              <div>
                <span>出行</span>
                <strong>{{ activeTripContext.days }} 天 / {{ activeTripCompanionsLabel }}</strong>
              </div>
              <div>
                <span>预算</span>
                <strong>{{ activeTripBudgetLabel }}</strong>
              </div>
              <div>
                <span>交通</span>
                <strong>{{ activeTripTransportLabel }}</strong>
              </div>
              <div>
                <span>节奏</span>
                <strong>{{ activeTripStyleLabel }}</strong>
              </div>
            </div>
          </section>

          <nav class="module-tabs" aria-label="行程模块">
            <button
              v-for="item in planModules"
              :key="item.key"
              :class="{ active: activePlanModule === item.key }"
              type="button"
              @click="switchPlanModule(item.key)"
            >
              <strong>{{ item.label }}</strong>
              <span>{{ item.meta }}</span>
            </button>
          </nav>

          <div class="plan-flow">
            <section v-if="activePlanModule === 'route'" class="plan-primary">
              <section class="route-map-card route-top-stage">
                <div class="map-header">
                  <div>
                    <h3>路线主舞台</h3>
                    <p>{{ routeMapStatus }}</p>
                  </div>
                  <span>{{ amapReady ? '地图点位' : '路线顺序' }}</span>
                </div>
                <div v-if="routeDayTabs.length" class="route-day-tabs" aria-label="按日期查看路线">
                  <button
                    v-for="day in routeDayTabs"
                    :key="day.day"
                    :class="{ active: activeRouteDay === day.day }"
                    type="button"
                    @click="selectRouteDay(day.day)"
                  >
                    <strong>第 {{ day.day }} 天</strong>
                    <span>{{ day.theme || '行程安排' }}</span>
                  </button>
                </div>
                <div class="map-stage-shell">
                  <div ref="mapContainer" class="amap-container" :class="{ visible: amapReady, measuring: amapRendering }"></div>
                  <div v-if="amapRendering" class="map-loading-state">
                    <strong>地图加载中</strong>
                    <span>{{ mapStatus }}</span>
                  </div>
                  <div v-else-if="!amapReady" class="map-fallback">
                    <div class="map-grid">
                      <div
                        v-for="(point, index) in mapPreviewPoints"
                        :key="`${point.name}-${index}`"
                        class="map-marker"
                        :style="point.style"
                      >
                        <b>{{ index + 1 }}</b>
                        <span>{{ point.name }}</span>
                      </div>
                      <div class="map-route-line"></div>
                    </div>
                  </div>
                </div>
                <ol class="map-point-list">
                  <li v-for="point in routeMapPoints" :key="`${point.name}-${point.address}`">
                    <strong>{{ point.name }}</strong>
                    <span>{{ point.address || '地址待确认' }}</span>
                  </li>
                </ol>
              </section>

              <section class="ai-understanding-panel">
                <div>
                  <p class="eyebrow">AI 理解摘要</p>
                  <h3>{{ aiPlanningStrategyText || '补充需求已纳入当前路线规划' }}</h3>
                </div>
                <ul>
                  <li v-for="item in aiUnderstandingItems" :key="item">{{ item }}</li>
                </ul>
              </section>

              <section v-if="weatherForecastCards.length" class="plan-module weather-forecast-panel">
                <div class="section-heading">
                  <h3>未来三天天气</h3>
                  <span>{{ weatherForecastCards.length }} 天</span>
                </div>
                <p v-if="weatherNote" class="weather-note">{{ weatherNote }}</p>
                <div class="weather-forecast-grid">
                  <article v-for="item in weatherForecastCards" :key="item.key" class="weather-forecast-card">
                    <strong>{{ item.date }}</strong>
                    <p>{{ item.dayWeather }} / {{ item.nightWeather }}</p>
                    <span>{{ item.tempRange }}</span>
                  </article>
                </div>
              </section>

              <section class="timeline-section">
                <div class="section-heading">
                  <h3>当天安排</h3>
                  <span>{{ activeRouteDayLabel }}</span>
                </div>
                <div class="timeline-list">
                  <article v-for="day in visibleDayPlans" :key="day.day" class="day-block">
                    <div class="day-title">
                      <strong>第 {{ day.day }} 天</strong>
                      <span>{{ cleanTravelText(day.theme) }}</span>
                    </div>
                    <p class="route">{{ cleanTravelText(day.routeSummary) }}</p>
                    <div class="schedule-list">
                      <div v-for="item in orderedScheduleItems(day.schedule)" :key="`${day.day}-${item.time}-${item.title}`" class="schedule-row">
                        <time>{{ item.time }}</time>
                        <div>
                          <strong>{{ cleanTravelText(item.title) }}</strong>
                          <p>{{ cleanTravelText(item.description) }}</p>
                          <span>{{ item.transport }} · {{ cleanTravelText(item.costHint) }}</span>
                        </div>
                      </div>
                    </div>
                  </article>
                </div>
              </section>
            </section>

            <section v-else-if="activePlanModule === 'spots'" class="plan-module">
              <div class="section-heading">
                <h3>推荐景点</h3>
                <span>{{ plan.scenicSpots?.length || 0 }} 个</span>
              </div>
              <div class="spot-list user-list">
                <article v-for="spot in plan.scenicSpots" :key="spot.name" class="feature-card">
                  <div>
                    <strong>{{ cleanTravelText(spot.name) }}</strong>
                    <p>{{ cleanTravelText(spot.reason) }}</p>
                  </div>
                  <div class="meta-line">
                    <span>{{ cleanTravelText(spot.type) }}</span>
                    <span>{{ spot.suggestedHours }} 小时</span>
                    <span>门票 {{ spot.ticketPrice }} 元</span>
                    <b>{{ spot.score }} 分</b>
                  </div>
                </article>
              </div>
            </section>

            <section v-else-if="activePlanModule === 'stayFood'" class="plan-module">
              <div class="section-heading">
                <h3>住宿美食</h3>
                <span>住 {{ plan.hotels?.length || 0 }} · 吃 {{ plan.foods?.length || 0 }}</span>
              </div>
              <div class="module-columns">
                <div>
                  <h4>住宿建议</h4>
                  <div class="user-list">
                    <article v-for="hotel in plan.hotels" :key="hotel.name" class="feature-card">
                      <strong>{{ cleanTravelText(hotel.name) }}</strong>
                      <p>{{ hotel.area }} · {{ hotel.level }} · {{ hotelPriceText(hotel) }}</p>
                      <span>{{ cleanTravelText(hotel.reason) }}</span>
                    </article>
                  </div>
                </div>

                <div>
                  <h4>美食建议</h4>
                  <div class="user-list">
                    <article v-for="food in plan.foods" :key="food.name" class="feature-card">
                      <strong>{{ cleanTravelText(food.name) }}</strong>
                      <p>{{ food.area }} · 人均 {{ food.averagePrice }} 元</p>
                      <span>{{ cleanTravelText(food.reason) }}</span>
                    </article>
                  </div>
                </div>
              </div>
            </section>

            <section v-else-if="activePlanModule === 'budget'" class="plan-module">
              <div class="section-heading">
                <h3>预算提醒</h3>
                <span>估算 {{ totalBudgetAmount }} 元</span>
              </div>
              <div class="plan-support-grid">
                <div>
                  <h4>预算拆分</h4>
                  <div class="budget-list">
                    <article v-for="item in plan.budgetItems" :key="item.name" class="budget-row">
                      <span>{{ item.name }}</span>
                      <b>{{ item.amount }} 元</b>
                    </article>
                  </div>
                </div>
                <div>
                  <h4>出行提醒</h4>
                  <ul class="tips-list">
                    <li v-for="tip in compactTips" :key="tip">{{ tip }}</li>
                  </ul>
                </div>
              </div>
            </section>

            <section v-else class="plan-module saved-plans-drawer">
              <div class="saved-plans-header">
                <div>
                  <p class="eyebrow">我的行程</p>
                  <h3>历史与收藏</h3>
                </div>
                <button class="ghost-button" :disabled="savedPlansLoading" @click="loadSavedPlans">
                  {{ savedPlansLoading ? '刷新中...' : '刷新' }}
                </button>
              </div>

              <div v-if="savedPlans.length === 0" class="saved-empty">暂无保存行程</div>
              <article v-for="saved in savedPlans" :key="saved.id" class="saved-plan-row">
                <div>
                  <strong>{{ saved.title }}</strong>
                  <p>{{ saved.city }} · {{ saved.days }} 天 · {{ formatSavedTime(saved.updatedAt || saved.createdAt) }}</p>
                </div>
                <div class="saved-plan-actions">
                  <button class="table-button" type="button" @click="loadSavedPlan(saved)">查看</button>
                  <button class="table-button" :class="{ favorite: saved.favorite }" type="button" @click="toggleSavedFavorite(saved)">
                    {{ saved.favorite ? '已收藏' : '收藏' }}
                  </button>
                </div>
              </article>
            </section>
          </div>
        </div>
    </section>
  </main>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'

const API_BASE = 'http://localhost:8080/api'
const USER_TOKEN_KEY = 'travel-assistant-user-token'
const USER_NAME_KEY = 'travel-assistant-user-name'
const USER_DISPLAY_KEY = 'travel-assistant-user-display'
const AMAP_JS_KEY = import.meta.env.VITE_AMAP_JS_KEY || ''
const AMAP_SECURITY_JSCODE = import.meta.env.VITE_AMAP_JS_SECURITY_JSCODE || import.meta.env.VITE_AMAP_SECURITY_JSCODE || ''
const AMAP_SCRIPT_TIMEOUT_MS = 12000
const AMAP_GEOCODE_TIMEOUT_MS = 8000

const loading = ref(false)
const error = ref('')
const plan = ref(null)
const savingPlan = ref(false)
const savedPlanMessage = ref('')
const mapContainer = ref(null)
const amapReady = ref(false)
const amapRendering = ref(false)
const mapStatus = ref('生成行程后展示地图路线。')
const activePlanModule = ref('route')
const activeRouteDay = ref(1)
let amapMap = null

const options = reactive({
  cities: [],
  peopleTypes: ['个人', '情侣', '家庭', '朋友', '团队'],
  arrivalTransports: ['飞机', '高铁', '火车', '自驾', '长途汽车'],
  cityTransports: ['地铁公交', '打车', '自驾', '步行优先', '少换乘'],
  travelStyles: ['特种兵式', '普通节奏', '慢节奏', '深度游', '省钱优先', '舒适优先'],
  scenicPreferences: ['自然风景', '历史文化', '博物馆', '亲子', '拍照打卡', '夜景', '休闲娱乐', '购物', '美食'],
  foodPreferences: ['本地特色', '清淡', '辣味', '小吃', '网红餐厅', '性价比高'],
  hotelPreferences: ['经济型', '舒适型', '高端型', '民宿', '靠近景区', '靠近地铁']
})

const form = reactive({
  destinationCity: '',
  startDate: '',
  days: 3,
  peopleCount: 1,
  peopleType: '',
  budget: 3000,
  arrivalTransport: '',
  cityTransport: '',
  travelStyle: '',
  scenicPreferences: [],
  foodPreference: '',
  hotelPreference: '',
  specialNeeds: ''
})

const userAuthMode = ref('login')
const userLoading = ref(false)
const userMessage = ref('')
const userToken = ref(localStorage.getItem(USER_TOKEN_KEY) || '')
const userName = ref(localStorage.getItem(USER_NAME_KEY) || '')
const userDisplayName = ref(localStorage.getItem(USER_DISPLAY_KEY) || '')
const savedPlans = ref([])
const savedPlansLoading = ref(false)
const activePlanRequestContext = ref(null)
const userForm = reactive({
  username: '',
  password: '',
  displayName: ''
})

const isUserLoggedIn = computed(() => Boolean(userToken.value))
const currentUserDisplay = computed(() => userDisplayName.value || userName.value || '旅行用户')
const activeTripContext = computed(() => {
  if (plan.value) {
    return {
      city: cleanTravelText(plan.value.city || activePlanRequestContext.value?.destinationCity || ''),
      days: Number(plan.value.days || activePlanRequestContext.value?.days || 0),
      peopleCount: activePlanRequestContext.value?.peopleCount ?? null,
      budget: activePlanRequestContext.value?.budget ?? null,
      arrivalTransport: cleanTravelText(activePlanRequestContext.value?.arrivalTransport || ''),
      cityTransport: cleanTravelText(activePlanRequestContext.value?.cityTransport || ''),
      travelStyle: cleanTravelText(activePlanRequestContext.value?.travelStyle || ''),
      overview: cleanTravelText(plan.value.overview || '')
    }
  }
  return {
    city: cleanTravelText(form.destinationCity),
    days: Number(form.days || 0),
    peopleCount: form.peopleCount,
    budget: form.budget,
    arrivalTransport: cleanTravelText(form.arrivalTransport),
    cityTransport: cleanTravelText(form.cityTransport),
    travelStyle: cleanTravelText(form.travelStyle),
    overview: ''
  }
})
const displayOverview = computed(() => activeTripContext.value.overview)
const activeTripCompanionsLabel = computed(() => activeTripContext.value.peopleCount ? `${activeTripContext.value.peopleCount} 人` : '人数以当前行程为准')
const activeTripBudgetLabel = computed(() => {
  if (plan.value) {
    return totalBudgetAmount.value ? `${totalBudgetAmount.value} 元` : '预算以当前行程为准'
  }
  return activeTripContext.value.budget ? `${activeTripContext.value.budget} 元` : '预算待确认'
})
const activeTripTransportLabel = computed(() => {
  if (activeTripContext.value.arrivalTransport && activeTripContext.value.cityTransport) {
    return `${activeTripContext.value.arrivalTransport} · ${activeTripContext.value.cityTransport}`
  }
  return plan.value ? '交通以当前行程安排为准' : '交通待确认'
})
const activeTripStyleLabel = computed(() => activeTripContext.value.travelStyle || (plan.value ? '节奏以当前行程安排为准' : '节奏待确认'))
const totalBudgetAmount = computed(() => {
  if (!plan.value?.budgetItems?.length) {
    return 0
  }
  return plan.value.budgetItems.reduce((total, item) => total + Number(item.amount || 0), 0)
})
const compactTips = computed(() => {
  const tips = []
  if (plan.value?.externalInfo?.notices?.length) {
    tips.push(...plan.value.externalInfo.notices)
  }
  if (plan.value?.tips?.length) {
    tips.push(...plan.value.tips)
  }
  return [...new Set(tips.map(cleanTravelText).filter(Boolean))].slice(0, 5)
})
const weatherNote = computed(() => cleanTravelText(plan.value?.externalInfo?.weatherSummary || ''))
const aiUnderstandingItems = computed(() => {
  if (!plan.value) {
    return []
  }
  const items = []
  const understoodNeeds = Array.isArray(plan.value.understoodNeeds)
    ? plan.value.understoodNeeds.map(cleanTravelText).filter(Boolean)
    : []
  if (understoodNeeds.length) {
    items.push(...understoodNeeds)
  }
  const specialNeeds = cleanTravelText(activePlanRequestContext.value?.specialNeeds || form.specialNeeds)
  if (specialNeeds && !items.includes(specialNeeds) && !items.includes(`补充需求：${specialNeeds}`)) {
    items.push(`补充需求：${specialNeeds}`)
  }
  return items.slice(0, 4)
})
const aiPlanningStrategyText = computed(() => cleanTravelText(plan.value?.planningStrategy || ''))
const weatherForecastCards = computed(() => {
  const forecasts = Array.isArray(plan.value?.externalInfo?.weatherForecasts)
    ? plan.value.externalInfo.weatherForecasts
    : []
  return forecasts.slice(0, Math.max(1, activeTripContext.value.days || 3)).map((item, index) => ({
    key: `${item.date || 'day'}-${index}`,
    date: cleanTravelText(item.date || `第 ${index + 1} 天`),
    dayWeather: cleanTravelText(item.dayWeather || '天气待确认'),
    nightWeather: cleanTravelText(item.nightWeather || '夜间待确认'),
    tempRange: [item.dayTemp, item.nightTemp].filter(Boolean).join(' / ') || '温度待确认'
  }))
})
const routeDayTabs = computed(() => {
  const days = Array.isArray(plan.value?.dayPlans) ? plan.value.dayPlans : []
  return days.map((day, index) => ({
    day: Number(day.day || index + 1),
    theme: cleanTravelText(day.theme || '')
  }))
})
const activeRouteDayPlan = computed(() => {
  const days = Array.isArray(plan.value?.dayPlans) ? plan.value.dayPlans : []
  if (!days.length) {
    return null
  }
  return days.find((day, index) => Number(day.day || index + 1) === activeRouteDay.value) || days[0]
})
const visibleDayPlans = computed(() => activeRouteDayPlan.value ? [activeRouteDayPlan.value] : [])
const activeRouteDayLabel = computed(() => {
  const totalDays = routeDayTabs.value.length
  const currentDay = activeRouteDayPlan.value?.day || activeRouteDay.value
  return totalDays ? `第 ${currentDay} 天 / 共 ${totalDays} 天` : '暂无日期'
})
function orderedScheduleItems(schedule) {
  const items = Array.isArray(schedule) ? schedule : []
  return items
    .map((item, index) => ({ item, index }))
    .sort((left, right) => {
      const diff = scheduleTimeValue(left.item?.time) - scheduleTimeValue(right.item?.time)
      return diff === 0 ? left.index - right.index : diff
    })
    .map(({ item }) => item)
}

function scheduleTimeValue(time) {
  const match = String(time || '').trim().match(/^(\d{1,2}):(\d{1,2})/)
  if (!match) {
    return Number.MAX_SAFE_INTEGER
  }
  const hour = Number(match[1])
  const minute = Number(match[2])
  if (!Number.isFinite(hour) || !Number.isFinite(minute) || hour > 23 || minute > 59) {
    return Number.MAX_SAFE_INTEGER
  }
  return hour * 60 + minute
}

const routeMapStatus = computed(() => {
  if (!routeMapPoints.value.length) {
    return '当前行程暂无可展示点位。'
  }
  if (amapRendering.value) {
    return mapStatus.value
  }
  if (amapReady.value) {
    return '已根据当天行程展示地图点位，出发前建议再确认开放时间和交通情况。'
  }
  return mapStatus.value || '按当天行程顺序展示路线草图，便于快速查看游玩动线。'
})
const planModules = computed(() => [
  { key: 'route', label: '路线行程', meta: `${plan.value?.dayPlans?.length || 0} 天` },
  { key: 'spots', label: '景点', meta: `${plan.value?.scenicSpots?.length || 0} 个` },
  { key: 'stayFood', label: '住宿美食', meta: `${plan.value?.hotels?.length || 0}/${plan.value?.foods?.length || 0}` },
  { key: 'budget', label: '预算提醒', meta: `${totalBudgetAmount.value} 元` },
  { key: 'saved', label: '我的行程', meta: `${savedPlans.value.length} 条` }
])
const routeMapResources = computed(() => {
  if (!plan.value) {
    return []
  }
  return [
    ...(Array.isArray(plan.value.scenicSpots) ? plan.value.scenicSpots.map((spot) => mapResourceFromScenic(spot)) : []),
    ...(Array.isArray(plan.value.hotels) ? plan.value.hotels.map((hotel) => mapResourceFromHotel(hotel)) : []),
    ...(Array.isArray(plan.value.foods) ? plan.value.foods.map((food) => mapResourceFromFood(food)) : [])
  ].filter((item) => item?.name)
})
const routeMapPoints = computed(() => {
  const schedule = orderedScheduleItems(activeRouteDayPlan.value?.schedule)
  if (!routeMapResources.value.length && !schedule.length) {
    return []
  }
  const mapPoints = orderedRoutePoints(routeMapResources.value, schedule, false, true)
  return mapPoints.slice(0, 6).map((point) => ({
    name: cleanTravelText(point.name),
    address: cleanTravelText(point.address),
    location: point.location,
    geocodeQuery: cleanTravelText(point.geocodeQuery || point.address || point.name)
  }))
})
const mapPreviewPoints = computed(() => {
  const positions = [
    ['14%', '24%'],
    ['38%', '36%'],
    ['64%', '28%'],
    ['78%', '55%'],
    ['52%', '70%'],
    ['24%', '63%']
  ]
  return routeMapPoints.value.map((point, index) => ({
    ...point,
    style: {
      left: positions[index % positions.length][0],
      top: positions[index % positions.length][1]
    }
  }))
})

function orderedRouteSpots(spots, dayPlans, includeUnscheduled = true) {
  const sourceSpots = Array.isArray(spots) ? spots : []
  const schedules = Array.isArray(dayPlans)
    ? dayPlans.flatMap((day) => Array.isArray(day.schedule) ? day.schedule : [])
    : []
  return orderedRoutePoints(sourceSpots, schedules, includeUnscheduled)
}

function orderedRoutePoints(resources, schedule, includeUnscheduled = true, includeScheduleFallback = false) {
  const sourceSpots = Array.isArray(resources) ? resources : []
  const ordered = []
  const usedNames = new Set()
  const schedules = Array.isArray(schedule) ? schedule : []
  for (const item of schedules) {
    const matched = findScheduledSpot(sourceSpots, item)
    const name = cleanTravelText(matched?.name)
    if (matched && name && !usedNames.has(name)) {
      ordered.push(matched)
      usedNames.add(name)
      continue
    }
    const fallback = includeScheduleFallback ? schedulePointFromItem(item) : null
    const fallbackName = cleanTravelText(fallback?.name)
    if (fallback && fallbackName && !usedNames.has(fallbackName)) {
      ordered.push(fallback)
      usedNames.add(fallbackName)
    }
  }
  if (!includeUnscheduled) {
    return ordered
  }
  for (const spot of sourceSpots) {
    const name = cleanTravelText(spot?.name)
    if (name && !usedNames.has(name)) {
      ordered.push(spot)
      usedNames.add(name)
    }
  }
  return ordered
}

function mapResourceFromScenic(spot) {
  return {
    name: cleanTravelText(spot?.name),
    address: cleanTravelText(spot?.address),
    location: spot?.location || '',
    geocodeQuery: cleanTravelText(`${activeTripContext.value.city}${spot?.address || spot?.name || ''}`),
    resourceType: 'scenic'
  }
}

function mapResourceFromHotel(hotel) {
  if (String(hotel?.priceConfidence || '').toUpperCase() === 'UNKNOWN') {
    return null
  }
  return {
    name: cleanTravelText(hotel?.name),
    address: cleanTravelText(hotel?.area),
    location: hotel?.location || '',
    geocodeQuery: cleanTravelText(`${activeTripContext.value.city}${hotel?.area || ''}${hotel?.name || ''}`),
    resourceType: 'hotel'
  }
}

function mapResourceFromFood(food) {
  return {
    name: cleanTravelText(food?.name),
    address: cleanTravelText(food?.area),
    location: food?.location || '',
    geocodeQuery: cleanTravelText(`${activeTripContext.value.city}${food?.area || ''}${food?.name || ''}`),
    resourceType: 'food'
  }
}

function schedulePointFromItem(item) {
  const title = cleanTravelText(item?.title)
  if (!isMappableScheduleTitle(title)) {
    return null
  }
  return {
    name: title,
    address: cleanTravelText(item?.description || '按当天安排确认位置'),
    location: '',
    geocodeQuery: cleanTravelText(`${activeTripContext.value.city}${title}`),
    resourceType: 'schedule'
  }
}

function findScheduledSpot(spots, scheduleItem) {
  const title = cleanTravelText(scheduleItem?.title)
  if (!title) {
    return null
  }
  const normalizedTitle = normalizeRouteSpotName(title)
  return spots.find((spot) => {
    const name = cleanTravelText(spot?.name)
    const normalizedName = normalizeRouteSpotName(name)
    return name && (
      title.includes(name)
      || name.includes(title)
      || hasRouteNameOverlap(normalizedTitle, normalizedName)
    )
  }) || null
}

function normalizeRouteSpotName(value) {
  return cleanTravelText(value).replace(/\s+/g, '')
}

function hasRouteNameOverlap(left, right) {
  if (!left || !right) {
    return false
  }
  const shorter = left.length <= right.length ? left : right
  const longer = left.length <= right.length ? right : left
  const maxSize = Math.min(shorter.length, 8)
  for (let size = maxSize; size >= 3; size -= 1) {
    for (let index = 0; index <= shorter.length - size; index += 1) {
      const token = shorter.slice(index, index + size)
      if (!isGenericRouteToken(token) && longer.includes(token)) {
        return true
      }
    }
  }
  return false
}

function isMappableScheduleTitle(title) {
  const text = cleanTravelText(title)
  if (!text || text.length < 2) {
    return false
  }
  if (/^(抵达|到达|出发|返回|返程|入住|退房|休息|夜间休闲|自由活动|午餐|晚餐|早餐)/.test(text)) {
    return false
  }
  return !['酒店', '机场', '火车站', '高铁站', '地铁站'].includes(text)
}

function isGenericRouteToken(token) {
  return ['景点', '公园', '乐园', '景区', '广场', '中心', '游玩', '打卡'].includes(token)
}

async function selectRouteDay(day) {
  const nextDay = Number(day)
  if (!Number.isFinite(nextDay) || activeRouteDay.value === nextDay) {
    return
  }
  activeRouteDay.value = nextDay
  if (activePlanModule.value === 'route' && plan.value) {
    await nextTick()
    await renderAmap()
  }
}

function resetActiveRouteDay() {
  activeRouteDay.value = routeDayTabs.value[0]?.day || 1
}

onMounted(async () => {
  await loadOptions()
  if (isUserLoggedIn.value) {
    await loadSavedPlans()
  }
})

async function loadOptions() {
  try {
    const response = await fetch(`${API_BASE}/options`)
    if (response.ok) {
      const data = await response.json()
      Object.assign(options, data)
    }
  } catch {
    // 后端未启动时保持当前空选项，目的城市仍支持用户手动输入。
  }
}

async function generatePlan() {
  form.destinationCity = form.destinationCity.trim()
  const requestContext = createTripRequestContext()
  loading.value = true
  error.value = ''
  savedPlanMessage.value = ''
  try {
    const response = await fetch(`${API_BASE}/travel-plans/generate`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(form)
    })
    if (!response.ok) {
      throw new Error('生成失败，请检查后端服务是否正常启动。')
    }
    plan.value = await response.json()
    activePlanRequestContext.value = requestContext
    activePlanModule.value = 'route'
    resetActiveRouteDay()
    await nextTick()
    await renderAmap()
  } catch (err) {
    error.value = err.message || '生成失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}

function toggleUserAuthMode() {
  userAuthMode.value = userAuthMode.value === 'login' ? 'register' : 'login'
  userMessage.value = ''
}

async function submitUserAuth() {
  userLoading.value = true
  userMessage.value = ''
  try {
    const endpoint = userAuthMode.value === 'login' ? '/users/login' : '/users/register'
    const payload = {
      username: userForm.username,
      password: userForm.password
    }
    if (userAuthMode.value === 'register') {
      payload.displayName = userForm.displayName
    }
    const response = await fetch(`${API_BASE}${endpoint}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    })
    if (!response.ok) {
      throw new Error(userAuthMode.value === 'login' ? '用户登录失败，请检查账号密码。' : '用户注册失败，账号可能已存在。')
    }
    const data = await response.json()
    setUserSession(data)
    userForm.password = ''
    userMessage.value = userAuthMode.value === 'login' ? '登录成功' : '注册成功'
    await loadSavedPlans()
  } catch (err) {
    userMessage.value = err.message || '用户操作失败。'
  } finally {
    userLoading.value = false
  }
}

function setUserSession(data) {
  userToken.value = data.token || ''
  userName.value = data.username || ''
  userDisplayName.value = data.displayName || data.username || ''
  localStorage.setItem(USER_TOKEN_KEY, userToken.value)
  localStorage.setItem(USER_NAME_KEY, userName.value)
  localStorage.setItem(USER_DISPLAY_KEY, userDisplayName.value)
}

function logoutUser() {
  userToken.value = ''
  userName.value = ''
  userDisplayName.value = ''
  savedPlans.value = []
  userMessage.value = ''
  savedPlanMessage.value = ''
  localStorage.removeItem(USER_TOKEN_KEY)
  localStorage.removeItem(USER_NAME_KEY)
  localStorage.removeItem(USER_DISPLAY_KEY)
}

async function saveCurrentPlan() {
  if (!plan.value) {
    savedPlanMessage.value = '请先生成行程。'
    return
  }
  savingPlan.value = true
  savedPlanMessage.value = ''
  try {
    const response = await fetch(`${API_BASE}/user/travel-plans`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', ...userAuthHeaders() },
      body: JSON.stringify(plan.value)
    })
    if (!response.ok) {
      handleUserUnauthorized(response)
      throw new Error('保存失败，请先确认用户已登录。')
    }
    const saved = await response.json()
    savedPlanMessage.value = `已保存：${saved.title}`
    await loadSavedPlans()
  } catch (err) {
    savedPlanMessage.value = err.message || '保存失败。'
  } finally {
    savingPlan.value = false
  }
}

async function loadSavedPlans() {
  if (!isUserLoggedIn.value) {
    savedPlans.value = []
    return
  }
  savedPlansLoading.value = true
  try {
    const response = await fetch(`${API_BASE}/user/travel-plans`, {
      headers: userAuthHeaders()
    })
    if (!response.ok) {
      handleUserUnauthorized(response)
      throw new Error('历史行程加载失败。')
    }
    savedPlans.value = await response.json()
  } catch (err) {
    userMessage.value = err.message || '历史行程加载失败。'
  } finally {
    savedPlansLoading.value = false
  }
}

async function loadSavedPlan(saved) {
  try {
    const response = await fetch(`${API_BASE}/user/travel-plans/${saved.id}`, {
      headers: userAuthHeaders()
    })
    if (!response.ok) {
      handleUserUnauthorized(response)
      throw new Error('行程读取失败。')
    }
    const data = await response.json()
    plan.value = data.plan
    activePlanRequestContext.value = null
    activePlanModule.value = 'route'
    resetActiveRouteDay()
    savedPlanMessage.value = `正在查看：${data.title}`
    await nextTick()
    await renderAmap()
  } catch (err) {
    savedPlanMessage.value = err.message || '行程读取失败。'
  }
}

async function toggleSavedFavorite(saved) {
  try {
    const response = await fetch(`${API_BASE}/user/travel-plans/${saved.id}/favorite`, {
      method: 'PATCH',
      headers: userAuthHeaders()
    })
    if (!response.ok) {
      handleUserUnauthorized(response)
      throw new Error('收藏状态更新失败。')
    }
    const updated = await response.json()
    saved.favorite = updated.favorite
    saved.updatedAt = updated.updatedAt
  } catch (err) {
    savedPlanMessage.value = err.message || '收藏状态更新失败。'
  }
}

async function switchPlanModule(key) {
  if (activePlanModule.value === key) {
    if (key === 'route' && plan.value) {
      await nextTick()
      await renderAmap()
    }
    return
  }
  if (activePlanModule.value === 'route') {
    amapReady.value = false
    amapRendering.value = false
    destroyAmap()
  }
  activePlanModule.value = key
  if (key === 'route' && plan.value) {
    await nextTick()
    await renderAmap()
  }
}

function userAuthHeaders() {
  return { Authorization: `Bearer ${userToken.value}` }
}

function handleUserUnauthorized(response) {
  if (response.status === 401) {
    logoutUser()
  }
}

function formatSavedTime(value) {
  if (!value) return ''
  return new Date(value).toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function createTripRequestContext() {
  return {
    destinationCity: form.destinationCity,
    days: Number(form.days || 0),
    peopleCount: Number(form.peopleCount || 0),
    budget: Number(form.budget || 0),
    arrivalTransport: form.arrivalTransport,
    cityTransport: form.cityTransport,
    travelStyle: form.travelStyle,
    specialNeeds: form.specialNeeds
  }
}

function cleanTravelText(value) {
  if (!value) return ''
  return String(value)
    .replace(/当前包含模拟或兜底外部信息[；;，,。\s]*/g, '')
    .replace(/并结合外部信息补全了天气与路线建议。?/g, '并结合天气与路线建议优化行程。')
    .replace(/外部信息补全/g, '行程补充')
    .replace(/搜索补全：/g, '景点提醒：')
    .replace(/来自外部\s*POI\s*搜索[，,。；;\s]*/gi, '')
    .replace(/外部\s*POI\s*/gi, '')
    .replace(/amap\s*/gi, '')
    .replace(/API\s*/gi, '')
    .replace(/请出发前确认开放时间、预约要求和实时人流。?/g, '建议出发前确认开放时间和预约要求。')
    .replace(/建议结合评分、排队情况和营业时间二次确认。?/g, '建议提前查看营业时间和排队情况。')
    .replace(/\s+/g, ' ')
    .replace(/。，/g, '，')
    .trim()
}

function hotelPriceText(hotel) {
  const label = cleanTravelText(hotel?.priceLabel)
  if (label) {
    return label
  }
  const price = Number(hotel?.pricePerNight || 0)
  return price > 0 ? `约 ${price} 元/晚` : '价格待确认'
}

async function renderAmap() {
  amapReady.value = false
  amapRendering.value = false
  destroyAmap()
  if (!mapContainer.value) {
    mapStatus.value = '地图模块正在准备中，请稍后再试。'
    return
  }
  if (!routeMapPoints.value.length) {
    mapStatus.value = `${activeTripContext.value.city || '当前城市'}当天暂无可展示点位，请先生成包含真实地点的行程。`
    return
  }
  if (!AMAP_JS_KEY) {
    mapStatus.value = '未配置前端高德 JS API Key，当前展示路线预览；配置后可加载真实地图。'
    return
  }
  try {
    amapRendering.value = true
    mapStatus.value = '正在加载高德地图与路线坐标...'
    await nextTick()
    await waitForMapLayout()
    const AMap = await loadAmapScript()
    mapStatus.value = '正在解析当天路线坐标...'
    const points = await resolveAmapPoints(AMap)
    if (!points.length) {
      mapStatus.value = '当前路线点缺少可解析坐标，先展示路线预览。'
      amapRendering.value = false
      return
    }
    await nextTick()
    await waitForMapLayout()
    amapMap = new AMap.Map(mapContainer.value, {
      center: routeCenter(points),
      zoom: adaptiveMinimumZoom(points),
      viewMode: '2D',
      resizeEnable: true
    })
    const markers = points.map((point, index) => new AMap.Marker({
      position: point.position,
      title: point.name,
      label: {
        content: `${index + 1}. ${point.name}`,
        direction: 'top'
      }
    }))
    amapMap.add(markers)
    if (points.length > 1) {
      amapMap.add(new AMap.Polyline({
        path: points.map((point) => point.position),
        strokeColor: '#147f72',
        strokeWeight: 5,
        strokeOpacity: 0.85
      }))
    }
    fitAmapToRoute(points, markers)
    amapReady.value = true
    mapStatus.value = '已根据当天行程展示真实地图点位，实际路线请结合当天交通二次确认。'
  } catch (error) {
    amapReady.value = false
    mapStatus.value = describeAmapError(error)
  } finally {
    amapRendering.value = false
  }
}

function waitForMapLayout() {
  return new Promise((resolve) => {
    const frame = window.requestAnimationFrame || ((callback) => window.setTimeout(callback, 16))
    frame(() => frame(resolve))
  })
}

function fitAmapToRoute(points, markers) {
  if (!amapMap || !points.length) {
    return
  }
  const center = routeCenter(points)
  const minZoom = adaptiveMinimumZoom(points)
  if (points.length === 1) {
    amapMap.setZoomAndCenter(Math.max(15, minZoom), center)
    return
  }
  amapMap.setFitView(markers, false, [70, 70, 70, 70], 16)
  enforceMinimumRouteZoom(points, center, minZoom)
  window.setTimeout(() => enforceMinimumRouteZoom(points, center, minZoom), 80)
}

function enforceMinimumRouteZoom(points, center, minZoom) {
  if (!amapMap || !points.length || typeof amapMap.getZoom !== 'function') {
    return
  }
  const currentZoom = Number(amapMap.getZoom())
  if (!Number.isFinite(currentZoom) || currentZoom < minZoom) {
    amapMap.setZoomAndCenter(minZoom, center)
  }
}

function adaptiveMinimumZoom(points) {
  if (!points.length) {
    return 12
  }
  if (points.length === 1) {
    return 15
  }
  const bounds = routeBounds(points)
  const span = Math.max(bounds.maxLng - bounds.minLng, bounds.maxLat - bounds.minLat)
  if (span <= 0.02) {
    return 14
  }
  if (span <= 0.06) {
    return 13
  }
  if (span <= 0.14) {
    return 12
  }
  if (span <= 0.4) {
    return 11
  }
  return 10
}

function routeCenter(points) {
  const bounds = routeBounds(points)
  return [
    (bounds.minLng + bounds.maxLng) / 2,
    (bounds.minLat + bounds.maxLat) / 2
  ]
}

function routeBounds(points) {
  return points.reduce((bounds, point) => {
    const [lng, lat] = point.position
    return {
      minLng: Math.min(bounds.minLng, lng),
      maxLng: Math.max(bounds.maxLng, lng),
      minLat: Math.min(bounds.minLat, lat),
      maxLat: Math.max(bounds.maxLat, lat)
    }
  }, {
    minLng: Number.POSITIVE_INFINITY,
    maxLng: Number.NEGATIVE_INFINITY,
    minLat: Number.POSITIVE_INFINITY,
    maxLat: Number.NEGATIVE_INFINITY
  })
}

function loadAmapScript() {
  if (window.AMap) {
    return Promise.resolve(window.AMap)
  }
  if (AMAP_SECURITY_JSCODE) {
    window._AMapSecurityConfig = { securityJsCode: AMAP_SECURITY_JSCODE }
  }
  return new Promise((resolve, reject) => {
    const script = document.createElement('script')
    const existingScript = document.querySelector('script[data-amap-loader="travel-assistant"]')
    const timeoutId = window.setTimeout(() => {
      cleanupAmapScriptListeners(script)
      reject(new Error('AMAP_SCRIPT_LOAD_TIMEOUT'))
    }, AMAP_SCRIPT_TIMEOUT_MS)
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${encodeURIComponent(AMAP_JS_KEY)}&plugin=AMap.Geocoder,AMap.Scale,AMap.ToolBar`
    script.async = true
    script.dataset.amapLoader = 'travel-assistant'
    script.onload = () => {
      window.clearTimeout(timeoutId)
      if (window.AMap) {
        resolve(window.AMap)
        return
      }
      reject(new Error('AMAP_GLOBAL_MISSING'))
    }
    script.onerror = () => {
      window.clearTimeout(timeoutId)
      reject(new Error('AMAP_SCRIPT_LOAD_FAILED'))
    }
    if (existingScript) {
      existingScript.addEventListener('load', script.onload, { once: true })
      existingScript.addEventListener('error', script.onerror, { once: true })
      return
    }
    document.head.appendChild(script)
  })
}

async function resolveAmapPoints(AMap) {
  const directPoints = []
  const geocoder = new AMap.Geocoder({ city: activeTripContext.value.city || '全国' })
  for (const point of routeMapPoints.value) {
    const position = parseLocation(point.location)
    if (position) {
      directPoints.push({ ...point, position })
      continue
    }
    const geocoded = await withTimeout(
      geocodePoint(geocoder, `${activeTripContext.value.city || ''}${point.geocodeQuery || point.address || point.name}`),
      AMAP_GEOCODE_TIMEOUT_MS,
      'AMAP_GEOCODE_TIMEOUT'
    )
    if (geocoded) {
      directPoints.push({ ...point, position: geocoded })
    }
  }
  return directPoints
}

function geocodePoint(geocoder, address) {
  return new Promise((resolve, reject) => {
    geocoder.getLocation(address, (status, result) => {
      if (status !== 'complete') {
        reject(new Error(`AMAP_GEOCODE_${String(status || 'UNKNOWN').toUpperCase()}`))
        return
      }
      if (!result?.geocodes?.length) {
        resolve(null)
        return
      }
      const location = result.geocodes[0].location
      resolve([location.lng, location.lat])
    })
  })
}

function withTimeout(promise, timeoutMs, errorCode) {
  return new Promise((resolve, reject) => {
    const timeoutId = window.setTimeout(() => reject(new Error(errorCode)), timeoutMs)
    promise
      .then((value) => {
        window.clearTimeout(timeoutId)
        resolve(value)
      })
      .catch((error) => {
        window.clearTimeout(timeoutId)
        reject(error)
      })
  })
}

function cleanupAmapScriptListeners(script) {
  if (!script) {
    return
  }
  script.onload = null
  script.onerror = null
}

function describeAmapError(error) {
  const message = String(error?.message || '').toUpperCase()
  if (message.includes('AMAP_SCRIPT_LOAD_TIMEOUT')) {
    return '高德地图加载超时，请检查网络、前端 Key 白名单或安全密钥配置。'
  }
  if (message.includes('AMAP_SCRIPT_LOAD_FAILED')) {
    return '高德地图脚本加载失败，请检查浏览器网络、Key 白名单或安全密钥配置。'
  }
  if (message.includes('AMAP_GLOBAL_MISSING')) {
    return '高德地图脚本已返回，但未生成 AMap 对象，请检查前端 Key 与安全密钥是否匹配。'
  }
  if (message.includes('AMAP_GEOCODE_TIMEOUT')) {
    return '高德坐标解析超时，请检查前端地图鉴权配置，当前先展示路线预览。'
  }
  if (message.includes('AMAP_GEOCODE_NO_DATA')) {
    return '当前路线点未查到有效坐标，先展示路线预览。'
  }
  if (message.includes('AMAP_GEOCODE_ERROR')) {
    return '高德坐标解析失败，请检查前端 Key、安全密钥或该地点名称是否可识别。'
  }
  if (message.includes('AMAP_GEOCODE_INCOMPLETE')) {
    return '高德坐标解析未完成，请稍后重试或检查前端地图配置。'
  }
  return '高德地图加载或坐标解析失败，当前展示路线预览。'
}

function parseLocation(location) {
  if (!location || typeof location !== 'string' || !location.includes(',')) {
    return null
  }
  const [lng, lat] = location.split(',').map((item) => Number(item))
  return Number.isFinite(lng) && Number.isFinite(lat) ? [lng, lat] : null
}

function destroyAmap() {
  if (amapMap) {
    amapMap.destroy()
    amapMap = null
  }
}

onBeforeUnmount(() => {
  destroyAmap()
})
</script>
