package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.client.LlmClient;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.scenicprice.service.ScenicTicketPriceViewMapper;
import com.travelassistant.scenicprice.service.ScenicTicketPriceViewMapper.ScenicTicketPriceView;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import com.travelassistant.service.ScenicNeedMatcher;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AiTravelPlannerService {
    private final ExternalInfoProperties properties;
    private final LlmClient llmClient;
    private final AiPlanPromptBuilder promptBuilder;
    private final AiPlanResponseParser responseParser;
    private final AiPlanValidator validator;
    private final ScenicTicketPriceViewMapper ticketPriceViewMapper;
    private final FoodRanker foodRanker;
    private final HotelRanker hotelRanker;
    private final DayClusterPlanner dayClusterPlanner;
    private final ItineraryPlannerCore itineraryPlannerCore;

    @org.springframework.beans.factory.annotation.Autowired
    public AiTravelPlannerService(ExternalInfoProperties properties,
                                  LlmClient llmClient,
                                  AiPlanPromptBuilder promptBuilder,
                                  AiPlanResponseParser responseParser,
                                  AiPlanValidator validator,
                                  ScenicTicketPriceViewMapper ticketPriceViewMapper,
                                  FoodRanker foodRanker,
                                  HotelRanker hotelRanker,
                                  DayClusterPlanner dayClusterPlanner,
                                  ItineraryPlannerCore itineraryPlannerCore) {
        this.properties = properties;
        this.llmClient = llmClient;
        this.promptBuilder = promptBuilder;
        this.responseParser = responseParser;
        this.validator = validator;
        this.ticketPriceViewMapper = ticketPriceViewMapper;
        this.foodRanker = foodRanker;
        this.hotelRanker = hotelRanker;
        this.dayClusterPlanner = dayClusterPlanner;
        this.itineraryPlannerCore = itineraryPlannerCore;
    }

    public TravelPlanDto generate(TravelRequestDto request, DestinationResources resources) {
        ensureReady(resources);
        String prompt = promptBuilder.build(request, resources);
        AiPlanResponse aiResponse;
        try {
            aiResponse = responseParser.parse(callLlm(request, prompt));
            validator.validate(aiResponse, resources, request.getDays());
        } catch (AiTravelPlanningException ex) {
            aiResponse = fallbackResponseFromCandidates(request, resources, ex.getMessage());
            validator.validate(aiResponse, resources, request.getDays());
        }
        return toTravelPlan(request, resources, aiResponse);
    }

    private void ensureReady(DestinationResources resources) {
        if (!properties.isEnabled() || (!properties.isLlmEnabled() && !properties.isMockEnabled())) {
            throw new AiTravelPlanningException("未启用 AI 行程规划：请在后端配置 external-info.llm-enabled=true 和真实大模型接口后重试。");
        }
        if (resources.getScenicSpots().isEmpty()) {
            throw new AiTravelPlanningException("当前目的地缺少真实景点候选数据，请先配置地图搜索或维护该城市景点数据。");
        }
    }

    private String callLlm(TravelRequestDto request, String prompt) {
        try {
            return llmClient.generateTravelPlan(request, prompt);
        } catch (RuntimeException ex) {
            throw new AiTravelPlanningException("AI 行程规划暂时不可用，请检查大模型 API Key、接口地址或后台 LLM 配置。", ex);
        }
    }

    private TravelPlanDto toTravelPlan(TravelRequestDto request, DestinationResources resources, AiPlanResponse aiResponse) {
        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle(valueOrDefault(aiResponse.getTitle(), request.getDestinationCity() + request.getDays() + "日AI旅行计划"));
        plan.setCity(request.getDestinationCity());
        plan.setDays(request.getDays());
        plan.setOverview(aiResponse.getOverview());
        plan.setUnderstoodNeeds(nullToList(aiResponse.getUnderstoodNeeds()));
        plan.setPlanningStrategy(aiResponse.getPlanningStrategy());
        List<ScenicSpot> requestedScenicSpots = ScenicNeedMatcher.requestedScenicSpots(request, resources.getScenicSpots());
        List<String> selectedScenicNames = prioritizeRequestedScenicNames(
                aiResponse.getSelectedScenicSpotNames(),
                requestedScenicSpots
        );
        List<String> selectedFoodNames = diversifyFoodNames(
                aiResponse.getSelectedFoodNames(),
                resources.getFoods(),
                request.getDays()
        );
        plan.setScenicSpots(toScenicRecommendations(selectedScenicNames, resources.getScenicSpots()));
        List<TravelPlanDto.DayPlan> dayPlans = ensureRequestedScenicInDayPlans(
                request,
                nullToList(aiResponse.getDayPlans()),
                requestedScenicSpots
        );
        ItineraryPlannerCore.PlannerResult plannerResult = itineraryPlannerCore.apply(
                request,
                dayPlans,
                aiResponse.getSelectedHotelNames(),
                selectedFoodNames,
                resources.getHotels(),
                resources.getFoods(),
                resources.getScenicSpots()
        );
        plan.setHotels(toHotelRecommendations(plannerResult.getHotelNames(), resources.getHotels()));
        plan.setFoods(toFoodRecommendations(plannerResult.getFoodNames(), resources.getFoods()));
        plan.setDayPlans(plannerResult.getDayPlans());
        plan.setBudgetItems(nullToList(aiResponse.getBudgetItems()));
        plan.setTips(new ArrayList<>(nullToList(aiResponse.getTips())));
        appendResourceTip(resources, plan);
        return plan;
    }

    private AiPlanResponse fallbackResponseFromCandidates(TravelRequestDto request,
                                                          DestinationResources resources,
                                                          String failureReason) {
        List<ScenicSpot> requestedScenicSpots = ScenicNeedMatcher.requestedScenicSpots(request, resources.getScenicSpots());
        List<String> scenicNames = fallbackScenicNames(request, resources, requestedScenicSpots);
        List<String> foodNames = diversifyFoodNames(List.of(), resources.getFoods(), request.getDays());
        List<String> hotelNames = resources.getHotels().stream()
                .map(Hotel::getName)
                .limit(1)
                .collect(Collectors.toList());

        AiPlanResponse response = new AiPlanResponse();
        response.setTitle(request.getDestinationCity() + request.getDays() + "日AI旅行计划");
        response.setOverview("已根据真实候选资源整理出可执行行程，优先保留用户补充需求和顺路安排。");
        response.setUnderstoodNeeds(fallbackUnderstoodNeeds(request));
        response.setPlanningStrategy("优先安排用户点名或高度相关景点，再结合同行人数、游玩节奏、候选停留时长和市内交通方式生成顺路行程。");
        response.setSelectedScenicSpotNames(scenicNames);
        response.setSelectedHotelNames(hotelNames);
        response.setSelectedFoodNames(foodNames);
        response.setDayPlans(fallbackDayPlans(request, resources, scenicNames, foodNames));
        response.setBudgetItems(fallbackBudgetItems(request, resources, scenicNames, hotelNames, foodNames));
        response.setTips(List.of(
                "大模型输出未能完整解析，本次已使用真实候选资源生成可执行行程。",
                "出发前请二次确认景区开放时间、预约要求、实时门票和餐厅营业状态。",
                "解析失败原因：" + valueOrDefault(failureReason, "未知")
        ));
        return response;
    }

    private List<String> fallbackScenicNames(TravelRequestDto request,
                                             DestinationResources resources,
                                             List<ScenicSpot> requestedScenicSpots) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (ScenicSpot spot : requestedScenicSpots) {
            names.add(spot.getName());
        }
        int targetCount = Math.min(resources.getScenicSpots().size(), Math.max(1, request.getDays() * 2));
        for (ScenicSpot spot : resources.getScenicSpots()) {
            if (names.size() >= targetCount) {
                break;
            }
            names.add(spot.getName());
        }
        return new ArrayList<>(names);
    }

    private List<String> fallbackUnderstoodNeeds(TravelRequestDto request) {
        if (StringUtils.hasText(request.getSpecialNeeds())) {
            return List.of(request.getSpecialNeeds().trim());
        }
        return List.of("已读取目的地、天数、人数、预算、交通方式和偏好。");
    }

    private List<TravelPlanDto.DayPlan> fallbackDayPlans(TravelRequestDto request,
                                                         DestinationResources resources,
                                                         List<String> scenicNames,
                                                         List<String> foodNames) {
        Map<String, ScenicSpot> scenicIndex = resources.getScenicSpots().stream()
                .collect(Collectors.toMap(ScenicSpot::getName, Function.identity(), (first, second) -> first));
        Map<String, Food> foodIndex = resources.getFoods().stream()
                .collect(Collectors.toMap(Food::getName, Function.identity(), (first, second) -> first));
        List<TravelPlanDto.DayPlan> dayPlans = new ArrayList<>();
        for (int day = 1; day <= request.getDays(); day++) {
            List<String> dayScenicNames = rotatingValues(scenicNames, (day - 1) * 2, 2);
            String lunchName = valueAt(foodNames, (day - 1) * 2, "");
            String dinnerName = valueAt(foodNames, (day - 1) * 2 + 1, "");
            if (dinnerName.equals(lunchName)) {
                dinnerName = firstDifferent(foodNames, lunchName);
            }

            List<TravelPlanDto.ScheduleItem> schedule = new ArrayList<>();
            if (!dayScenicNames.isEmpty() && scenicIndex.containsKey(dayScenicNames.get(0))) {
                ScenicSpot scenic = scenicIndex.get(dayScenicNames.get(0));
                schedule.add(scenicScheduleItem(request, scenic, initialTime(request, "FIRST_SCENIC"),
                        scenicDescription(request, scenic, dayScenicNames.get(0), 0)));
            }
            if (StringUtils.hasText(lunchName) && foodIndex.containsKey(lunchName)) {
                Food food = foodIndex.get(lunchName);
                schedule.add(foodScheduleItem(request, food, initialTime(request, "LUNCH"),
                        foodDescription(food, "午餐")));
            }
            if (dayScenicNames.size() > 1 && scenicIndex.containsKey(dayScenicNames.get(1))) {
                ScenicSpot scenic = scenicIndex.get(dayScenicNames.get(1));
                schedule.add(scenicScheduleItem(request, scenic, initialTime(request, "SECOND_SCENIC"),
                        scenicDescription(request, scenic, dayScenicNames.get(1), 1)));
            }
            if (StringUtils.hasText(dinnerName) && foodIndex.containsKey(dinnerName)) {
                Food food = foodIndex.get(dinnerName);
                schedule.add(foodScheduleItem(request, food, initialTime(request, "DINNER"),
                        foodDescription(food, "晚餐")));
            }

            TravelPlanDto.DayPlan dayPlan = new TravelPlanDto.DayPlan();
            dayPlan.setDay(day);
            dayPlan.setTheme(dayTheme(request, day, schedule));
            dayPlan.setRouteSummary(schedule.stream()
                    .map(TravelPlanDto.ScheduleItem::getTitle)
                    .collect(Collectors.joining(" -> ")));
            dayPlan.setSchedule(schedule);
            dayPlans.add(dayPlan);
        }
        return dayPlans;
    }

    private TravelPlanDto.ScheduleItem scenicScheduleItem(TravelRequestDto request,
                                                          ScenicSpot spot,
                                                          String time,
                                                          String description) {
        ScenicTicketPriceView ticketView = ticketPriceViewMapper.toView(spot);
        TravelPlanDto.ScheduleItem item = new TravelPlanDto.ScheduleItem();
        item.setTime(time);
        item.setTitle(spot.getName());
        item.setDescription(description);
        item.setTransport(StringUtils.hasText(request.getCityTransport()) ? request.getCityTransport() : "市内交通");
        item.setCostHint(ticketView.getTicketPriceLabel());
        item.setCandidateId(firstNonBlank(spot.getExternalPoiId(), "scenic:" + normalize(spot.getCity()) + ":" + normalize(spot.getName())));
        item.setLocation(spot.getLocation());
        item.setPlaceType("SCENIC");
        return item;
    }

    private TravelPlanDto.ScheduleItem foodScheduleItem(TravelRequestDto request,
                                                        Food food,
                                                        String time,
                                                        String description) {
        TravelPlanDto.ScheduleItem item = new TravelPlanDto.ScheduleItem();
        item.setTime(time);
        item.setTitle(food.getName());
        item.setDescription(description);
        item.setTransport(StringUtils.hasText(request.getCityTransport()) ? request.getCityTransport() : "市内交通");
        item.setCostHint(food.getAveragePrice() > 0 ? "人均 " + food.getAveragePrice() + " 元" : "人均待确认");
        item.setCandidateId(firstNonBlank(food.getExternalPoiId(), "food:" + normalize(food.getCity()) + ":" + normalize(food.getName())));
        item.setLocation(food.getLocation());
        item.setPlaceType("FOOD");
        return item;
    }

    private List<TravelPlanDto.BudgetItem> fallbackBudgetItems(TravelRequestDto request,
                                                               DestinationResources resources,
                                                               List<String> scenicNames,
                                                               List<String> hotelNames,
                                                               List<String> foodNames) {
        int peopleCount = Math.max(1, request.getPeopleCount());
        Set<String> selectedScenicNames = new LinkedHashSet<>(nullToList(scenicNames));
        int ticketAmount = resources.getScenicSpots().stream()
                .filter(spot -> selectedScenicNames.isEmpty() || selectedScenicNames.contains(spot.getName()))
                .mapToInt(ScenicSpot::getTicketPrice)
                .filter(price -> price > 0)
                .sum() * peopleCount;
        Set<String> selectedHotelNames = new LinkedHashSet<>(nullToList(hotelNames));
        int roomCount = Math.max(1, (peopleCount + 1) / 2);
        int nights = Math.max(0, request.getDays() - 1);
        int hotelAmount = resources.getHotels().stream()
                .filter(hotel -> selectedHotelNames.isEmpty() || selectedHotelNames.contains(hotel.getName()))
                .findFirst()
                .map(Hotel::getPricePerNight)
                .orElse(0) * nights * roomCount;
        Map<String, Food> foodIndex = resources.getFoods().stream()
                .collect(Collectors.toMap(Food::getName, Function.identity(), (first, second) -> first));
        int foodAmount = foodNames.stream()
                .filter(foodIndex::containsKey)
                .map(foodIndex::get)
                .mapToInt(Food::getAveragePrice)
                .sum() * peopleCount;
        int transportAmount = cityTransportBudget(request, peopleCount);
        return List.of(
                budgetItem("门票体验", ticketAmount, "按候选景点已知门票估算；未知门票请以官方渠道为准。"),
                budgetItem("住宿", hotelAmount, "按候选酒店价格、出行人数和住宿晚数估算。"),
                budgetItem("餐饮", foodAmount, "按每天午晚餐候选餐厅人均价格估算。"),
                budgetItem("市内交通", transportAmount, "按用户选择的市内通行方式和出行天数预留。")
        );
    }

    private String initialTime(TravelRequestDto request, String slot) {
        int start = dayStartMinute(request);
        int minute;
        switch (slot) {
            case "LUNCH":
                minute = Math.max(11 * 60 + 30, start + 180);
                break;
            case "SECOND_SCENIC":
                minute = Math.max(14 * 60, start + 300);
                break;
            case "DINNER":
                minute = Math.max(18 * 60, start + 510);
                break;
            case "FIRST_SCENIC":
            default:
                minute = start;
                break;
        }
        return formatMinute(roundToFiveMinutes(minute));
    }

    private int dayStartMinute(TravelRequestDto request) {
        String text = normalize(request.getTravelStyle()) + normalize(request.getPeopleType()) + normalize(request.getSpecialNeeds());
        if (containsAny(text, "慢", "休闲", "老人", "小孩", "亲子", "少走路", "午休", "不赶")) {
            return 10 * 60;
        }
        if (containsAny(text, "特种兵", "紧凑", "高强度", "多玩", "赶")) {
            return 8 * 60 + 30;
        }
        return 9 * 60;
    }

    private String scenicDescription(TravelRequestDto request, ScenicSpot spot, String selectedName, int slotIndex) {
        StringBuilder description = new StringBuilder();
        if (ScenicNeedMatcher.requestedScenicSpots(request, List.of(spot)).stream()
                .anyMatch(requested -> requested.getName().equals(selectedName))) {
            description.append("按你的补充需求优先安排。");
        }
        if (StringUtils.hasText(spot.getReason())) {
            description.append(spot.getReason());
        } else {
            description.append(slotIndex == 0 ? "作为当天核心景点安排。" : "与当天路线顺路组合，减少折返。");
        }
        if (spot.getSuggestedHours() > 0) {
            description.append("建议预留 ").append(spot.getSuggestedHours()).append(" 小时。");
        }
        return description.toString();
    }

    private String foodDescription(Food food, String mealSlot) {
        if (StringUtils.hasText(food.getReason())) {
            return mealSlot + "安排：" + food.getReason();
        }
        return mealSlot + "安排在 " + valueOrDefault(food.getArea(), "顺路片区") + "，出发前确认营业时间。";
    }

    private String dayTheme(TravelRequestDto request, int day, List<TravelPlanDto.ScheduleItem> schedule) {
        String firstPlace = schedule.isEmpty() ? request.getDestinationCity() : schedule.get(0).getTitle();
        String pace = StringUtils.hasText(request.getTravelStyle()) ? request.getTravelStyle() : "顺路";
        return "第" + day + "天：" + firstPlace + "周边" + pace + "路线";
    }

    private int cityTransportBudget(TravelRequestDto request, int peopleCount) {
        int days = Math.max(1, request.getDays());
        String transport = normalize(request.getCityTransport());
        if (containsAny(transport, "步行", "走路")) {
            return 10 * peopleCount * days;
        }
        if (containsAny(transport, "打车", "出租", "网约车", "自驾")) {
            int carCount = Math.max(1, (peopleCount + 3) / 4);
            return 100 * carCount * days;
        }
        if (containsAny(transport, "地铁", "公交", "公共交通")) {
            return 30 * peopleCount * days;
        }
        return 40 * peopleCount * days;
    }

    private int roundToFiveMinutes(int minute) {
        return ((minute + 4) / 5) * 5;
    }

    private String formatMinute(int minute) {
        int safeMinute = Math.max(0, Math.min(23 * 60 + 59, minute));
        return String.format("%02d:%02d", safeMinute / 60, safeMinute % 60);
    }

    private boolean containsAny(String text, String... keywords) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private TravelPlanDto.BudgetItem budgetItem(String name, int amount, String description) {
        TravelPlanDto.BudgetItem item = new TravelPlanDto.BudgetItem();
        item.setName(name);
        item.setAmount(Math.max(0, amount));
        item.setDescription(description);
        return item;
    }

    private List<String> rotatingValues(List<String> values, int startIndex, int count) {
        if (values == null || values.isEmpty() || count <= 0) {
            return List.of();
        }
        List<String> selected = new ArrayList<>();
        int targetCount = Math.min(count, values.size());
        for (int offset = 0; offset < values.size() && selected.size() < targetCount; offset++) {
            String value = values.get(Math.floorMod(startIndex + offset, values.size()));
            if (StringUtils.hasText(value) && !selected.contains(value)) {
                selected.add(value);
            }
        }
        return selected;
    }

    private String valueAt(List<String> values, int index, String fallback) {
        if (values == null || values.isEmpty()) {
            return fallback;
        }
        return values.get(Math.floorMod(index, values.size()));
    }

    private String firstDifferent(List<String> values, String current) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (StringUtils.hasText(value) && !value.equals(current)) {
                return value;
            }
        }
        return "";
    }

    private List<String> prioritizeRequestedScenicNames(List<String> selectedNames, List<ScenicSpot> requestedScenicSpots) {
        Set<String> names = new LinkedHashSet<>();
        for (ScenicSpot spot : requestedScenicSpots) {
            names.add(spot.getName());
        }
        for (String name : nullToList(selectedNames)) {
            if (StringUtils.hasText(name)) {
                names.add(name.trim());
            }
        }
        return new ArrayList<>(names);
    }

    private List<String> diversifyFoodNames(List<String> selectedNames, List<Food> candidates, int days) {
        Map<String, Food> index = candidates.stream()
                .collect(Collectors.toMap(Food::getName, Function.identity(), (first, second) -> first));
        Set<String> names = new LinkedHashSet<>();
        for (String name : nullToList(selectedNames)) {
            String trimmed = name == null ? "" : name.trim();
            if (index.containsKey(trimmed)) {
                names.add(trimmed);
            }
        }

        // 候选充足时按午餐和晚餐补齐，避免两天行程只展示两种美食。
        int targetCount = Math.min(candidates.size(), Math.max(1, days * 2));
        for (Food food : candidates) {
            if (names.size() >= targetCount) {
                break;
            }
            names.add(food.getName());
        }
        return new ArrayList<>(names);
    }

    private List<TravelPlanDto.DayPlan> ensureRequestedScenicInDayPlans(TravelRequestDto request,
                                                                        List<TravelPlanDto.DayPlan> dayPlans,
                                                                        List<ScenicSpot> requestedScenicSpots) {
        if (dayPlans.isEmpty() || requestedScenicSpots.isEmpty()) {
            return dayPlans;
        }
        List<TravelPlanDto.DayPlan> adjustedPlans = new ArrayList<>(dayPlans);
        TravelPlanDto.DayPlan firstDay = adjustedPlans.get(0);
        if (firstDay.getSchedule() == null) {
            firstDay.setSchedule(new ArrayList<>());
        }
        int insertIndex = 0;
        for (ScenicSpot spot : requestedScenicSpots) {
            if (!dayPlansMentionSpot(adjustedPlans, spot)) {
                firstDay.getSchedule().add(insertIndex++, requestedScheduleItem(request, spot));
            }
        }
        return adjustedPlans;
    }

    private boolean dayPlansMentionSpot(List<TravelPlanDto.DayPlan> dayPlans, ScenicSpot spot) {
        String spotName = normalize(spot.getName());
        if (!StringUtils.hasText(spotName)) {
            return false;
        }
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            for (TravelPlanDto.ScheduleItem item : nullToList(dayPlan.getSchedule())) {
                String title = normalize(item.getTitle());
                if (StringUtils.hasText(title) && (title.contains(spotName) || spotName.contains(title))) {
                    return true;
                }
            }
        }
        return false;
    }

    private TravelPlanDto.ScheduleItem requestedScheduleItem(TravelRequestDto request, ScenicSpot spot) {
        ScenicTicketPriceView ticketView = ticketPriceViewMapper.toView(spot);
        TravelPlanDto.ScheduleItem item = new TravelPlanDto.ScheduleItem();
        item.setTime(initialTime(request, "FIRST_SCENIC"));
        item.setTitle(spot.getName());
        item.setDescription(scenicDescription(request, spot, spot.getName(), 0));
        item.setTransport(StringUtils.hasText(request.getCityTransport()) ? request.getCityTransport() : "市内交通");
        item.setCostHint(ticketView.getTicketPriceLabel());
        item.setCandidateId(spot.getExternalPoiId());
        item.setLocation(spot.getLocation());
        item.setPlaceType("SCENIC");
        return item;
    }

    private List<TravelPlanDto.ScenicRecommendation> toScenicRecommendations(List<String> selectedNames, List<ScenicSpot> candidates) {
        Map<String, ScenicSpot> index = candidates.stream()
                .collect(Collectors.toMap(ScenicSpot::getName, Function.identity(), (first, second) -> first));
        return nullToList(selectedNames).stream()
                .map(String::trim)
                .filter(index::containsKey)
                .map(name -> toScenicRecommendation(index.get(name)))
                .collect(Collectors.toList());
    }

    private List<TravelPlanDto.HotelRecommendation> toHotelRecommendations(List<String> selectedNames, List<Hotel> candidates) {
        Map<String, Hotel> index = candidates.stream()
                .collect(Collectors.toMap(Hotel::getName, Function.identity(), (first, second) -> first));
        return nullToList(selectedNames).stream()
                .map(String::trim)
                .filter(index::containsKey)
                .map(name -> toHotelRecommendation(index.get(name)))
                .collect(Collectors.toList());
    }

    private List<TravelPlanDto.FoodRecommendation> toFoodRecommendations(List<String> selectedNames, List<Food> candidates) {
        Map<String, Food> index = candidates.stream()
                .collect(Collectors.toMap(Food::getName, Function.identity(), (first, second) -> first));
        return nullToList(selectedNames).stream()
                .map(String::trim)
                .filter(index::containsKey)
                .map(name -> toFoodRecommendation(index.get(name)))
                .collect(Collectors.toList());
    }

    private TravelPlanDto.ScenicRecommendation toScenicRecommendation(ScenicSpot spot) {
        ScenicTicketPriceView ticketView = ticketPriceViewMapper.toView(spot);
        TravelPlanDto.ScenicRecommendation item = new TravelPlanDto.ScenicRecommendation();
        item.setName(spot.getName());
        item.setType(spot.getType());
        item.setTags(spot.getTags());
        item.setAddress(spot.getAddress());
        item.setLocation(spot.getLocation());
        item.setTicketPrice(ticketView.getTicketPrice());
        item.setTicketPriceKnown(ticketView.isTicketPriceKnown());
        item.setTicketPriceLabel(ticketView.getTicketPriceLabel());
        item.setRating(spot.getRating());
        item.setSuggestedHours(spot.getSuggestedHours());
        item.setReason(spot.getReason());
        item.setScore(Math.round(spot.getRating() * 20 * 100.0) / 100.0);
        return item;
    }

    private TravelPlanDto.HotelRecommendation toHotelRecommendation(Hotel hotel) {
        TravelPlanDto.HotelRecommendation item = new TravelPlanDto.HotelRecommendation();
        item.setName(hotel.getName());
        item.setArea(hotel.getArea());
        item.setLevel(hotel.getLevel());
        item.setPricePerNight(hotel.getPricePerNight());
        item.setLocation(hotel.getLocation());
        item.setPriceLabel(hotel.getPriceLabel());
        item.setPriceConfidence(hotel.getPriceConfidence());
        item.setRating(hotel.getRating());
        item.setReason(hotel.getReason());
        return item;
    }

    private TravelPlanDto.FoodRecommendation toFoodRecommendation(Food food) {
        TravelPlanDto.FoodRecommendation item = new TravelPlanDto.FoodRecommendation();
        item.setName(food.getName());
        item.setArea(food.getArea());
        item.setLocation(food.getLocation());
        item.setTaste(food.getTaste());
        item.setAveragePrice(food.getAveragePrice());
        item.setReason(food.getReason());
        return item;
    }

    private void appendResourceTip(DestinationResources resources, TravelPlanDto plan) {
        if (resources.isUsedExternalSearch()) {
            plan.getTips().add("本次候选资源包含地图 POI 搜索结果，出发前请二次确认开放时间、预约和实时价格。");
        }
        if (resources.getHotels().isEmpty()) {
            plan.getTips().add("当前缺少酒店候选数据，AI 未选择具体酒店，请补充酒店数据或开启地图搜索。");
        }
        if (resources.getFoods().isEmpty()) {
            plan.getTips().add("当前缺少美食候选数据，AI 未选择具体餐厅，请补充美食数据或开启地图搜索。");
        }
    }

    private String valueOrDefault(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String firstNonBlank(String first, String fallback) {
        return StringUtils.hasText(first) ? first : fallback;
    }

    private String normalize(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").trim();
    }

    private <T> List<T> nullToList(List<T> value) {
        return value == null ? List.of() : value;
    }
}
