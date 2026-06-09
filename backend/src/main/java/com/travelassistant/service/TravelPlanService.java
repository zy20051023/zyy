package com.travelassistant.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.client.LlmClient;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.ExternalInfoDto;
import com.travelassistant.external.dto.LlmPlanTextDto;
import com.travelassistant.external.service.ExternalInfoService;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TravelPlanService {
    private final ScenicSpotRepository scenicSpotRepository;
    private final HotelRepository hotelRepository;
    private final FoodRepository foodRepository;
    private final ExternalInfoService externalInfoService;
    private final ExternalInfoProperties externalInfoProperties;
    private final LlmClient llmClient;
    private final DestinationResourceService destinationResourceService;

    public TravelPlanService(ScenicSpotRepository scenicSpotRepository,
                             HotelRepository hotelRepository,
                             FoodRepository foodRepository,
                             ExternalInfoService externalInfoService,
                             ExternalInfoProperties externalInfoProperties,
                             LlmClient llmClient,
                             DestinationResourceService destinationResourceService) {
        this.scenicSpotRepository = scenicSpotRepository;
        this.hotelRepository = hotelRepository;
        this.foodRepository = foodRepository;
        this.externalInfoService = externalInfoService;
        this.externalInfoProperties = externalInfoProperties;
        this.llmClient = llmClient;
        this.destinationResourceService = destinationResourceService;
    }

    public TravelPlanDto generate(TravelRequestDto request) {
        // 本地数据库优先；目标城市缺少本地数据时，尝试使用外部搜索补全真实 POI。
        DestinationResources resources = destinationResourceService.load(request);
        List<TravelPlanDto.ScenicRecommendation> selectedSpots = recommendScenicSpots(request, resources);
        List<TravelPlanDto.HotelRecommendation> selectedHotels = recommendHotels(request, resources);
        List<TravelPlanDto.FoodRecommendation> selectedFoods = recommendFoods(request, resources);
        ExternalInfoDto externalInfo = externalInfoService.enrich(request, selectedSpots);

        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle(request.getDestinationCity() + request.getDays() + "日智能旅行计划");
        plan.setCity(request.getDestinationCity());
        plan.setDays(request.getDays());
        plan.setOverview(buildOverview(request, selectedSpots, selectedHotels, externalInfo));
        plan.setScenicSpots(selectedSpots);
        plan.setHotels(selectedHotels);
        plan.setFoods(selectedFoods);
        plan.setDayPlans(buildDayPlans(request, selectedSpots, selectedFoods));
        plan.setBudgetItems(buildBudget(request, selectedSpots, selectedHotels, selectedFoods));
        plan.setTips(buildTips(request, externalInfo));
        addResourceTips(request, resources, plan);
        plan.setExternalInfo(externalInfo);
        applyLlmEnhancement(request, plan);
        return plan;
    }

    public Map<String, List<String>> getOptions() {
        Map<String, List<String>> options = new HashMap<>();
        List<String> cities = scenicSpotRepository.findDistinctCities();
        options.put("cities", cities.isEmpty() ? List.of("成都", "重庆", "北京", "厦门", "杭州") : cities);
        options.put("peopleTypes", List.of("个人", "情侣", "家庭", "朋友", "团队"));
        options.put("arrivalTransports", List.of("飞机", "高铁", "火车", "自驾", "长途汽车"));
        options.put("cityTransports", List.of("地铁公交", "打车", "自驾", "步行优先", "少换乘"));
        options.put("travelStyles", List.of("特种兵式", "普通节奏", "慢节奏", "深度游", "省钱优先", "舒适优先"));
        options.put("scenicPreferences", List.of("自然风景", "历史文化", "博物馆", "亲子", "拍照打卡", "夜景", "休闲娱乐", "购物", "美食"));
        options.put("foodPreferences", List.of("本地特色", "清淡", "辣味", "小吃", "网红餐厅", "性价比高"));
        options.put("hotelPreferences", List.of("经济型", "舒适型", "高端型", "民宿", "靠近景区", "靠近地铁"));
        return options;
    }

    private List<TravelPlanDto.ScenicRecommendation> recommendScenicSpots(TravelRequestDto request, DestinationResources resources) {
        List<ScenicSpot> citySpots = resources.getScenicSpots();
        if (citySpots.isEmpty()) {
            return List.of();
        }

        int targetCount = Math.min(citySpots.size(), Math.max(4, request.getDays() * 2));
        BigDecimal perPersonBudget = request.getBudget()
                .divide(BigDecimal.valueOf(Math.max(1, request.getPeopleCount())), 2, RoundingMode.HALF_UP);

        return citySpots.stream()
                .map(spot -> toScenicRecommendation(spot, calculateScore(spot, request, perPersonBudget)))
                .sorted(Comparator.comparing(TravelPlanDto.ScenicRecommendation::getScore).reversed())
                .limit(targetCount)
                .collect(Collectors.toList());
    }

    private List<TravelPlanDto.HotelRecommendation> recommendHotels(TravelRequestDto request, DestinationResources resources) {
        List<Hotel> cityHotels = resources.getHotels();
        if (cityHotels.isEmpty()) {
            return List.of();
        }

        BigDecimal nightlyBudget = request.getBudget()
                .multiply(BigDecimal.valueOf(0.28))
                .divide(BigDecimal.valueOf(Math.max(1, request.getDays() - 1)), 2, RoundingMode.HALF_UP);

        return cityHotels.stream()
                .sorted(Comparator
                        .comparing((Hotel hotel) -> Math.abs(hotel.getPricePerNight() - nightlyBudget.intValue()))
                        .thenComparing(Hotel::getRating, Comparator.reverseOrder()))
                .limit(3)
                .map(this::toHotelRecommendation)
                .collect(Collectors.toList());
    }

    private List<TravelPlanDto.FoodRecommendation> recommendFoods(TravelRequestDto request, DestinationResources resources) {
        List<Food> cityFoods = resources.getFoods();
        if (cityFoods.isEmpty()) {
            return List.of();
        }

        return cityFoods.stream()
                .sorted(Comparator
                        .comparing((Food food) -> food.getTaste().contains(request.getFoodPreference()) ? 0 : 1)
                        .thenComparing(Food::getAveragePrice))
                .limit(5)
                .map(this::toFoodRecommendation)
                .collect(Collectors.toList());
    }

    private double calculateScore(ScenicSpot spot, TravelRequestDto request, BigDecimal perPersonBudget) {
        // 推荐分数由兴趣、评分、预算和热度组成，后续可替换为更复杂的推荐模型。
        double interestScore = 0.45;
        for (String preference : request.getScenicPreferences()) {
            if (spot.getTags().contains(preference) || spot.getType().contains(preference)) {
                interestScore += 0.18;
            }
        }
        interestScore = Math.min(1.0, interestScore);
        double ratingScore = spot.getRating() / 5.0;
        double budgetScore = BigDecimal.valueOf(spot.getTicketPrice())
                .compareTo(perPersonBudget.multiply(BigDecimal.valueOf(0.08))) <= 0 ? 1.0 : 0.68;
        double heatScore = spot.getHeat() / 100.0;
        return round(interestScore * 40 + ratingScore * 25 + budgetScore * 20 + heatScore * 15);
    }

    private TravelPlanDto.ScenicRecommendation toScenicRecommendation(ScenicSpot spot, double score) {
        TravelPlanDto.ScenicRecommendation item = new TravelPlanDto.ScenicRecommendation();
        item.setName(spot.getName());
        item.setType(spot.getType());
        item.setTags(spot.getTags());
        item.setAddress(spot.getAddress());
        item.setLocation(spot.getLocation());
        item.setTicketPrice(spot.getTicketPrice());
        item.setRating(spot.getRating());
        item.setSuggestedHours(spot.getSuggestedHours());
        item.setReason(spot.getReason());
        item.setScore(score);
        return item;
    }

    private TravelPlanDto.HotelRecommendation toHotelRecommendation(Hotel hotel) {
        TravelPlanDto.HotelRecommendation item = new TravelPlanDto.HotelRecommendation();
        item.setName(hotel.getName());
        item.setArea(hotel.getArea());
        item.setLevel(hotel.getLevel());
        item.setPricePerNight(hotel.getPricePerNight());
        item.setRating(hotel.getRating());
        item.setReason(hotel.getReason());
        return item;
    }

    private TravelPlanDto.FoodRecommendation toFoodRecommendation(Food food) {
        TravelPlanDto.FoodRecommendation item = new TravelPlanDto.FoodRecommendation();
        item.setName(food.getName());
        item.setArea(food.getArea());
        item.setTaste(food.getTaste());
        item.setAveragePrice(food.getAveragePrice());
        item.setReason(food.getReason());
        return item;
    }

    private List<TravelPlanDto.DayPlan> buildDayPlans(TravelRequestDto request,
                                                       List<TravelPlanDto.ScenicRecommendation> spots,
                                                       List<TravelPlanDto.FoodRecommendation> foods) {
        List<TravelPlanDto.DayPlan> dayPlans = new ArrayList<>();
        if (spots.isEmpty()) {
            for (int day = 1; day <= request.getDays(); day++) {
                TravelPlanDto.DayPlan dayPlan = new TravelPlanDto.DayPlan();
                dayPlan.setDay(day);
                dayPlan.setTheme("等待补充真实目的地数据");
                dayPlan.setRouteSummary("当前缺少" + request.getDestinationCity() + "真实景点数据，暂不生成虚假路线。");
                dayPlan.getSchedule().add(schedule("09:00", "补充目的地数据",
                        "请在后台维护" + request.getDestinationCity() + "景点、酒店、美食，或配置高德 Web 服务 Key 后重新生成。",
                        request.getCityTransport(), "待真实数据确认"));
                dayPlans.add(dayPlan);
            }
            return dayPlans;
        }
        int spotIndex = 0;
        for (int day = 1; day <= request.getDays(); day++) {
            // 当前按“每天上午一个核心点、下午一个核心点、晚上轻活动”的节奏生成。
            TravelPlanDto.DayPlan dayPlan = new TravelPlanDto.DayPlan();
            dayPlan.setDay(day);
            dayPlan.setTheme(day == 1 ? "抵达适应与城市初印象" : "核心景点与在地体验");

            TravelPlanDto.ScenicRecommendation morning = spots.get(spotIndex % spots.size());
            spotIndex++;
            TravelPlanDto.ScenicRecommendation afternoon = spots.get(spotIndex % spots.size());
            spotIndex++;
            TravelPlanDto.FoodRecommendation lunch = foods.isEmpty() ? null : foods.get((day - 1) % foods.size());
            TravelPlanDto.FoodRecommendation dinner = foods.isEmpty() ? null : foods.get(day % foods.size());

            dayPlan.getSchedule().add(schedule("09:00", day == 1 ? "抵达" + request.getDestinationCity() : "酒店出发",
                    day == 1 ? "根据" + request.getArrivalTransport() + "到达时间，先前往酒店寄存行李。" : "早餐后从酒店出发，开始当天行程。",
                    request.getCityTransport(), "预留交通和寄存时间"));
            dayPlan.getSchedule().add(schedule("10:30", morning.getName(),
                    morning.getReason() + "，建议游玩 " + morning.getSuggestedHours() + " 小时。",
                    request.getCityTransport(), "门票约 " + morning.getTicketPrice() + " 元/人"));
            dayPlan.getSchedule().add(schedule("12:30", lunch == null ? "午餐" : lunch.getName(),
                    lunch == null ? "选择景点附近餐厅，避免绕路。" : lunch.getReason(),
                    "步行或短途打车", lunch == null ? "按实际消费" : "人均约 " + lunch.getAveragePrice() + " 元"));
            dayPlan.getSchedule().add(schedule("14:30", afternoon.getName(),
                    afternoon.getReason() + "，下午安排更利于控制体力和节奏。",
                    request.getCityTransport(), "门票约 " + afternoon.getTicketPrice() + " 元/人"));
            dayPlan.getSchedule().add(schedule("18:30", dinner == null ? "晚餐" : dinner.getName(),
                    dinner == null ? "晚餐建议选择住宿区域附近，减少夜间交通成本。" : dinner.getReason(),
                    "步行或短途打车", dinner == null ? "按实际消费" : "人均约 " + dinner.getAveragePrice() + " 元"));
            dayPlan.getSchedule().add(schedule("20:00", "夜间休闲",
                    "可选择商圈、夜景或返回酒店休息。若同行有老人小孩，建议减少夜间排队项目。",
                    request.getCityTransport(), "根据体力灵活调整"));
            dayPlan.setRouteSummary(morning.getName() + " -> 午餐 -> " + afternoon.getName() + " -> 晚餐/夜间休闲");
            dayPlans.add(dayPlan);
        }
        return dayPlans;
    }

    private TravelPlanDto.ScheduleItem schedule(String time, String title, String description, String transport, String costHint) {
        TravelPlanDto.ScheduleItem item = new TravelPlanDto.ScheduleItem();
        item.setTime(time);
        item.setTitle(title);
        item.setDescription(description);
        item.setTransport(transport);
        item.setCostHint(costHint);
        return item;
    }

    private List<TravelPlanDto.BudgetItem> buildBudget(TravelRequestDto request,
                                                        List<TravelPlanDto.ScenicRecommendation> spots,
                                                        List<TravelPlanDto.HotelRecommendation> hotels,
                                                        List<TravelPlanDto.FoodRecommendation> foods) {
        int total = request.getBudget().intValue();
        List<TravelPlanDto.BudgetItem> items = new ArrayList<>();
        int transport = (int) (total * 0.25);
        int hotel = estimateHotelBudget(request, hotels);
        int food = estimateFoodBudget(request, foods);
        int ticket = estimateTicketBudget(request, spots);
        int reserved = Math.max(0, total - transport - hotel - food - ticket);
        items.add(budget("大交通", transport, "往返" + request.getArrivalTransport() + "预估费用"));
        items.add(budget("住宿", hotel, request.getHotelPreference() + "住宿预算"));
        items.add(budget("餐饮", food, request.getFoodPreference() + "餐饮和小吃预算"));
        items.add(budget("门票体验", ticket, ticket == 0 ? "当前推荐景点门票合计为 0 元" : "按已推荐景点门票估算"));
        items.add(budget("备用金", reserved, "打车、临时购物和突发情况"));
        return items;
    }

    private int estimateHotelBudget(TravelRequestDto request, List<TravelPlanDto.HotelRecommendation> hotels) {
        if (hotels.isEmpty()) {
            return (int) (request.getBudget().intValue() * 0.28);
        }
        int nights = Math.max(1, request.getDays() - 1);
        int nightlyPrice = hotels.get(0).getPricePerNight();
        return nightlyPrice * nights;
    }

    private int estimateFoodBudget(TravelRequestDto request, List<TravelPlanDto.FoodRecommendation> foods) {
        if (foods.isEmpty()) {
            return (int) (request.getBudget().intValue() * 0.22);
        }
        double averageMealPrice = foods.stream()
                .mapToInt(TravelPlanDto.FoodRecommendation::getAveragePrice)
                .average()
                .orElse(0);
        int plannedMeals = Math.max(1, request.getDays() * 2);
        return (int) Math.round(averageMealPrice * plannedMeals * request.getPeopleCount());
    }

    private int estimateTicketBudget(TravelRequestDto request, List<TravelPlanDto.ScenicRecommendation> spots) {
        return spots.stream()
                .mapToInt(TravelPlanDto.ScenicRecommendation::getTicketPrice)
                .sum() * request.getPeopleCount();
    }

    private TravelPlanDto.BudgetItem budget(String name, int amount, String description) {
        TravelPlanDto.BudgetItem item = new TravelPlanDto.BudgetItem();
        item.setName(name);
        item.setAmount(amount);
        item.setDescription(description);
        return item;
    }

    private List<String> buildTips(TravelRequestDto request, ExternalInfoDto externalInfo) {
        List<String> tips = new ArrayList<>();
        if (externalInfo.getWeatherSummary() != null) {
            tips.add("天气与穿衣：" + externalInfo.getWeatherSummary());
        } else {
            tips.add("穿衣建议：出发前一天查看实时天气，夏季准备防晒和透气衣物，春秋建议带薄外套。");
        }
        tips.add("交通建议：你选择的是" + request.getCityTransport() + "，每天路线已尽量按少绕路原则安排。");
        tips.add("预算建议：总预算为 " + request.getBudget().intValue() + " 元，建议每天记录餐饮和交通支出，避免后半程超支。");
        tips.add("购票建议：热门景点建议提前预约，节假日尽量选择上午时段入园。");
        if (request.getSpecialNeeds() != null && !request.getSpecialNeeds().isBlank()) {
            tips.add("特殊需求提醒：" + request.getSpecialNeeds() + "，行程中应保留更多休息和机动时间。");
        }
        if (request.getPeopleType().contains("家庭")) {
            tips.add("家庭出游建议：优先选择地铁直达、卫生间和餐饮配套完善的景点。");
        }
        if (request.getTravelStyle().contains("慢")) {
            tips.add("节奏建议：当前按慢节奏规划，每天核心景点不宜超过 2 个。");
        }
        return tips;
    }

    private String buildOverview(TravelRequestDto request,
                                 List<TravelPlanDto.ScenicRecommendation> spots,
                                 List<TravelPlanDto.HotelRecommendation> hotels,
                                 ExternalInfoDto externalInfo) {
        String firstHotelArea = hotels.isEmpty() ? "交通便利区域" : hotels.get(0).getArea();
        String externalNote = externalInfo.isEnabled() ? "并结合外部信息补全了天气与路线建议。" : "当前仅使用本地数据库数据。";
        String spotSummary = spots.isEmpty()
                ? "等待补充真实景点数据"
                : spots.stream().limit(3).map(TravelPlanDto.ScenicRecommendation::getName).collect(Collectors.joining("、"));
        return "本次为" + request.getPeopleType() + request.getPeopleCount() + "人出行，目的地为" + request.getDestinationCity()
                + "，规划 " + request.getDays() + " 天，预算约 " + request.getBudget().intValue()
                + " 元。系统优先匹配了 " + String.join("、", request.getScenicPreferences())
                + " 等偏好，建议住在 " + firstHotelArea + "，并围绕 "
                + spotSummary
                + " 展开路线，" + externalNote;
    }

    private void addResourceTips(TravelRequestDto request, DestinationResources resources, TravelPlanDto plan) {
        if (resources.isUsedExternalSearch()) {
            plan.getTips().add(request.getDestinationCity() + "本地数据库暂无完整资料，本次已尝试使用高德 POI 搜索补全真实目的地资源。");
        }
        if (resources.getScenicSpots().isEmpty()) {
            plan.getTips().add(request.getDestinationCity() + "景点数据不足：请在后台维护该城市景点，或配置高德 Web 服务 Key 与搜索能力后重新生成。");
        }
        if (resources.getHotels().isEmpty()) {
            plan.getTips().add(request.getDestinationCity() + "酒店数据不足：当前不会用其他城市酒店替代，请补充酒店数据或启用外部 POI 搜索。");
        }
        if (resources.getFoods().isEmpty()) {
            plan.getTips().add(request.getDestinationCity() + "美食数据不足：当前不会用其他城市美食替代，请补充美食数据或启用外部 POI 搜索。");
        }
        if (!resources.isExternalSearchAvailable()
                && (resources.getScenicSpots().isEmpty() || resources.getHotels().isEmpty() || resources.getFoods().isEmpty())) {
            plan.getTips().add("外部搜索未就绪：后端可配置 external-info.search-provider=amap 和 external-info.amap-web-service-key，后台也可维护自定义外部 API。");
        }
    }

    private void applyLlmEnhancement(TravelRequestDto request, TravelPlanDto plan) {
        if (!externalInfoProperties.isEnabled() || !externalInfoProperties.isLlmEnabled()) {
            return;
        }
        try {
            LlmPlanTextDto llmText = llmClient.polishPlan(request, plan);
            if (llmText.getOverview() != null && !llmText.getOverview().isBlank()) {
                plan.setOverview(llmText.getOverview());
            }
            if (llmText.getTips() != null && !llmText.getTips().isEmpty()) {
                plan.getTips().addAll(llmText.getTips());
            }
            if (llmText.isFallback()) {
                plan.getTips().add("大模型文案增强当前使用模拟或兜底结果，真实出行前请结合实际情况确认。");
            }
        } catch (RuntimeException ex) {
            plan.getTips().add("大模型文案增强暂时不可用，已保留规则生成的行程说明。");
        }
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
