package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelPlanDto;

import java.util.ArrayList;
import java.util.List;

public class AiPlanResponse {
    private String title;
    private String overview;
    private List<String> understoodNeeds = new ArrayList<>();
    private String planningStrategy;
    private List<String> selectedScenicSpotNames = new ArrayList<>();
    private List<String> selectedHotelNames = new ArrayList<>();
    private List<String> selectedFoodNames = new ArrayList<>();
    private List<TravelPlanDto.DayPlan> dayPlans = new ArrayList<>();
    private List<TravelPlanDto.BudgetItem> budgetItems = new ArrayList<>();
    private List<String> tips = new ArrayList<>();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public List<String> getUnderstoodNeeds() {
        return understoodNeeds;
    }

    public void setUnderstoodNeeds(List<String> understoodNeeds) {
        this.understoodNeeds = understoodNeeds;
    }

    public String getPlanningStrategy() {
        return planningStrategy;
    }

    public void setPlanningStrategy(String planningStrategy) {
        this.planningStrategy = planningStrategy;
    }

    public List<String> getSelectedScenicSpotNames() {
        return selectedScenicSpotNames;
    }

    public void setSelectedScenicSpotNames(List<String> selectedScenicSpotNames) {
        this.selectedScenicSpotNames = selectedScenicSpotNames;
    }

    public List<String> getSelectedHotelNames() {
        return selectedHotelNames;
    }

    public void setSelectedHotelNames(List<String> selectedHotelNames) {
        this.selectedHotelNames = selectedHotelNames;
    }

    public List<String> getSelectedFoodNames() {
        return selectedFoodNames;
    }

    public void setSelectedFoodNames(List<String> selectedFoodNames) {
        this.selectedFoodNames = selectedFoodNames;
    }

    public List<TravelPlanDto.DayPlan> getDayPlans() {
        return dayPlans;
    }

    public void setDayPlans(List<TravelPlanDto.DayPlan> dayPlans) {
        this.dayPlans = dayPlans;
    }

    public List<TravelPlanDto.BudgetItem> getBudgetItems() {
        return budgetItems;
    }

    public void setBudgetItems(List<TravelPlanDto.BudgetItem> budgetItems) {
        this.budgetItems = budgetItems;
    }

    public List<String> getTips() {
        return tips;
    }

    public void setTips(List<String> tips) {
        this.tips = tips;
    }
}
