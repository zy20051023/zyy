package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AiPlanValidator {
    public void validate(AiPlanResponse response, DestinationResources resources, int expectedDays) {
        rejectUnknownNames("景点", response.getSelectedScenicSpotNames(), scenicNames(resources));
        rejectUnknownNames("酒店", response.getSelectedHotelNames(), hotelNames(resources));
        rejectUnknownNames("美食", response.getSelectedFoodNames(), foodNames(resources));
        validateDayPlans(response.getDayPlans(), expectedDays);
        validateBudget(response.getBudgetItems());
    }

    private void rejectUnknownNames(String label, List<String> selectedNames, Set<String> allowedNames) {
        if (selectedNames == null) {
            return;
        }
        for (String name : selectedNames) {
            if (name == null || name.trim().isEmpty()) {
                continue;
            }
            if (!allowedNames.contains(name.trim())) {
                throw new AiTravelPlanningException("AI 规划包含未在候选数据中的" + label + "：" + name);
            }
        }
    }

    private void validateDayPlans(List<TravelPlanDto.DayPlan> dayPlans, int expectedDays) {
        if (dayPlans == null || dayPlans.size() != expectedDays) {
            throw new AiTravelPlanningException("AI 规划天数与用户输入不一致");
        }
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            if (dayPlan.getSchedule() == null || dayPlan.getSchedule().isEmpty()) {
                throw new AiTravelPlanningException("AI 规划存在空的每日安排");
            }
        }
    }

    private void validateBudget(List<TravelPlanDto.BudgetItem> budgetItems) {
        if (budgetItems == null || budgetItems.isEmpty()) {
            throw new AiTravelPlanningException("AI 规划缺少预算拆分");
        }
        for (TravelPlanDto.BudgetItem item : budgetItems) {
            if (item.getAmount() < 0) {
                throw new AiTravelPlanningException("AI 规划预算金额不能为负数");
            }
        }
    }

    private Set<String> scenicNames(DestinationResources resources) {
        return resources.getScenicSpots().stream()
                .map(spot -> spot.getName().trim())
                .collect(Collectors.toSet());
    }

    private Set<String> hotelNames(DestinationResources resources) {
        return resources.getHotels().stream()
                .map(hotel -> hotel.getName().trim())
                .collect(Collectors.toSet());
    }

    private Set<String> foodNames(DestinationResources resources) {
        return resources.getFoods().stream()
                .map(food -> food.getName().trim())
                .collect(Collectors.toSet());
    }
}
