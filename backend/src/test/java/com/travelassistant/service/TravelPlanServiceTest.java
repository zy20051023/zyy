package com.travelassistant.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class TravelPlanServiceTest {
    @Autowired
    private TravelPlanService service;

    private TravelRequestDto request;

    @BeforeEach
    void setUp() {
        request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setDays(3);
        request.setPeopleCount(2);
        request.setPeopleType("情侣");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setArrivalTransport("高铁");
        request.setCityTransport("地铁公交");
        request.setTravelStyle("慢节奏");
        request.setScenicPreferences(List.of("历史文化", "美食", "拍照打卡"));
        request.setFoodPreference("本地特色");
        request.setHotelPreference("舒适型");
        request.setSpecialNeeds("不想走太多路");
    }

    @Test
    void generateCreatesCompleteTravelPlan() {
        TravelPlanDto plan = service.generate(request);

        assertEquals("成都3日智能旅行计划", plan.getTitle());
        assertEquals(3, plan.getDayPlans().size());
        assertFalse(plan.getScenicSpots().isEmpty());
        assertFalse(plan.getHotels().isEmpty());
        assertFalse(plan.getFoods().isEmpty());
        assertFalse(plan.getBudgetItems().isEmpty());
        assertFalse(plan.getTips().isEmpty());
        assertNotNull(plan.getExternalInfo());
        assertFalse(plan.getExternalInfo().getSources().isEmpty());
    }

    @Test
    void unknownCityDoesNotFallbackToChengduSeedData() {
        request.setDestinationCity("郑州");

        TravelPlanDto plan = service.generate(request);

        assertEquals("郑州3日智能旅行计划", plan.getTitle());
        assertEquals("郑州", plan.getCity());
        assertFalse(plan.getScenicSpots().stream().anyMatch(spot -> spot.getName().contains("宽窄巷子")));
        assertFalse(plan.getScenicSpots().stream().anyMatch(spot -> spot.getName().contains("武侯祠")));
        assertFalse(plan.getScenicSpots().stream().anyMatch(spot -> spot.getName().contains("成都大熊猫")));
        assertFalse(plan.getScenicSpots().stream().anyMatch(spot -> spot.getAddress().contains("成都")));
        assertFalse(plan.getHotels().stream().anyMatch(hotel -> hotel.getName().contains("春熙路")));
        assertFalse(plan.getFoods().stream().anyMatch(food -> food.getName().contains("成都")));
        assertFalse(plan.getTips().stream().noneMatch(tip -> tip.contains("郑州") && tip.contains("数据")));
    }

    @Test
    void optionsComeFromDatabaseSeedData() {
        assertFalse(service.getOptions().get("cities").isEmpty());
    }

    @Test
    void budgetUsesActualSelectedTicketPrices() {
        request.setDestinationCity("南阳");

        TravelPlanDto plan = service.generate(request);

        int expectedTicketTotal = plan.getScenicSpots().stream()
                .mapToInt(TravelPlanDto.ScenicRecommendation::getTicketPrice)
                .sum() * request.getPeopleCount();
        TravelPlanDto.BudgetItem ticketBudget = plan.getBudgetItems().stream()
                .filter(item -> item.getName().contains("门票"))
                .findFirst()
                .orElseThrow();
        assertTrue(plan.getScenicSpots().stream().allMatch(spot -> spot.getTicketPrice() == 0));
        assertEquals(expectedTicketTotal, ticketBudget.getAmount());
    }
}
