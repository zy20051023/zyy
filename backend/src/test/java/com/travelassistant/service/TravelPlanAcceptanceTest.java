package com.travelassistant.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.LlmPlanTextDto;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.scenicprice.service.ScenicTicketPriceViewMapper;
import com.travelassistant.service.ai.AiPlanPromptBuilder;
import com.travelassistant.service.ai.AiPlanResponseParser;
import com.travelassistant.service.ai.AiPlanValidator;
import com.travelassistant.service.ai.AiTravelPlannerService;
import com.travelassistant.service.ai.DayClusterPlanner;
import com.travelassistant.service.ai.FoodRanker;
import com.travelassistant.service.ai.HotelRanker;
import com.travelassistant.service.ai.ItineraryPlannerCore;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TravelPlanAcceptanceTest {
    @Test
    void requestedScenicMealVarietyAndHotelMapReadinessWorkTogether() {
        TravelPlanDto plan = service(aiJsonWithoutRequestedScenic()).generate(luoyangRequest(), luoyangResources());

        assertTrue(plan.getDayPlans().stream()
                .flatMap(day -> day.getSchedule().stream())
                .anyMatch(item -> "白马寺".equals(item.getTitle())), "点名景点白马寺必须落到最终日程");

        List<String> dinners = plan.getDayPlans().stream()
                .flatMap(day -> day.getSchedule().stream())
                .filter(item -> "FOOD".equals(item.getPlaceType()))
                .map(TravelPlanDto.ScheduleItem::getTitle)
                .collect(Collectors.toList());
        assertEquals(dinners.size(), dinners.stream().distinct().count(), "多天餐饮不应重复同一家店");

        Set<String> visibleHotelLocations = plan.getHotels().stream()
                .filter(hotel -> "UNKNOWN".equalsIgnoreCase(hotel.getPriceConfidence()))
                .map(TravelPlanDto.HotelRecommendation::getLocation)
                .filter(location -> location != null && !location.isBlank())
                .collect(Collectors.toSet());
        assertTrue(visibleHotelLocations.isEmpty(), "价格待确认酒店不应继续携带地图坐标进入前端地图候选");

        List<String> routeSummaries = plan.getDayPlans().stream()
                .map(TravelPlanDto.DayPlan::getRouteSummary)
                .collect(Collectors.toList());
        assertFalse(routeSummaries.stream().anyMatch(summary -> summary != null && summary.contains("远郊")), "路线摘要不应保留已被修正掉的远郊餐饮");

        TravelPlanDto.ScheduleItem grottoItem = plan.getDayPlans().stream()
                .flatMap(day -> day.getSchedule().stream())
                .filter(item -> "龙门石窟".equals(item.getTitle()))
                .findFirst()
                .orElseThrow();
        assertEquals("SCENIC", grottoItem.getPlaceType(), "AI 原始景点日程也应补齐地点类型，避免前端地图漏点");
        assertEquals("112.470,34.560", grottoItem.getLocation(), "AI 原始景点日程也应继承候选景点坐标");
    }

    private AiTravelPlannerService service(String rawLlmResponse) {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        ScenicTicketPriceViewMapper ticketPriceViewMapper = new ScenicTicketPriceViewMapper();
        GeoFeatureService geoFeatureService = new GeoFeatureService();
        FoodRanker foodRanker = new FoodRanker(geoFeatureService);
        HotelRanker hotelRanker = new HotelRanker();
        DayClusterPlanner dayClusterPlanner = new DayClusterPlanner(geoFeatureService);
        ItineraryPlannerCore itineraryPlannerCore = new ItineraryPlannerCore(foodRanker, hotelRanker, dayClusterPlanner);
        return new AiTravelPlannerService(
                properties,
                new FixedLlmClient(rawLlmResponse),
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

    private TravelRequestDto luoyangRequest() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("洛阳");
        request.setDays(2);
        request.setPeopleCount(2);
        request.setPeopleType("家庭");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setArrivalTransport("高铁");
        request.setCityTransport("打车");
        request.setTravelStyle("慢节奏");
        request.setScenicPreferences(List.of("自然风景", "博物馆", "休闲娱乐", "美食"));
        request.setFoodPreference("本地特色");
        request.setHotelPreference("舒适型");
        request.setSpecialNeeds("想去白马寺，不要天天吃同一种");
        return request;
    }

    private DestinationResourceService.DestinationResources luoyangResources() {
        ScenicSpot museum = new ScenicSpot("洛阳", "洛阳博物馆", "博物馆", "博物馆", "聂泰路", 0, 4.7, 90, 2, "适合了解洛阳历史。");
        museum.setLocation("112.430,34.620");
        ScenicSpot baimasi = new ScenicSpot("洛阳", "白马寺", "历史文化", "历史文化,寺庙", "洛龙区白马寺镇", 35, 4.6, 88, 2, "用户点名想去，应优先纳入行程。");
        baimasi.setLocation("112.610,34.720");
        ScenicSpot grotto = new ScenicSpot("洛阳", "龙门石窟", "世界遗产", "历史文化,自然风景", "龙门大道", 90, 4.8, 96, 3, "洛阳代表景点。");
        grotto.setLocation("112.470,34.560");

        Hotel unknownHotel = new Hotel("洛阳", "洛阳待确认酒店", "洛阳站", "舒适型", 0, 4.7, "价格待确认。");
        unknownHotel.setPriceLabel("价格待确认");
        unknownHotel.setPriceConfidence("UNKNOWN");
        unknownHotel.setLocation("");
        unknownHotel.setExternalPoiId("hotel-unknown");
        Hotel knownHotel = new Hotel("洛阳", "洛阳舒适酒店", "洛阳站", "舒适型", 300, 4.5, "交通便利。");
        knownHotel.setPriceLabel("约 300 元/晚");
        knownHotel.setPriceConfidence("ESTIMATED");
        knownHotel.setLocation("112.450,34.680");
        knownHotel.setExternalPoiId("hotel-known");

        Food waterTable = food("洛阳水席", "老城", "112.470,34.690", "food-water-table", "本地特色,宴席", 60);
        Food donkeySoup = food("驴肉汤", "白马寺镇", "112.615,34.725", "food-donkey-soup", "汤,本地特色", 28);
        Food farHotpot = food("远郊火锅", "远郊", "112.800,34.900", "food-far-hotpot", "火锅,本地特色", 118);

        return new DestinationResourceService.DestinationResources(
                "洛阳",
                List.of(museum, baimasi, grotto),
                List.of(unknownHotel, knownHotel),
                List.of(waterTable, donkeySoup, farHotpot),
                false,
                true
        );
    }

    private Food food(String name, String area, String location, String externalPoiId, String taste, int averagePrice) {
        Food food = new Food("洛阳", name, area, taste, averagePrice, "测试餐饮");
        food.setLocation(location);
        food.setExternalPoiId(externalPoiId);
        return food;
    }

    private String aiJsonWithoutRequestedScenic() {
        return "{"
                + "\"title\":\"洛阳2日AI旅行计划\","
                + "\"overview\":\"AI 漏选了用户点名景点，只安排博物馆和石窟。\","
                + "\"understoodNeeds\":[\"想去白马寺\"],"
                + "\"planningStrategy\":\"按博物馆和自然风景安排\","
                + "\"selectedScenicSpotNames\":[\"洛阳博物馆\",\"龙门石窟\"],"
                + "\"selectedHotelNames\":[\"洛阳待确认酒店\",\"洛阳舒适酒店\"],"
                + "\"selectedFoodNames\":[\"远郊火锅\"],"
                + "\"dayPlans\":["
                + "{\"day\":1,\"theme\":\"博物馆与城市漫游\",\"routeSummary\":\"洛阳博物馆 -> 远郊火锅\",\"schedule\":[{\"time\":\"09:00\",\"title\":\"洛阳博物馆\",\"description\":\"参观博物馆。\",\"transport\":\"地铁公交\",\"costHint\":\"免费\"}]},"
                + "{\"day\":2,\"theme\":\"世界遗产\",\"routeSummary\":\"龙门石窟 -> 远郊火锅\",\"schedule\":[{\"time\":\"09:00\",\"title\":\"龙门石窟\",\"description\":\"游览石窟。\",\"transport\":\"地铁公交\",\"costHint\":\"门票待确认\"}]}"
                + "],"
                + "\"budgetItems\":[{\"name\":\"门票体验\",\"amount\":300,\"description\":\"门票预算\"}],"
                + "\"tips\":[\"出发前确认预约要求。\"]"
                + "}";
    }

    private static class FixedLlmClient implements com.travelassistant.external.client.LlmClient {
        private final String raw;

        private FixedLlmClient(String raw) {
            this.raw = raw;
        }

        @Override
        public String generateTravelPlan(TravelRequestDto request, String prompt) {
            return raw;
        }

        @Override
        public LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan) {
            return new LlmPlanTextDto("fixed", "", List.of(), true);
        }
    }
}
