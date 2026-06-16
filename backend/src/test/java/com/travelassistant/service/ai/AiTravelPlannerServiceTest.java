package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.client.LlmClient;
import com.travelassistant.external.client.MockLlmClient;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.LlmPlanTextDto;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.scenicprice.service.ScenicTicketPriceViewMapper;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiTravelPlannerServiceTest {
    @Test
    void refusesToGenerateWhenLlmIsDisabled() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(false);
        properties.setMockEnabled(false);
        AiTravelPlannerService service = service(properties, "{}");

        AiTravelPlanningException ex = assertThrows(AiTravelPlanningException.class,
                () -> service.generate(request(), resources()));

        assertTrue(ex.getMessage().contains("未启用 AI 行程规划"));
    }

    @Test
    void localMockModeGeneratesPlanWithoutRealLlmKey() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(false);
        properties.setMockEnabled(true);
        AiTravelPlannerService service = service(properties, new MockLlmClient(properties));

        TravelRequestDto request = request();
        TravelPlanDto plan = service.generate(request, resources());

        assertEquals(request.getDestinationCity(), plan.getCity());
        assertEquals(request.getDays(), plan.getDayPlans().size());
        assertFalse(plan.getScenicSpots().isEmpty());
        assertFalse(plan.getBudgetItems().isEmpty());
        assertTrue(plan.getOverview().contains("候选"));
        assertFalse(plan.getOverview().contains("本地演示"));
        assertVisibleMockCopyIsChinese(plan);
    }

    @Test
    void localMockModeBuildsDenseDailyRoutesWhenCandidatesAreEnough() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(false);
        properties.setMockEnabled(true);
        AiTravelPlannerService service = service(properties, new MockLlmClient(properties));

        TravelRequestDto request = luoyangRequest();
        request.setDays(3);
        TravelPlanDto plan = service.generate(request, richLuoyangResources());

        assertEquals(3, plan.getDayPlans().size());
        for (TravelPlanDto.DayPlan dayPlan : plan.getDayPlans()) {
            assertTrue(countSchedulePlaceType(dayPlan, "SCENIC") >= 2,
                    "候选充足时每天不能只有一个景点：" + dayPlan.getRouteSummary());
            assertTrue(countSchedulePlaceType(dayPlan, "FOOD") >= 2,
                    "候选充足时每天不能只有一个美食安排：" + dayPlan.getRouteSummary());
        }
        assertTrue(plan.getFoods().stream().allMatch(food -> food.getLocation() != null && !food.getLocation().isBlank()),
                "美食推荐需要携带坐标，前端地图才能避免再次模糊搜索");
    }

    @Test
    void localMockModeRespectsMealSlotsAndRequestedScenicNeed() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(false);
        properties.setMockEnabled(true);
        AiTravelPlannerService service = service(properties, new MockLlmClient(properties));

        TravelRequestDto request = request();
        request.setDestinationCity("北京");
        request.setDays(2);
        request.setSpecialNeeds("想去天安门，午餐和晚餐不要每天重复");
        TravelPlanDto plan = service.generate(request, beijingResources());

        assertTrue(plan.getScenicSpots().stream().anyMatch(spot -> "天安门广场".equals(spot.getName())),
                "用户点名天安门时，推荐景点必须包含真实候选天安门广场");
        assertTrue(plan.getDayPlans().stream()
                        .flatMap(dayPlan -> dayPlan.getSchedule().stream())
                        .anyMatch(item -> "天安门广场".equals(item.getTitle())),
                "用户点名天安门时，日程里必须实际安排");
        assertTrue(plan.getFoods().size() >= 4,
                "两天行程且候选充足时，需要覆盖午餐和晚餐，不应只有两种美食");
        List<String> dinnerTitles = plan.getDayPlans().stream()
                .flatMap(dayPlan -> dayPlan.getSchedule().stream())
                .filter(item -> "FOOD".equals(item.getPlaceType()))
                .filter(item -> isDinnerSlot(item.getTime()))
                .map(TravelPlanDto.ScheduleItem::getTitle)
                .collect(Collectors.toList());

        assertFalse(dinnerTitles.contains("炸酱面"), "说明适合午餐的炸酱面不能被安排到晚餐时段：" + dinnerTitles);
    }

    @Test
    void mapsAiSelectedNamesBackToRealCandidateData() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJson());

        TravelPlanDto plan = service.generate(request(), resources());

        assertEquals("郑州2日AI旅行计划", plan.getTitle());
        assertEquals(List.of("妈妈膝盖不太好，需要少走路和午休"), plan.getUnderstoodNeeds());
        assertEquals("围绕少走路和真实门票价格安排慢节奏路线", plan.getPlanningStrategy());
        assertEquals("少林寺", plan.getScenicSpots().get(0).getName());
        assertEquals(80, plan.getScenicSpots().get(0).getTicketPrice());
        assertEquals(320, plan.getHotels().get(0).getPricePerNight());
        assertEquals(20, plan.getFoods().get(0).getAveragePrice());
    }

    @Test
    void sortsDailyScheduleByTimeAfterPlannerAddsMeals() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonThatNeedsInsertedMeal());

        TravelRequestDto request = request();
        request.setDays(1);
        TravelPlanDto plan = service.generate(request, resourcesWithTwoScenicAndFood());

        List<String> times = plan.getDayPlans().get(0).getSchedule().stream()
                .map(TravelPlanDto.ScheduleItem::getTime)
                .collect(Collectors.toList());

        assertTimesAscending(times);
        assertTrue(plan.getDayPlans().get(0).getSchedule().stream()
                        .anyMatch(item -> "FOOD".equals(item.getPlaceType())
                                && minutes(item.getTime()) >= minutes("11:30")
                                && minutes(item.getTime()) <= minutes("15:30")),
                "补餐后应保留午餐时段，不能因为真实排程丢掉午餐");
    }

    @Test
    void recalculatesTimesFromStayHoursPaceAndTransportBuffer() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonForRealisticTiming());

        TravelRequestDto request = request();
        request.setDays(1);
        request.setTravelStyle("慢节奏");
        request.setCityTransport("打车");
        TravelPlanDto plan = service.generate(request, resourcesWithTwoScenicAndFood());

        String scenicTime = timeOf(plan, "少林寺");
        String lunchTime = timeOf(plan, "胡辣汤");
        String afternoonScenicTime = timeOf(plan, "二七广场");

        assertEquals("10:00", scenicTime, "慢节奏不应从固定 09:30 开始");
        assertTrue(minutes(lunchTime) >= minutes("13:00"),
                "午餐应根据少林寺 3 小时游玩和交通缓冲顺延，不能固定在 12:00");
        assertTrue(minutes(afternoonScenicTime) > minutes(lunchTime),
                "下午景点必须排在午餐之后：" + scenicTime + " / " + lunchTime + " / " + afternoonScenicTime);
        assertFalse(List.of(scenicTime, lunchTime, afternoonScenicTime)
                        .containsAll(List.of("09:30", "12:00", "14:30")),
                "真实排程不能继续使用固定时间模板");
    }

    @Test
    void prioritizesExplicitlyRequestedScenicSpotEvenWhenAiOmitsIt() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonWithoutRequestedScenic());

        TravelPlanDto plan = service.generate(luoyangRequest(), luoyangResources());

        assertEquals("白马寺", plan.getScenicSpots().get(0).getName());
        assertTrue(plan.getDayPlans().get(0).getSchedule().stream()
                .anyMatch(item -> "白马寺".equals(item.getTitle())));
    }

    @Test
    void zeroPricePaidLikeScenicSpotIsMarkedAsUnconfirmedInsteadOfFree() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonForScenic("鹿回头风景区"));
        DestinationResources resources = new DestinationResources(
                "三亚",
                List.of(new ScenicSpot("三亚", "鹿回头风景区", "风景名胜", "风景名胜", "鹿岭路", 0, 4.6, 86, 2, "适合登高看海。")),
                List.of(new Hotel("三亚", "三亚舒适酒店", "大东海", "舒适型", 380, 4.5, "交通便利。")),
                List.of(new Food("三亚", "清补凉", "大东海", "本地特色", 25, "本地甜品。")),
                false,
                true
        );

        TravelPlanDto plan = service.generate(request(), resources);

        TravelPlanDto.ScenicRecommendation spot = plan.getScenicSpots().get(0);
        assertEquals("鹿回头风景区", spot.getName());
        assertEquals(0, spot.getTicketPrice());
        assertEquals("门票待确认", spot.getTicketPriceLabel());
        assertFalse(spot.isTicketPriceKnown());
    }

    @Test
    void diversifiesFoodRecommendationsAndDailyMealsWhenAiRepeatsOneFood() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonRepeatingOneFoodForThreeDays());

        TravelPlanDto plan = service.generate(chengduFoodRequest(), chengduFoodResources());

        List<String> recommendedFoods = plan.getFoods().stream()
                .map(TravelPlanDto.FoodRecommendation::getName)
                .collect(Collectors.toList());
        assertEquals(3, recommendedFoods.stream().distinct().count());
        assertTrue(recommendedFoods.containsAll(List.of("成都火锅", "担担面", "钵钵鸡")));

        List<String> dailyFoods = List.of(foodTitle(plan, 1), foodTitle(plan, 2), foodTitle(plan, 3));
        assertEquals(3, dailyFoods.stream().distinct().count());
        assertTrue(dailyFoods.containsAll(List.of("成都火锅", "担担面", "钵钵鸡")));
    }

    @Test
    void populatesStableFoodCandidateFieldsInDailyMeals() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonRepeatingOneFoodForThreeDays());

        TravelPlanDto plan = service.generate(chengduFoodRequest(), chengduFoodResources());

        TravelPlanDto.ScheduleItem dinner = plan.getDayPlans().get(0).getSchedule().stream()
                .filter(item -> "FOOD".equals(item.getPlaceType()))
                .filter(item -> isDinnerSlot(item.getTime()))
                .findFirst()
                .orElseThrow();
        assertEquals("FOOD", dinner.getPlaceType());
        assertTrue(dinner.getCandidateId() != null && !dinner.getCandidateId().isBlank());
        assertTrue(dinner.getLocation() != null && !dinner.getLocation().isBlank());
    }

    @Test
    void avoidsReusingSameFoodStoreAcrossDifferentDaysWhenCandidatesExist() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonRepeatingOneFoodForThreeDays());

        TravelPlanDto plan = service.generate(chengduFoodRequest(), chengduFoodResources());

        List<String> foodTitles = List.of(foodTitle(plan, 1), foodTitle(plan, 2), foodTitle(plan, 3));
        assertEquals(3, foodTitles.stream().distinct().count());
    }

    @Test
    void variesMealScheduleWhenAiOmitsSelectedFoodNames() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties,
                aiJsonRepeatingOneFoodForThreeDays().replace("\"selectedFoodNames\":[\"成都火锅\"],", "\"selectedFoodNames\":[],"));

        TravelPlanDto plan = service.generate(chengduFoodRequest(), chengduFoodResources());

        List<String> foodTitles = List.of(foodTitle(plan, 1), foodTitle(plan, 2), foodTitle(plan, 3));
        assertEquals(3, foodTitles.stream().distinct().count());
    }


    @Test
    void choosesNearbyMealCandidateForEachDayWhenScenicLocationsDiffer() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonNearbyMealMismatch());

        TravelPlanDto plan = service.generate(chengduNearbyMealRequest(), chengduNearbyMealResources());

        assertEquals("南门火锅", dinnerTitle(plan, 1));
        assertEquals("北门面馆", dinnerTitle(plan, 2));
    }

    @Test
    void avoidsRepeatingSameFoodStyleOnConsecutiveDaysWhenAlternativesExist() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonRepeatingNoodleStyleForThreeDays());

        TravelPlanDto plan = service.generate(chengduStyleRequest(), chengduStyleResources());

        assertEquals("担担面", foodTitle(plan, 1));
        assertEquals("川味火锅", dinnerTitle(plan, 2));
        assertEquals("甜水面", foodTitle(plan, 3));
    }

    @Test
    void prefersVerifiedHotelPriceOverUnknownFallbackHotel() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonChoosingUnknownHotel());

        TravelPlanDto plan = service.generate(request(), hotelRankingResources());

        assertEquals("真实价格酒店", plan.getHotels().get(0).getName());
        assertEquals("ESTIMATED", plan.getHotels().get(0).getPriceConfidence());
    }

    @Test
    void rewritesRouteSummaryToMatchSelectedDayCluster() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonCrossClusterRouteSummary());

        TravelPlanDto plan = service.generate(chengduNearbyMealRequest(), chengduNearbyMealResources());

        assertEquals("南门公园 -> 南门火锅", plan.getDayPlans().get(0).getRouteSummary());
        assertEquals("北门文创园 -> 北门面馆", plan.getDayPlans().get(1).getRouteSummary());
    }

    @Test
    void keepsFoodStreetScheduleItemAndAddsSeparateMealSuggestion() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonWithFoodStreetButNoMealItem());

        TravelPlanDto plan = service.generate(chengduFoodRequest(), chengduFoodResources());

        assertTrue(plan.getDayPlans().get(0).getSchedule().stream()
                .anyMatch(item -> "锦里小吃街".equals(item.getTitle())));
        assertEquals("成都火锅", dinnerTitle(plan, 1));
    }

    @Test
    void removesExtraDinnerWhenAiSchedulesTwoDinnerFoodsInSameDay() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, aiJsonWithDuplicateDinnerSlot());

        TravelRequestDto request = request();
        request.setDays(1);
        request.setDestinationCity("北京");
        TravelPlanDto plan = service.generate(request, beijingResources());

        long dinnerFoodCount = plan.getDayPlans().get(0).getSchedule().stream()
                .filter(item -> "FOOD".equals(item.getPlaceType()))
                .filter(item -> isDinnerSlot(item.getTime()))
                .count();
        long allFoodCount = plan.getDayPlans().get(0).getSchedule().stream()
                .filter(item -> "FOOD".equals(item.getPlaceType()))
                .count();

        assertEquals(1, dinnerFoodCount, "同一天同一晚餐餐段只能保留一条餐食，不能 18:00 和 18:30 连吃两顿");
        assertEquals(2, allFoodCount, "午餐要保留，清理重复晚餐时不能把当天餐食删空");
    }

    @Test
    void fallsBackToCandidatePlanWhenLlmReturnsBrokenJson() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        AiTravelPlannerService service = service(properties, "{\"title\":\"北京经典2日游\",\"overview\":\"半截输出");

        TravelRequestDto request = request();
        request.setDestinationCity("北京");
        request.setDays(2);
        request.setSpecialNeeds("想去天安门，其他按路线顺路安排");
        DestinationResources resources = beijingResources();
        resources = new DestinationResources(
                resources.getCity(),
                resources.getScenicSpots(),
                resources.getHotels(),
                resources.getFoods(),
                true,
                true
        );
        TravelPlanDto plan = service.generate(request, resources);

        assertEquals(2, plan.getDayPlans().size());
        assertTrue(plan.getScenicSpots().stream().anyMatch(spot -> "天安门广场".equals(spot.getName())),
                "大模型输出损坏时，兜底行程仍要理解并安排用户点名的真实候选景点");
        assertTrue(plan.getFoods().size() >= 4,
                "兜底行程也要覆盖两天午晚餐，不应退化成一天一种美食");
        assertTrue(plan.getTips().stream().anyMatch(tip -> tip.contains("候选资源")),
                "兜底行程需要说明是基于真实候选资源整理，便于用户理解可靠性边界");
        assertTrue(scheduleDescriptions(plan).stream().anyMatch(description -> description.contains("北京核心地标")),
                "兜底行程的景点说明应来自真实候选理由，不能继续套上午/下午模板话术");
        assertFalse(scheduleDescriptions(plan).stream().anyMatch(description ->
                        description.contains("上午优先游览真实候选景点")
                                || description.contains("下午继续安排同片区")
                                || description.contains("晚餐更换不同口味")),
                "兜底行程不能把固定时段模板描述原样展示给用户");
        assertEquals(1040, budgetAmount(plan, "住宿"),
                "3 人 2 日北京行程应按 2 间房 * 1 晚 * 候选酒店价格估算住宿");
        assertEquals(1170, budgetAmount(plan, "餐饮"),
                "餐饮预算应按两天午晚餐真实候选人均价 * 人数估算");
        assertTrue(plan.getBudgetItems().stream().anyMatch(item -> item.getName().contains("市内交通")),
                "预算拆分应包含与用户市内通行方式相关的交通预留");
    }

    private AiTravelPlannerService service(ExternalInfoProperties properties, String rawLlmResponse) {
        return service(properties, new FixedLlmClient(rawLlmResponse));
    }

    private AiTravelPlannerService service(ExternalInfoProperties properties, LlmClient llmClient) {
        ScenicTicketPriceViewMapper ticketPriceViewMapper = new ScenicTicketPriceViewMapper();
        com.travelassistant.service.GeoFeatureService geoFeatureService = new com.travelassistant.service.GeoFeatureService();
        FoodRanker foodRanker = new FoodRanker(geoFeatureService);
        HotelRanker hotelRanker = new HotelRanker();
        DayClusterPlanner dayClusterPlanner = new DayClusterPlanner(geoFeatureService);
        ItineraryPlannerCore itineraryPlannerCore = new ItineraryPlannerCore(foodRanker, hotelRanker, dayClusterPlanner);
        return new AiTravelPlannerService(
                properties,
                llmClient,
                new AiPlanPromptBuilder(ticketPriceViewMapper),
                new AiPlanResponseParser(),
                new AiPlanValidator(),
                ticketPriceViewMapper,
                foodRanker,
                hotelRanker,
                dayClusterPlanner,
                itineraryPlannerCore
        );
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("郑州");
        request.setDays(2);
        request.setPeopleCount(3);
        request.setPeopleType("家庭");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setArrivalTransport("高铁");
        request.setCityTransport("打车");
        request.setTravelStyle("慢节奏");
        request.setScenicPreferences(List.of("历史文化"));
        request.setFoodPreference("清淡");
        request.setHotelPreference("舒适型");
        request.setSpecialNeeds("妈妈膝盖不太好，想少走路，中午希望回酒店休息");
        return request;
    }

    private DestinationResources resources() {
        return new DestinationResources(
                "郑州",
                List.of(new ScenicSpot("郑州", "少林寺", "历史文化", "历史文化", "登封", 80, 4.7, 90, 3, "适合文化体验。")),
                List.of(new Hotel("郑州", "郑州舒适酒店", "二七广场", "舒适型", 320, 4.5, "交通便利。")),
                List.of(new Food("郑州", "胡辣汤", "二七广场", "本地特色", 20, "本地早餐。")),
                false,
                true
        );
    }

    private DestinationResources resourcesWithTwoScenicAndFood() {
        return new DestinationResources(
                "郑州",
                List.of(
                        new ScenicSpot("郑州", "少林寺", "历史文化", "历史文化", "登封", 80, 4.7, 90, 3, "适合文化体验。"),
                        new ScenicSpot("郑州", "二七广场", "城市地标", "拍照打卡", "二七区", 0, 4.4, 85, 1, "适合城市漫步。")
                ),
                List.of(new Hotel("郑州", "郑州舒适酒店", "二七广场", "舒适型", 320, 4.5, "交通便利。")),
                List.of(new Food("郑州", "胡辣汤", "二七广场", "本地特色,小吃", 20, "本地早餐或简餐。")),
                false,
                true
        );
    }

    private TravelRequestDto luoyangRequest() {
        TravelRequestDto request = request();
        request.setDestinationCity("洛阳");
        request.setScenicPreferences(List.of("自然风景", "博物馆", "休闲娱乐", "美食"));
        request.setSpecialNeeds("想去白马寺");
        return request;
    }

    private DestinationResources luoyangResources() {
        return new DestinationResources(
                "洛阳",
                List.of(
                        new ScenicSpot("洛阳", "洛阳博物馆", "博物馆", "博物馆", "聂泰路", 0, 4.7, 90, 2, "适合了解洛阳历史。"),
                        new ScenicSpot("洛阳", "白马寺", "历史文化", "历史文化,寺庙", "洛龙区白马寺镇", 35, 4.6, 88, 2, "用户点名想去，应优先纳入行程。"),
                        new ScenicSpot("洛阳", "龙门石窟", "世界遗产", "历史文化,自然风景", "龙门大道", 90, 4.8, 96, 3, "洛阳代表景点。")
                ),
                List.of(new Hotel("洛阳", "洛阳舒适酒店", "洛阳站", "舒适型", 300, 4.5, "交通便利。")),
                List.of(new Food("洛阳", "洛阳水席", "老城", "本地特色", 60, "本地特色。")),
                false,
                true
        );
    }

    private DestinationResources richLuoyangResources() {
        ScenicSpot baimasi = scenic("白马寺", "历史文化", "历史文化,寺庙", "白马寺镇", "112.60113,34.72291", 35, 4.6, 88, 2);
        ScenicSpot longmen = scenic("龙门石窟", "世界遗产", "历史文化,自然风景", "龙门大道", "112.477463,34.558782", 90, 4.8, 96, 3);
        ScenicSpot museum = scenic("洛阳博物馆", "博物馆", "历史文化,博物馆", "聂泰路", "112.45287,34.64249", 0, 4.7, 90, 2);
        ScenicSpot luoyi = scenic("洛邑古城", "历史街区", "历史文化,夜景,美食", "老城区九都路", "112.48495,34.68041", 0, 4.5, 86, 2);
        ScenicSpot yingtianmen = scenic("应天门遗址博物馆", "遗址博物馆", "历史文化,拍照打卡", "定鼎南路", "112.461577,34.673646", 0, 4.5, 85, 2);
        ScenicSpot guanlin = scenic("关林景区", "历史文化", "历史文化,三国文化", "关林南街", "112.47722,34.60861", 40, 4.4, 82, 2);
        return new DestinationResources(
                "洛阳",
                List.of(baimasi, longmen, museum, luoyi, yingtianmen, guanlin),
                List.of(new Hotel("洛阳", "洛阳舒适酒店", "洛阳站", "舒适型", 300, 4.5, "交通便利。")),
                List.of(
                        food("洛阳", "洛阳水席", "老城", "112.47105,34.68151", "food-water-table", "宴席,本地特色", 60, "洛阳代表性宴席菜。"),
                        food("洛阳", "白马寺驴肉汤", "白马寺镇", "112.60113,34.72291", "food-donkey-soup", "汤,本地特色", 28, "靠近白马寺。"),
                        food("洛阳", "牡丹燕菜", "老城", "112.47105,34.68151", "food-peony", "传统菜,本地特色", 55, "传统菜品。"),
                        food("洛阳", "不翻汤", "老城十字街", "112.47105,34.68151", "food-soup", "小吃,本地特色", 18, "适合午餐或加餐。"),
                        food("洛阳", "浆面条", "西工小街", "112.461577,34.673646", "food-noodle", "面食,本地特色", 20, "适合轻食。"),
                        food("洛阳", "锅贴", "西工小街", "112.461577,34.673646", "food-potsticker", "小吃,本地特色", 25, "适合搭配晚间散步。")
                ),
                false,
                true
        );
    }

    private DestinationResources beijingResources() {
        ScenicSpot forbiddenCity = new ScenicSpot("北京", "故宫博物院", "博物馆", "历史文化,博物馆", "东城区景山前街", 60, 4.8, 99, 5, "北京历史文化核心景点。");
        forbiddenCity.setLocation("116.397026,39.918058");
        ScenicSpot tiananmen = new ScenicSpot("北京", "天安门广场", "历史文化", "历史文化,拍照打卡", "东城区东长安街", 0, 4.7, 95, 2, "北京核心地标，适合用户点名时优先安排。");
        tiananmen.setLocation("116.397477,39.908692");
        ScenicSpot templeOfHeaven = new ScenicSpot("北京", "天坛公园", "历史文化", "历史文化,自然风景", "东城区天坛东路", 34, 4.7, 91, 3, "建筑和公园体验兼具。");
        templeOfHeaven.setLocation("116.410886,39.881949");
        ScenicSpot shichahai = new ScenicSpot("北京", "什刹海", "休闲街区", "夜景,休闲娱乐,美食", "西城区地安门西大街", 0, 4.5, 88, 2, "适合傍晚散步。");
        shichahai.setLocation("116.386844,39.942148");
        return new DestinationResources(
                "北京",
                List.of(forbiddenCity, tiananmen, templeOfHeaven, shichahai),
                List.of(new Hotel("北京", "前门舒适酒店", "前门/天安门", "舒适型", 520, 4.5, "适合核心路线。")),
                List.of(
                        food("北京", "北京烤鸭", "前门/王府井", "116.401,39.908", "food-peking-duck", "本地特色,正餐", 180, "适合安排为晚餐或正式正餐体验。"),
                        food("北京", "炸酱面", "胡同街区", "116.389,39.935", "food-noodle", "小吃,本地特色", 35, "经典北京味道，午餐很合适。"),
                        food("北京", "铜锅涮肉", "什刹海", "116.386,39.942", "food-hotpot", "本地特色,涮肉", 130, "适合晚餐慢慢吃。"),
                        food("北京", "卤煮火烧", "前门", "116.397,39.900", "food-luzhu", "小吃,本地特色", 45, "适合午餐或下午补充体力。")
                ),
                false,
                true
        );
    }

    private ScenicSpot scenic(String name, String type, String tags, String address, String location,
                              int ticketPrice, double rating, int heat, int suggestedHours) {
        ScenicSpot scenic = new ScenicSpot("洛阳", name, type, tags, address, ticketPrice, rating, heat, suggestedHours, "测试景点");
        scenic.setLocation(location);
        return scenic;
    }

    private TravelRequestDto chengduFoodRequest() {
        TravelRequestDto request = request();
        request.setDestinationCity("成都");
        request.setDays(3);
        request.setFoodPreference("本地特色");
        request.setSpecialNeeds("想吃当地特色，但不要每天重复吃同一种");
        return request;
    }

    private DestinationResources chengduFoodResources() {
        return new DestinationResources(
                "成都",
                List.of(new ScenicSpot("成都", "武侯祠", "历史文化", "历史文化", "武侯区", 50, 4.7, 90, 2, "成都代表景点。")),
                List.of(new Hotel("成都", "成都舒适酒店", "春熙路", "舒适型", 320, 4.6, "交通便利。")),
                List.of(
                        food("成都", "成都火锅", "春熙路", "104.081,30.657", "food-hotpot", "本地特色,辣味", 120, "适合正式晚餐。"),
                        food("成都", "担担面", "文殊院", "104.073,30.674", "food-noodle", "小吃,本地特色", 20, "适合午餐或简餐。"),
                        food("成都", "钵钵鸡", "锦里", "104.049,30.652", "food-bobo", "小吃,本地特色", 45, "适合分享。")
                ),
                false,
                true
        );
    }

    private String aiJson() {
        return "{"
                + "\"title\":\"郑州2日AI旅行计划\","
                + "\"overview\":\"基于少林寺等真实候选地点安排家庭慢节奏行程。\","
                + "\"understoodNeeds\":[\"妈妈膝盖不太好，需要少走路和午休\"],"
                + "\"planningStrategy\":\"围绕少走路和真实门票价格安排慢节奏路线\","
                + "\"selectedScenicSpotNames\":[\"少林寺\"],"
                + "\"selectedHotelNames\":[\"郑州舒适酒店\"],"
                + "\"selectedFoodNames\":[\"胡辣汤\"],"
                + "\"dayPlans\":["
                + dayJson(1, "抵达适应") + ","
                + dayJson(2, "文化体验")
                + "],"
                + "\"budgetItems\":[{\"name\":\"门票体验\",\"amount\":240,\"description\":\"少林寺门票 80 元/人\"}],"
                + "\"tips\":[\"中午预留回酒店休息时间。\"]"
                + "}";
    }

    private String aiJsonWithoutRequestedScenic() {
        return "{"
                + "\"title\":\"洛阳2日AI旅行计划\","
                + "\"overview\":\"AI 漏选了用户点名景点，只安排博物馆和石窟。\","
                + "\"understoodNeeds\":[\"想去白马寺\"],"
                + "\"planningStrategy\":\"按博物馆和自然风景安排\","
                + "\"selectedScenicSpotNames\":[\"洛阳博物馆\",\"龙门石窟\"],"
                + "\"selectedHotelNames\":[\"洛阳舒适酒店\"],"
                + "\"selectedFoodNames\":[\"洛阳水席\"],"
                + "\"dayPlans\":["
                + "{\"day\":1,\"theme\":\"博物馆与城市漫游\",\"routeSummary\":\"酒店到洛阳博物馆\","
                + "\"schedule\":[{\"time\":\"09:00\",\"title\":\"洛阳博物馆\",\"description\":\"参观博物馆。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"}]},"
                + "{\"day\":2,\"theme\":\"世界遗产\",\"routeSummary\":\"酒店到龙门石窟\","
                + "\"schedule\":[{\"time\":\"09:00\",\"title\":\"龙门石窟\",\"description\":\"游览石窟。\",\"transport\":\"地铁公交\",\"costHint\":\"门票待确认\"}]}"
                + "],"
                + "\"budgetItems\":[{\"name\":\"门票体验\",\"amount\":300,\"description\":\"门票预算\"}],"
                + "\"tips\":[\"出发前确认预约要求。\"]"
                + "}";
    }

    private String aiJsonForScenic(String scenicName) {
        return "{"
                + "\"title\":\"三亚2日AI旅行计划\","
                + "\"overview\":\"基于真实候选地点安排付费体验优先的行程。\","
                + "\"understoodNeeds\":[\"想安排需要花钱的景点\"],"
                + "\"planningStrategy\":\"优先选择付费或门票待确认的景区，避免只推荐开放式免费点位\","
                + "\"selectedScenicSpotNames\":[\"" + scenicName + "\"],"
                + "\"selectedHotelNames\":[\"三亚舒适酒店\"],"
                + "\"selectedFoodNames\":[\"清补凉\"],"
                + "\"dayPlans\":["
                + dayJson(1, scenicName) + ","
                + dayJson(2, scenicName)
                + "],"
                + "\"budgetItems\":[{\"name\":\"门票体验\",\"amount\":300,\"description\":\"门票待确认，按付费体验预留预算\"}],"
                + "\"tips\":[\"景区门票以官方渠道为准。\"]"
                + "}";
    }

    private String aiJsonThatNeedsInsertedMeal() {
        return "{"
                + "\"title\":\"郑州1日AI旅行计划\","
                + "\"overview\":\"测试补餐排序。\","
                + "\"understoodNeeds\":[\"正常安排\"],"
                + "\"planningStrategy\":\"先按候选地点安排。\","
                + "\"selectedScenicSpotNames\":[\"少林寺\",\"二七广场\"],"
                + "\"selectedHotelNames\":[\"郑州舒适酒店\"],"
                + "\"selectedFoodNames\":[\"胡辣汤\"],"
                + "\"dayPlans\":[{\"day\":1,\"theme\":\"城市一日\",\"routeSummary\":\"少林寺 -> 二七广场\","
                + "\"schedule\":["
                + "{\"time\":\"09:30\",\"title\":\"少林寺\",\"description\":\"上午游览。\",\"transport\":\"打车\",\"costHint\":\"门票 80 元\"},"
                + "{\"time\":\"12:00\",\"title\":\"中段休整\",\"description\":\"短暂停留。\",\"transport\":\"步行\",\"costHint\":\"按实际费用\"},"
                + "{\"time\":\"14:30\",\"title\":\"二七广场\",\"description\":\"下午继续游览。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"},"
                + "{\"time\":\"18:30\",\"title\":\"夜间休闲\",\"description\":\"晚上自由活动。\",\"transport\":\"步行\",\"costHint\":\"按实际费用\"}"
                + "]}],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":80,\"description\":\"餐饮预算\"}],"
                + "\"tips\":[\"按时间顺序查看。\"]"
                + "}";
    }

    private String aiJsonForRealisticTiming() {
        return "{"
                + "\"title\":\"郑州1日AI旅行计划\","
                + "\"overview\":\"测试真实时间排程。\","
                + "\"understoodNeeds\":[\"慢节奏，不要赶路\"],"
                + "\"planningStrategy\":\"按真实停留时长和交通缓冲安排。\","
                + "\"selectedScenicSpotNames\":[\"少林寺\",\"二七广场\"],"
                + "\"selectedHotelNames\":[\"郑州舒适酒店\"],"
                + "\"selectedFoodNames\":[\"胡辣汤\"],"
                + "\"dayPlans\":[{\"day\":1,\"theme\":\"真实排程测试\",\"routeSummary\":\"少林寺 -> 胡辣汤 -> 二七广场\","
                + "\"schedule\":["
                + "{\"time\":\"09:30\",\"title\":\"少林寺\",\"description\":\"上午游览。\",\"transport\":\"打车\",\"costHint\":\"门票 80 元\"},"
                + "{\"time\":\"12:00\",\"title\":\"胡辣汤\",\"description\":\"午餐。\",\"transport\":\"打车\",\"costHint\":\"人均 20 元\"},"
                + "{\"time\":\"14:30\",\"title\":\"二七广场\",\"description\":\"下午城市漫步。\",\"transport\":\"打车\",\"costHint\":\"免费\"}"
                + "]}],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":20,\"description\":\"餐饮预算\"}],"
                + "\"tips\":[\"按真实时间顺延。\"]"
                + "}";
    }

    private String aiJsonRepeatingOneFoodForThreeDays() {
        return "{"
                + "\"title\":\"成都3日AI旅行计划\","
                + "\"overview\":\"AI 每天都重复安排成都火锅。\","
                + "\"understoodNeeds\":[\"想吃当地特色，但不要每天重复吃同一种\"],"
                + "\"planningStrategy\":\"围绕本地特色餐饮安排\","
                + "\"selectedScenicSpotNames\":[\"武侯祠\"],"
                + "\"selectedHotelNames\":[\"成都舒适酒店\"],"
                + "\"selectedFoodNames\":[\"成都火锅\"],"
                + "\"dayPlans\":["
                + foodDayJson(1) + ","
                + foodDayJson(2) + ","
                + foodDayJson(3)
                + "],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":720,\"description\":\"按成都火锅估算\"}],"
                + "\"tips\":[\"热门餐厅建议提前排队。\"]"
                + "}";
    }

    private DestinationResources hotelRankingResources() {
        Hotel unknown = new Hotel("郑州", "待确认酒店", "二七广场", "舒适型", 0, 4.8, "价格待确认。" );
        unknown.setPriceLabel("价格待确认");
        unknown.setPriceConfidence("UNKNOWN");
        Hotel estimated = new Hotel("郑州", "真实价格酒店", "二七广场", "舒适型", 320, 4.5, "交通便利。" );
        estimated.setPriceLabel("约 320 元/晚");
        estimated.setPriceConfidence("ESTIMATED");
        return new DestinationResources(
                "郑州",
                List.of(new ScenicSpot("郑州", "少林寺", "历史文化", "历史文化", "登封", 80, 4.7, 90, 3, "适合文化体验。")),
                List.of(unknown, estimated),
                List.of(new Food("郑州", "胡辣汤", "二七广场", "本地特色", 20, "本地早餐。")),
                false,
                true
        );
    }

    private String aiJsonChoosingUnknownHotel() {
        return "{"
                + "\"title\":\"郑州2日AI旅行计划\","
                + "\"overview\":\"AI 倾向选择待确认酒店。\","
                + "\"understoodNeeds\":[\"想要住得舒服\"],"
                + "\"planningStrategy\":\"先按酒店名称选择\","
                + "\"selectedScenicSpotNames\":[\"少林寺\"],"
                + "\"selectedHotelNames\":[\"待确认酒店\",\"真实价格酒店\"],"
                + "\"selectedFoodNames\":[\"胡辣汤\"],"
                + "\"dayPlans\":["
                + dayJson(1, "抵达适应") + ","
                + dayJson(2, "文化体验")
                + "],"
                + "\"budgetItems\":[{\"name\":\"门票体验\",\"amount\":240,\"description\":\"少林寺门票 80 元/人\"}],"
                + "\"tips\":[\"中午预留回酒店休息时间。\"]"
                + "}";
    }

    private String aiJsonWithFoodStreetButNoMealItem() {
        return "{"
                + "\"title\":\"成都3日AI旅行计划\","
                + "\"overview\":\"AI 只安排了小吃街，没有单独安排餐食。\","
                + "\"understoodNeeds\":[\"想吃当地特色，但不要每天重复吃同一种\"],"
                + "\"planningStrategy\":\"围绕城市街区安排\","
                + "\"selectedScenicSpotNames\":[\"武侯祠\"],"
                + "\"selectedHotelNames\":[\"成都舒适酒店\"],"
                + "\"selectedFoodNames\":[\"成都火锅\"],"
                + "\"dayPlans\":["
                + "{\"day\":1,\"theme\":\"街区体验\",\"routeSummary\":\"酒店到锦里\","
                + "\"schedule\":[{\"time\":\"15:00\",\"title\":\"锦里小吃街\",\"description\":\"逛街区和拍照。\",\"transport\":\"地铁公交\",\"costHint\":\"按实际消费\"}]},"
                + foodDayJson(2) + ","
                + foodDayJson(3)
                + "],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":500,\"description\":\"餐饮预算\"}],"
                + "\"tips\":[\"热门餐厅建议提前排队。\"]"
                + "}";
    }

    private String aiJsonWithDuplicateDinnerSlot() {
        return "{"
                + "\"title\":\"北京1日AI旅行计划\","
                + "\"overview\":\"AI 在同一天安排了午餐和两顿晚餐。\","
                + "\"understoodNeeds\":[\"想去天安门，吃本地特色，但路线不要混乱\"],"
                + "\"planningStrategy\":\"围绕天安门广场安排一日路线\","
                + "\"selectedScenicSpotNames\":[\"天安门广场\",\"故宫博物院\"],"
                + "\"selectedHotelNames\":[\"前门舒适酒店\"],"
                + "\"selectedFoodNames\":[\"炸酱面\",\"北京烤鸭\",\"铜锅涮肉\"],"
                + "\"dayPlans\":[{\"day\":1,\"theme\":\"核心地标\","
                + "\"routeSummary\":\"天安门广场 -> 故宫博物院\","
                + "\"schedule\":["
                + "{\"time\":\"09:30\",\"title\":\"天安门广场\",\"description\":\"上午参观。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"},"
                + "{\"time\":\"12:00\",\"title\":\"炸酱面\",\"description\":\"午餐很合适。\",\"transport\":\"步行\",\"costHint\":\"人均 35 元\"},"
                + "{\"time\":\"14:30\",\"title\":\"故宫博物院\",\"description\":\"下午游览。\",\"transport\":\"步行\",\"costHint\":\"门票 60 元\"},"
                + "{\"time\":\"18:00\",\"title\":\"北京烤鸭\",\"description\":\"晚餐正餐。\",\"transport\":\"地铁公交\",\"costHint\":\"人均 180 元\"},"
                + "{\"time\":\"18:30\",\"title\":\"铜锅涮肉\",\"description\":\"晚餐继续安排。\",\"transport\":\"地铁公交\",\"costHint\":\"人均 130 元\"}"
                + "]}],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":345,\"description\":\"按候选餐食估算\"}],"
                + "\"tips\":[\"热门景点和餐厅建议提前确认预约。\"]"
                + "}";
    }

    private TravelRequestDto chengduNearbyMealRequest() {
        TravelRequestDto request = request();
        request.setDestinationCity("成都");
        request.setDays(2);
        request.setFoodPreference("本地特色");
        request.setSpecialNeeds("希望当天吃饭尽量安排在景点附近，不要来回折返");
        return request;
    }

    private DestinationResources chengduNearbyMealResources() {
        ScenicSpot southScenic = new ScenicSpot("成都", "南门公园", "休闲娱乐", "休闲娱乐", "南门片区", 0, 4.5, 80, 2, "适合轻松散步。");
        southScenic.setLocation("104.060,30.620");
        ScenicSpot northScenic = new ScenicSpot("成都", "北门文创园", "文化体验", "文化体验", "北门片区", 0, 4.4, 78, 2, "适合下午散步。");
        northScenic.setLocation("104.090,30.700");
        return new DestinationResources(
                "成都",
                List.of(southScenic, northScenic),
                List.of(new Hotel("成都", "成都舒适酒店", "天府广场", "舒适型", 320, 4.6, "交通便利。")),
                List.of(
                        food("成都", "南门火锅", "南门片区", "104.061,30.621", "food-south-hotpot", "火锅,本地特色", 120, "靠近南门景点。"),
                        food("成都", "北门面馆", "北门片区", "104.091,30.701", "food-north-noodle", "面,本地特色", 25, "靠近北门景点。"),
                        food("成都", "远郊火锅", "远郊", "104.160,30.760", "food-far-hotpot", "火锅,本地特色", 118, "离景点较远。")
                ),
                false,
                true
        );
    }

    private TravelRequestDto chengduStyleRequest() {
        TravelRequestDto request = request();
        request.setDestinationCity("成都");
        request.setDays(3);
        request.setFoodPreference("本地特色");
        request.setSpecialNeeds("想吃当地特色，但不要连续几天都吃同一种，比如面或火锅");
        return request;
    }

    private DestinationResources chengduStyleResources() {
        ScenicSpot scenic = new ScenicSpot("成都", "城市地标", "休闲娱乐", "休闲娱乐", "中心城区", 0, 4.5, 80, 2, "适合城市体验。");
        scenic.setLocation("104.070,30.660");
        return new DestinationResources(
                "成都",
                List.of(scenic),
                List.of(new Hotel("成都", "成都舒适酒店", "春熙路", "舒适型", 320, 4.6, "交通便利。")),
                List.of(
                        food("成都", "担担面", "春熙路", "104.071,30.661", "food-dandan", "面,本地特色", 20, "适合简餐。"),
                        food("成都", "川味火锅", "玉林", "104.072,30.662", "food-hotpot-style", "火锅,本地特色", 110, "适合晚餐。"),
                        food("成都", "甜水面", "文殊院", "104.073,30.663", "food-sweet-noodle", "面,本地特色", 18, "成都经典面食。")
                ),
                false,
                true
        );
    }

    private String aiJsonNearbyMealMismatch() {
        return "{"
                + "\"title\":\"成都2日AI旅行计划\","
                + "\"overview\":\"AI 倾向重复同一类餐饮，且不考虑片区贴近性。\","
                + "\"understoodNeeds\":[\"希望当天吃饭尽量安排在景点附近\"],"
                + "\"planningStrategy\":\"围绕本地特色餐饮安排\","
                + "\"selectedScenicSpotNames\":[\"南门公园\",\"北门文创园\"],"
                + "\"selectedHotelNames\":[\"成都舒适酒店\"],"
                + "\"selectedFoodNames\":[\"远郊火锅\"],"
                + "\"dayPlans\":["
                + nearbyMealDayJson(1, "南门公园") + ","
                + nearbyMealDayJson(2, "北门文创园")
                + "],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":236,\"description\":\"按远郊火锅估算\"}],"
                + "\"tips\":[\"热门餐厅建议提前排队。\"]"
                + "}";
    }

    private String nearbyMealDayJson(int day, String scenicTitle) {
        return "{\"day\":" + day
                + ",\"theme\":\"片区游玩第" + day + "天\""
                + ",\"routeSummary\":\"酒店到" + scenicTitle + "\""
                + ",\"schedule\":["
                + "{\"time\":\"09:00\",\"title\":\"" + scenicTitle + "\",\"description\":\"白天游览。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"},"
                + "{\"time\":\"18:00\",\"title\":\"远郊火锅\",\"description\":\"晚餐先按 AI 旧推荐填写。\",\"transport\":\"打车\",\"costHint\":\"人均 118 元\"}"
                + "]}";
    }

    private String aiJsonRepeatingNoodleStyleForThreeDays() {
        return "{"
                + "\"title\":\"成都3日AI旅行计划\","
                + "\"overview\":\"AI 倾向连续安排面食。\","
                + "\"understoodNeeds\":[\"想吃当地特色，但不要连续几天都吃同一种\"],"
                + "\"planningStrategy\":\"围绕本地特色安排\","
                + "\"selectedScenicSpotNames\":[\"城市地标\"],"
                + "\"selectedHotelNames\":[\"成都舒适酒店\"],"
                + "\"selectedFoodNames\":[\"担担面\"],"
                + "\"dayPlans\":["
                + styleDayJson(1) + ","
                + styleDayJson(2) + ","
                + styleDayJson(3)
                + "],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":60,\"description\":\"按面食估算\"}],"
                + "\"tips\":[\"热门餐厅建议提前排队。\"]"
                + "}";
    }

    private String aiJsonCrossClusterRouteSummary() {
        return "{"
                + "\"title\":\"成都2日AI旅行计划\","
                + "\"overview\":\"AI 旧草案的路线摘要没有按修正后的附近餐饮同步。\","
                + "\"understoodNeeds\":[\"希望当天吃饭尽量安排在景点附近\"],"
                + "\"planningStrategy\":\"围绕本地特色餐饮安排\","
                + "\"selectedScenicSpotNames\":[\"南门公园\",\"北门文创园\"],"
                + "\"selectedHotelNames\":[\"成都舒适酒店\"],"
                + "\"selectedFoodNames\":[\"远郊火锅\"],"
                + "\"dayPlans\":["
                + "{\"day\":1,\"theme\":\"片区游玩第1天\",\"routeSummary\":\"南门公园 -> 远郊火锅\",\"schedule\":[{\"time\":\"09:00\",\"title\":\"南门公园\",\"description\":\"白天游览。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"},{\"time\":\"18:00\",\"title\":\"远郊火锅\",\"description\":\"晚餐先按 AI 旧推荐填写。\",\"transport\":\"打车\",\"costHint\":\"人均 118 元\"}]},"
                + "{\"day\":2,\"theme\":\"片区游玩第2天\",\"routeSummary\":\"北门文创园 -> 远郊火锅\",\"schedule\":[{\"time\":\"09:00\",\"title\":\"北门文创园\",\"description\":\"白天游览。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"},{\"time\":\"18:00\",\"title\":\"远郊火锅\",\"description\":\"晚餐先按 AI 旧推荐填写。\",\"transport\":\"打车\",\"costHint\":\"人均 118 元\"}]}"
                + "],"
                + "\"budgetItems\":[{\"name\":\"餐饮\",\"amount\":236,\"description\":\"按远郊火锅估算\"}],"
                + "\"tips\":[\"热门餐厅建议提前排队。\"]"
                + "}";
    }

    private String styleDayJson(int day) {
        return "{\"day\":" + day
                + ",\"theme\":\"本地特色第" + day + "天\""
                + ",\"routeSummary\":\"酒店到城市地标\""
                + ",\"schedule\":["
                + "{\"time\":\"09:00\",\"title\":\"城市地标\",\"description\":\"白天游览。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"},"
                + "{\"time\":\"18:00\",\"title\":\"担担面\",\"description\":\"晚餐继续吃面。\",\"transport\":\"步行\",\"costHint\":\"人均 20 元\"}"
                + "]}";
    }

    private String foodDayJson(int day) {
        return "{\"day\":" + day
                + ",\"theme\":\"本地特色第" + day + "天\""
                + ",\"routeSummary\":\"酒店到武侯祠\""
                + ",\"schedule\":["
                + "{\"time\":\"09:00\",\"title\":\"武侯祠\",\"description\":\"游览历史文化景点。\",\"transport\":\"地铁公交\",\"costHint\":\"门票 50 元\"},"
                + "{\"time\":\"18:00\",\"title\":\"成都火锅\",\"description\":\"晚餐继续吃成都火锅。\",\"transport\":\"步行\",\"costHint\":\"人均 120 元\"}"
                + "]}";
    }

    private String dayJson(int day, String theme) {
        return "{\"day\":" + day
                + ",\"theme\":\"" + theme + "\""
                + ",\"routeSummary\":\"酒店到少林寺\""
                + ",\"schedule\":[{\"time\":\"09:00\",\"title\":\"少林寺\",\"description\":\"打车前往，减少步行。\",\"transport\":\"打车\",\"costHint\":\"门票 80 元/人\"}]}";
    }

    private Food food(String city, String name, String area, String location, String externalPoiId, String taste, int averagePrice, String reason) {
        Food food = new Food(city, name, area, taste, averagePrice, reason);
        food.setLocation(location);
        food.setExternalPoiId(externalPoiId);
        return food;
    }

    private String dinnerTitle(TravelPlanDto plan, int day) {
        return plan.getDayPlans().get(day - 1).getSchedule().stream()
                .filter(item -> "FOOD".equals(item.getPlaceType()))
                .filter(item -> isDinnerSlot(item.getTime()))
                .findFirst()
                .orElseThrow()
                .getTitle();
    }

    private String foodTitle(TravelPlanDto plan, int day) {
        return plan.getDayPlans().get(day - 1).getSchedule().stream()
                .filter(item -> "FOOD".equals(item.getPlaceType()))
                .findFirst()
                .orElseThrow()
                .getTitle();
    }

    private String timeOf(TravelPlanDto plan, String title) {
        return plan.getDayPlans().stream()
                .flatMap(dayPlan -> dayPlan.getSchedule().stream())
                .filter(item -> title.equals(item.getTitle()))
                .findFirst()
                .orElseThrow()
                .getTime();
    }

    private int minutes(String time) {
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private void assertTimesAscending(List<String> times) {
        for (int index = 1; index < times.size(); index++) {
            assertTrue(minutes(times.get(index)) >= minutes(times.get(index - 1)),
                    "日程时间必须按真实计算结果升序展示");
        }
    }

    private List<String> scheduleDescriptions(TravelPlanDto plan) {
        return plan.getDayPlans().stream()
                .flatMap(dayPlan -> dayPlan.getSchedule().stream())
                .map(TravelPlanDto.ScheduleItem::getDescription)
                .collect(Collectors.toList());
    }

    private int budgetAmount(TravelPlanDto plan, String itemName) {
        return plan.getBudgetItems().stream()
                .filter(item -> item.getName().contains(itemName))
                .findFirst()
                .orElseThrow()
                .getAmount();
    }

    private long countSchedulePlaceType(TravelPlanDto.DayPlan dayPlan, String placeType) {
        return dayPlan.getSchedule().stream()
                .filter(item -> placeType.equals(item.getPlaceType()))
                .count();
    }

    private boolean isDinnerSlot(String time) {
        if (time == null || time.length() < 2) {
            return false;
        }
        try {
            return Integer.parseInt(time.substring(0, 2)) >= 17;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private void assertVisibleMockCopyIsChinese(TravelPlanDto plan) {
        StringBuilder visibleText = new StringBuilder();
        visibleText.append(plan.getTitle()).append('\n')
                .append(plan.getOverview()).append('\n')
                .append(plan.getPlanningStrategy()).append('\n')
                .append(String.join("\n", plan.getTips())).append('\n');
        for (TravelPlanDto.DayPlan dayPlan : plan.getDayPlans()) {
            visibleText.append(dayPlan.getTheme()).append('\n')
                    .append(dayPlan.getRouteSummary()).append('\n');
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                visibleText.append(item.getDescription()).append('\n')
                        .append(item.getTransport()).append('\n')
                        .append(item.getCostHint()).append('\n');
            }
        }
        for (TravelPlanDto.BudgetItem item : plan.getBudgetItems()) {
            visibleText.append(item.getName()).append('\n')
                    .append(item.getDescription()).append('\n');
        }

        List.of(
                "Local mock",
                "local AI travel plan",
                "candidate",
                "Ticket price follows",
                "Average price follows",
                "Walk or short ride",
                "Estimated from total budget",
                "Reserve for tickets",
                "Local transport"
        ).forEach(englishCopy -> assertFalse(visibleText.toString().contains(englishCopy),
                "本地演示结果不应出现英文占位文案：" + englishCopy));
    }

    private static class FixedLlmClient implements LlmClient {
        private final String rawResponse;

        FixedLlmClient(String rawResponse) {
            this.rawResponse = rawResponse;
        }

        @Override
        public String generateTravelPlan(TravelRequestDto request, String prompt) {
            return rawResponse;
        }

        @Override
        public LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan) {
            return new LlmPlanTextDto("fixed", "", List.of(), true);
        }
    }
}
