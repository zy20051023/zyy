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
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TravelPlanLlmEnhancementTest {
    @Test
    void generateUsesLlmOverviewAndAppendsLlmTipsWhenEnabled() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        LlmClient llmClient = (request, plan) -> new LlmPlanTextDto(
                "openai-compatible",
                "大模型增强后的成都慢节奏三日行程概览。",
                List.of("大模型提示：第一天减少跨城移动。", "大模型提示：提前预约热门景点。"),
                false
        );
        TravelPlanService service = service(properties, llmClient);

        TravelPlanDto plan = service.generate(request());

        assertEquals("大模型增强后的成都慢节奏三日行程概览。", plan.getOverview());
        assertTrue(plan.getTips().stream().anyMatch(tip -> tip.contains("第一天减少跨城移动")));
        assertTrue(plan.getTips().stream().anyMatch(tip -> tip.contains("天气与穿衣")));
    }

    @Test
    void generateKeepsRuleBasedPlanAndAddsNoticeWhenLlmFails() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setLlmEnabled(true);
        LlmClient llmClient = (request, plan) -> {
            throw new IllegalStateException("llm unavailable");
        };
        TravelPlanService service = service(properties, llmClient);

        TravelPlanDto plan = service.generate(request());

        assertTrue(plan.getOverview().contains("本次为情侣2人出行"));
        assertTrue(plan.getTips().stream().anyMatch(tip -> tip.contains("大模型文案增强暂时不可用")));
    }

    private TravelPlanService service(ExternalInfoProperties properties, LlmClient llmClient) {
        ScenicSpotRepository scenicSpotRepository = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepository = mock(HotelRepository.class);
        FoodRepository foodRepository = mock(FoodRepository.class);
        ExternalInfoService externalInfoService = mock(ExternalInfoService.class);

        when(scenicSpotRepository.findByCity("成都")).thenReturn(scenicSpots());
        when(hotelRepository.findByCity("成都")).thenReturn(hotels());
        when(foodRepository.findByCity("成都")).thenReturn(foods());
        when(externalInfoService.enrich(any(), any())).thenReturn(externalInfo());

        return new TravelPlanService(
                scenicSpotRepository,
                hotelRepository,
                foodRepository,
                externalInfoService,
                properties,
                llmClient,
                new DestinationResourceService(scenicSpotRepository, hotelRepository, foodRepository, properties)
        );
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setDays(2);
        request.setPeopleCount(2);
        request.setPeopleType("情侣");
        request.setBudget(BigDecimal.valueOf(2600));
        request.setArrivalTransport("高铁");
        request.setCityTransport("地铁公交");
        request.setTravelStyle("慢节奏");
        request.setScenicPreferences(List.of("历史文化", "美食"));
        request.setFoodPreference("本地特色");
        request.setHotelPreference("舒适型");
        request.setSpecialNeeds("不想走太多路");
        return request;
    }

    private List<ScenicSpot> scenicSpots() {
        return List.of(
                new ScenicSpot("成都", "宽窄巷子", "历史文化", "历史文化,美食", "成都市青羊区", 0, 4.6, 92, 2, "适合体验老成都街巷。"),
                new ScenicSpot("成都", "武侯祠", "历史文化", "历史文化", "成都市武侯区", 50, 4.7, 90, 3, "适合理解三国文化。"),
                new ScenicSpot("成都", "锦里", "休闲娱乐", "美食,拍照打卡", "成都市武侯区", 0, 4.4, 88, 2, "适合晚间散步和小吃。"),
                new ScenicSpot("成都", "人民公园", "休闲娱乐", "休闲娱乐", "成都市青羊区", 0, 4.5, 80, 2, "适合慢节奏喝茶休息。")
        );
    }

    private List<Hotel> hotels() {
        return List.of(
                new Hotel("成都", "春熙路舒适酒店", "春熙路", "舒适型", 360, 4.6, "交通便利，适合首次到访。")
        );
    }

    private List<Food> foods() {
        return List.of(
                new Food("成都", "担担面", "锦里", "本地特色", 28, "经典本地小吃。"),
                new Food("成都", "钟水饺", "春熙路", "本地特色", 32, "适合午餐简餐。")
        );
    }

    private ExternalInfoDto externalInfo() {
        ExternalInfoDto info = new ExternalInfoDto();
        info.setEnabled(true);
        info.setWeatherSummary("成都天气温和，建议携带薄外套。");
        info.setRouteSummary("路线已按地铁公交优化。");
        info.getSources().add("mock 天气服务");
        return info;
    }
}
