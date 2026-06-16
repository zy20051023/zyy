package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiPlanValidatorTest {
    private final AiPlanValidator validator = new AiPlanValidator();

    @Test
    void acceptsNamesFromCandidatePool() {
        assertDoesNotThrow(() -> validator.validate(validResponse("少林寺"), resources(), 1));
    }

    @Test
    void rejectsHallucinatedScenicSpot() {
        assertThrows(AiTravelPlanningException.class,
                () -> validator.validate(validResponse("不存在的天空花园"), resources(), 1));
    }

    @Test
    void rejectsMismatchedDayCount() {
        assertThrows(AiTravelPlanningException.class,
                () -> validator.validate(validResponse("少林寺"), resources(), 2));
    }

    private AiPlanResponse validResponse(String scenicName) {
        AiPlanResponse response = new AiPlanResponse();
        response.setOverview("AI overview");
        response.setPlanningStrategy("慢节奏路线");
        response.setSelectedScenicSpotNames(List.of(scenicName));
        response.setSelectedHotelNames(List.of("郑州舒适酒店"));
        response.setSelectedFoodNames(List.of("胡辣汤"));
        response.setDayPlans(List.of(dayPlan()));
        response.setBudgetItems(List.of(budgetItem()));
        return response;
    }

    private TravelPlanDto.DayPlan dayPlan() {
        TravelPlanDto.DayPlan day = new TravelPlanDto.DayPlan();
        day.setDay(1);
        day.setTheme("抵达适应");
        day.setRouteSummary("酒店到少林寺");
        day.setSchedule(List.of(scheduleItem()));
        return day;
    }

    private TravelPlanDto.ScheduleItem scheduleItem() {
        TravelPlanDto.ScheduleItem item = new TravelPlanDto.ScheduleItem();
        item.setTime("09:00");
        item.setTitle("少林寺");
        item.setDescription("文化体验");
        item.setTransport("打车");
        item.setCostHint("门票 80 元");
        return item;
    }

    private TravelPlanDto.BudgetItem budgetItem() {
        TravelPlanDto.BudgetItem item = new TravelPlanDto.BudgetItem();
        item.setName("门票体验");
        item.setAmount(240);
        item.setDescription("少林寺门票");
        return item;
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
}
