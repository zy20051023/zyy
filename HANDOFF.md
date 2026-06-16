# HANDOFF

## 目的

这份文档用于 Claude 与 Codex 在“旅游项目底层规划系统改造”中的协同沟通，避免重复判断、重复调研和接口漂移。

## 当前共识

### 1. 本次不是小修，是底层重构
目标不是继续通过 prompt 微调修补路线、餐饮、酒店价格问题，而是把系统重构为：

- **确定性规划内核**：负责候选召回、排序、地理约束、餐饮去重、按天分配、预算可信度
- **LLM 解释层**：负责特殊需求理解、行程文案、tips、overview、planningStrategy
- **候选 ID 驱动的一致性层**：前端地图、列表、timeline 都以稳定 candidateId / location 对齐，不再依赖名称模糊匹配

### 2. 已确认的现有问题

#### 路线问题
- 同一天景点和餐厅相距过远
- 酒店与当天主景点簇不贴近
- 地图与当天行程曾出现串位，已部分修复，但根因仍指向 itinerary 结构和名称匹配脆弱

#### 餐饮问题
- 多天可能重复同一家店
- 不同天可能连续推荐相同吃法（如面馆）
- 当前后处理只做了线性“轮换”，不是严格的多样性控制

#### 酒店价格问题
- 当前外部酒店 POI 没返回价格时，后端会 fallback 到固定 `350`
- 这会污染预算、排序、LLM 输入和前端展示
- 这不是展示问题，而是数据语义错误

## 已定位的关键代码问题

### 酒店固定价格 fallback
文件：`backend/src/main/java/com/travelassistant/service/DestinationResourceService.java`

当前逻辑示意：
```java
new Hotel(city, name, businessArea, "待确认", cost(poi, 350), rating, reason)
```

重构要求：
- 移除“固定 350 视为真实价格”的语义
- 改为显式的价格可信度建模：真实 / 估算 / 待确认

### LLM 过度主导 itinerary
文件：
- `backend/src/main/java/com/travelassistant/service/ai/AiPlanPromptBuilder.java`
- `backend/src/main/java/com/travelassistant/service/ai/AiTravelPlannerService.java`

当前问题：
- LLM 直接承担景点、餐饮、酒店和日程排布决策
- 后端只是做少量后处理

重构要求：
- LLM 只负责意图理解和文案解释
- itinerary skeleton 由后端确定性内核生成

### 餐饮多样性不足
文件：`backend/src/main/java/com/travelassistant/service/ai/AiTravelPlannerService.java`

当前问题：
- `diversifyFoodNames(...)` 与 `ensureFoodVarietyInDayPlans(...)` 只是线性轮换
- 缺少同店去重、同品类去重、地理贴近约束

### 前端地图曾依赖名称匹配
文件：`frontend/src/App.vue`

说明：
- 已修过地图只展示当天 schedule、减少名称误匹配
- 但从架构上讲，前端不应继续依赖名称 overlap 来对齐 itinerary 与 map
- 后续应改为后端直接给稳定 `candidateId + location`

## 重构目标架构

### A. 候选资源层
统一 scenic / hotel / food 为 `PlaceCandidate`

建议字段：
- `candidateId`
- `placeType`（SCENIC / HOTEL / FOOD）
- `sourceType`（AMAP / DB / MIXED）
- `city`
- `name`
- `normalizedName`
- `district`
- `businessArea`
- `location`
- `tags`
- `rating`
- `heat`
- `stayDurationHint`
- `priceInfo`
- `sourceConfidence`
- `geoConfidence`

### B. 价格可信度层
新增 `PriceInfo`

建议字段：
- `amountMin`
- `amountMax`
- `label`
- `confidence`
- `source`

`confidence` 枚举建议：
- `REAL`
- `ESTIMATED`
- `UNKNOWN`
- `FALLBACK`

要求：
- 未知价格不能再伪装成真实单值
- 前端预算要能区分“已确认 / 估算 / 待确认”

### C. 地理特征层
新增 `GeoFeatureService`

职责：
- 坐标补全
- district / businessArea 标准化
- travel time / distance matrix
- 景点、餐饮、酒店的区域聚类

### D. 排序与约束层
拆分：
- `ScenicRanker`
- `HotelRanker`
- `FoodRanker`
- `DiversityConstraintService`
- `RouteConstraintValidator`

### E. 日程生成内核
新增 `ItineraryPlannerCore`

目标：
- 先按 cluster 分天
- 同一天尽量一个主片区
- 餐饮插在景点簇附近
- 酒店作为多天锚点
- 多天避免同店 / 同吃法重复

### F. LLM 解释层
保留但降权：
- `NeedInterpreterService`
- `NarrativeGenerator`

LLM 不再自由返回 POI 名称主导 itinerary。
如后续仍需 LLM 参与选择，只允许基于 `candidateId`。

## 实施优先级

### Phase 0：冻结回归样例
先把以下 case 固化为测试：
- 景点与餐饮过远
- 多天重复同一家餐厅
- 连续多天同吃法
- 酒店价格全是 350
- 地图与当天行程不一致

### Phase 1：止血
- 去掉酒店 350 真值
- 给 ScheduleItem 增加 `candidateId` / `location`
- 前端地图逐步改为只按稳定字段渲染
- 同店餐饮全行程禁止重复

### Phase 2：统一候选层
- `PlaceCandidate`
- `PriceInfo`
- `CandidateRecallService`
- `CandidateNormalizeService`
- `GeoFeatureService` 初版

### Phase 3：重构 itinerary core
- `ScenicRanker`
- `HotelRanker`
- `FoodRanker`
- `DayClusterPlanner`
- `MealInsertionPlanner`
- `ItineraryPlannerCore`
- `ItineraryRepairService`

### Phase 4：LLM 降权
- LLM 仅负责需求解释与文案输出
- PromptBuilder 只描述 skeleton，不再放开让 LLM 决定底层资源

## Claude 与 Codex 协作分工

### Claude 更适合
- 设计模块边界
- 制定阶段计划
- 处理复杂约束与架构判断
- 做关键路径代码 review
- 对多文件改动做一致性把关

### Codex 更适合
- 拆分大文件
- 批量创建 DTO / model / mapper
- 机械重构 import / 构造器 / 字段迁移
- 补样板测试和 fixture
- 按明确任务清单推进子任务

## 建议协作方式

### 推荐模式：Claude 规划，Codex 执行子任务，Claude 复核
顺序：
1. Claude 输出阶段计划和子任务说明
2. Codex 执行一个明确子任务
3. Claude review 改动并补关键逻辑
4. 再进入下一子任务

## 给 Codex 的约束

1. **不要继续通过 prompt 修系统行为**，优先做确定性内核改造。
2. **不要再引入固定默认价格伪装真实价格**。
3. **不要新增基于名称 overlap 的前后端对齐逻辑**。
4. **所有 itinerary 行程项最终都应能追溯到稳定候选实体**。
5. **先写失败测试，再做实现**。
6. **每阶段只解决一个层次的问题，不要把候选层、规划层、前端展示层混成一次大改。**

## 自动协作桥

Codex 已新增本地协作脚本与说明：

- `docs/agent-automation.md`：Claude / Codex 自动协作说明
- `scripts/agent-send-claude.ps1`：把提示词投递到正在运行的 Claude Code 窗口
- `scripts/agent-start-claude-watcher.ps1`：启动后台 watcher，自动投递 `.agent/claude-request.md` 的新请求
- `scripts/agent-request-claude-review.ps1`：写入 Claude review 请求
- `scripts/agent-stop-claude-watcher.ps1`：停止后台 watcher
- `scripts/agent-claude-review-prompt.md`：Claude review 当前 Codex 改动的固定提示词

推荐循环：

1. Codex 完成一个明确子任务，并把改动摘要、测试命令、失败点写回本文件。
2. 首次启动后台 watcher：
   ```powershell
   .\scripts\agent-start-claude-watcher.ps1
   ```
3. Codex 需要 Claude review 时写入请求：
   ```powershell
   .\scripts\agent-request-claude-review.ps1
   ```
4. watcher 自动投递给 Claude Code。
5. Claude 读取本文件与 `git diff`，把 review 结果追加回本文件。
6. Codex 读取 Claude review，继续修复或进入下一任务。

注意：窗口投递依赖 Windows 当前窗口标题匹配，事实来源仍以本文件、`git diff` 和测试结果为准。

## 给 Claude/Codex 的共同测试要求

每个阶段至少覆盖：
- 单元测试：候选归一、价格语义、排序规则、约束判断
- 行为测试：多天餐饮不重复、路线更贴近、酒店价格不再全 350
- 回归测试：地图、列表、timeline 一致性

## 下一个建议执行点

优先从 **Phase 1 + Phase 2** 开始：
1. 去掉酒店固定 350
2. 引入 `PriceInfo`
3. 为 `ScheduleItem` 加 `candidateId` / `location`
4. 拆 `DestinationResourceService`
5. 建 `PlaceCandidate`

这几步完成后，后续 itinerary core 才有稳定地基。

## Codex Plan - 2026-06-11 22:22

当前协作模式切换为：**Codex 制定计划与审查，Claude 负责第一轮生产代码实现**。

Codex 已完成：
- 新增 RED 测试：`backend/src/test/java/com/travelassistant/service/PlanningRegressionTest.java`
- 保存 Claude 实现计划：`docs/superpowers/plans/2026-06-11-phase-1-stability-claude-implementation.md`
- 写入自动投递请求：`.agent/claude-request.md`

已确认 RED：

```powershell
cd backend
mvn -Dtest=PlanningRegressionTest test
```

当前失败点：
- `externalHotelWithoutCostIsNotFrozenAsDefault350Price`：外部酒店没有 cost 时仍被表示为真实 `350`
- `scheduleItemHasStableCandidateFieldsForMapTimelineAlignment`：`TravelPlanDto.ScheduleItem` 缺少 `candidateId/location/placeType`

交给 Claude 的实现范围：
- 修改 `Hotel`，增加 `priceLabel/priceConfidence`
- 修改 `TravelPlanDto.HotelRecommendation`，透出 `priceLabel/priceConfidence`
- 修改 `DestinationResourceService.searchHotels(...)`，移除酒店 `350` 伪价格 fallback
- 修改 `TravelPlanDto.ScheduleItem`，增加 `candidateId/location/placeType`
- 修改 `AiTravelPlannerService`，在确定性创建的 schedule item 中填充已知字段

限制：
- 不改前端
- 不做大规模重构
- 不引入完整 `PlaceCandidate`
- 不新增名称 overlap 对齐逻辑
- 不碰无关脏文件
- 不 commit

Claude 完成后应追加写回本文件；Codex 下一步读取 `HANDOFF.md` 与 `git diff`，执行审查。

## Claude Implementation - 2026-06-11 23:23

结论：DONE

修改文件：
- `backend/src/main/java/com/travelassistant/model/Hotel.java`
- `backend/src/main/java/com/travelassistant/dto/TravelPlanDto.java`
- `backend/src/main/java/com/travelassistant/service/DestinationResourceService.java`
- `backend/src/main/java/com/travelassistant/service/ai/AiTravelPlannerService.java`
- `.gitignore`
- `.claude/settings.local.json`

完成：
- 为 `Hotel` 增加 `priceLabel/priceConfidence`，并把无价格酒店标记为 `价格待确认 / UNKNOWN`。
- 移除 `DestinationResourceService.searchHotels(...)` 中酒店 `350` 伪价格 fallback，缺失价格不再伪装成真实值。
- 为 `TravelPlanDto.ScheduleItem` 增加 `candidateId/location/placeType`。
- 为 `TravelPlanDto.HotelRecommendation` 透出 `priceLabel/priceConfidence`。
- 在 `AiTravelPlannerService` 的确定性景点/餐饮 schedule item 创建路径中填充稳定字段。
- 本地协作自动化已落地到 `.claude/settings.local.json`，并忽略提交。

测试：
- `mvn -f backend/pom.xml -Dtest=PlanningRegressionTest test`：PASS
- `mvn -f backend/pom.xml "-Dtest=DestinationResourceServiceTest,AiTravelPlannerServiceTest" test`：PASS

需要 Codex 审查：
- `priceLabel/priceConfidence` 是否先以字符串落地，还是下一阶段直接升级为独立 `PriceInfo` 结构。
- `Food` 当前只补了 `placeType=FOOD`，未引入稳定 `candidateId/location`；下一阶段做统一候选层时应补齐。
