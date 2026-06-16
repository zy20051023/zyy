package com.travelassistant.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class TravelRequestDto {
    @NotBlank(message = "目的城市不能为空")
    private String destinationCity;

    @Min(value = 1, message = "出行天数至少为 1 天")
    @Max(value = 10, message = "MVP 版本最多支持 10 天行程")
    private int days = 3;

    @Min(value = 1, message = "出行人数至少为 1 人")
    private int peopleCount = 1;

    private String peopleType = "个人";

    @NotNull(message = "预算不能为空")
    private BigDecimal budget = BigDecimal.valueOf(2000);

    private String arrivalTransport = "高铁";
    private String cityTransport = "地铁公交";
    private String travelStyle = "普通节奏";
    private List<String> scenicPreferences = new ArrayList<>();
    private String foodPreference = "本地特色";
    private String hotelPreference = "舒适型";
    private String specialNeeds = "";
    private String startDate = "";

    public String getDestinationCity() {
        return destinationCity;
    }

    public void setDestinationCity(String destinationCity) {
        this.destinationCity = destinationCity;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public int getPeopleCount() {
        return peopleCount;
    }

    public void setPeopleCount(int peopleCount) {
        this.peopleCount = peopleCount;
    }

    public String getPeopleType() {
        return peopleType;
    }

    public void setPeopleType(String peopleType) {
        this.peopleType = peopleType;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    public String getArrivalTransport() {
        return arrivalTransport;
    }

    public void setArrivalTransport(String arrivalTransport) {
        this.arrivalTransport = arrivalTransport;
    }

    public String getCityTransport() {
        return cityTransport;
    }

    public void setCityTransport(String cityTransport) {
        this.cityTransport = cityTransport;
    }

    public String getTravelStyle() {
        return travelStyle;
    }

    public void setTravelStyle(String travelStyle) {
        this.travelStyle = travelStyle;
    }

    public List<String> getScenicPreferences() {
        return scenicPreferences;
    }

    public void setScenicPreferences(List<String> scenicPreferences) {
        this.scenicPreferences = scenicPreferences;
    }

    public String getFoodPreference() {
        return foodPreference;
    }

    public void setFoodPreference(String foodPreference) {
        this.foodPreference = foodPreference;
    }

    public String getHotelPreference() {
        return hotelPreference;
    }

    public void setHotelPreference(String hotelPreference) {
        this.hotelPreference = hotelPreference;
    }

    public String getSpecialNeeds() {
        return specialNeeds;
    }

    public void setSpecialNeeds(String specialNeeds) {
        this.specialNeeds = specialNeeds;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }
}
