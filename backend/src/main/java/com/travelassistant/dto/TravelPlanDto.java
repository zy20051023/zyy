package com.travelassistant.dto;

import com.travelassistant.external.dto.ExternalInfoDto;

import java.util.ArrayList;
import java.util.List;

public class TravelPlanDto {
    private String title;
    private String city;
    private int days;
    private String overview;
    private List<String> understoodNeeds = new ArrayList<>();
    private String planningStrategy;
    private List<DayPlan> dayPlans = new ArrayList<>();
    private List<ScenicRecommendation> scenicSpots = new ArrayList<>();
    private List<HotelRecommendation> hotels = new ArrayList<>();
    private List<FoodRecommendation> foods = new ArrayList<>();
    private List<BudgetItem> budgetItems = new ArrayList<>();
    private List<String> tips = new ArrayList<>();
    private ExternalInfoDto externalInfo;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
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

    public List<DayPlan> getDayPlans() {
        return dayPlans;
    }

    public void setDayPlans(List<DayPlan> dayPlans) {
        this.dayPlans = dayPlans;
    }

    public List<ScenicRecommendation> getScenicSpots() {
        return scenicSpots;
    }

    public void setScenicSpots(List<ScenicRecommendation> scenicSpots) {
        this.scenicSpots = scenicSpots;
    }

    public List<HotelRecommendation> getHotels() {
        return hotels;
    }

    public void setHotels(List<HotelRecommendation> hotels) {
        this.hotels = hotels;
    }

    public List<FoodRecommendation> getFoods() {
        return foods;
    }

    public void setFoods(List<FoodRecommendation> foods) {
        this.foods = foods;
    }

    public List<BudgetItem> getBudgetItems() {
        return budgetItems;
    }

    public void setBudgetItems(List<BudgetItem> budgetItems) {
        this.budgetItems = budgetItems;
    }

    public List<String> getTips() {
        return tips;
    }

    public void setTips(List<String> tips) {
        this.tips = tips;
    }

    public ExternalInfoDto getExternalInfo() {
        return externalInfo;
    }

    public void setExternalInfo(ExternalInfoDto externalInfo) {
        this.externalInfo = externalInfo;
    }

    public static class DayPlan {
        private int day;
        private String theme;
        private String routeSummary;
        private List<ScheduleItem> schedule = new ArrayList<>();

        public int getDay() {
            return day;
        }

        public void setDay(int day) {
            this.day = day;
        }

        public String getTheme() {
            return theme;
        }

        public void setTheme(String theme) {
            this.theme = theme;
        }

        public String getRouteSummary() {
            return routeSummary;
        }

        public void setRouteSummary(String routeSummary) {
            this.routeSummary = routeSummary;
        }

        public List<ScheduleItem> getSchedule() {
            return schedule;
        }

        public void setSchedule(List<ScheduleItem> schedule) {
            this.schedule = schedule;
        }
    }

    public static class ScheduleItem {
        private String time;
        private String title;
        private String description;
        private String transport;
        private String costHint;
        private String candidateId;
        private String location;
        private String placeType;

        public String getTime() {
            return time;
        }

        public void setTime(String time) {
            this.time = time;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getTransport() {
            return transport;
        }

        public void setTransport(String transport) {
            this.transport = transport;
        }

        public String getCostHint() {
            return costHint;
        }

        public void setCostHint(String costHint) {
            this.costHint = costHint;
        }

        public String getCandidateId() {
            return candidateId;
        }

        public void setCandidateId(String candidateId) {
            this.candidateId = candidateId;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public String getPlaceType() {
            return placeType;
        }

        public void setPlaceType(String placeType) {
            this.placeType = placeType;
        }
    }

    public static class ScenicRecommendation {
        private String name;
        private String type;
        private List<String> tags = new ArrayList<>();
        private String address;
        private String location;
        private int ticketPrice;
        private boolean ticketPriceKnown = true;
        private String ticketPriceLabel;
        private double rating;
        private int suggestedHours;
        private String reason;
        private double score;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public List<String> getTags() {
            return tags;
        }

        public void setTags(List<String> tags) {
            this.tags = tags;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public int getTicketPrice() {
            return ticketPrice;
        }

        public void setTicketPrice(int ticketPrice) {
            this.ticketPrice = ticketPrice;
        }

        public boolean isTicketPriceKnown() {
            return ticketPriceKnown;
        }

        public void setTicketPriceKnown(boolean ticketPriceKnown) {
            this.ticketPriceKnown = ticketPriceKnown;
        }

        public String getTicketPriceLabel() {
            return ticketPriceLabel;
        }

        public void setTicketPriceLabel(String ticketPriceLabel) {
            this.ticketPriceLabel = ticketPriceLabel;
        }

        public double getRating() {
            return rating;
        }

        public void setRating(double rating) {
            this.rating = rating;
        }

        public int getSuggestedHours() {
            return suggestedHours;
        }

        public void setSuggestedHours(int suggestedHours) {
            this.suggestedHours = suggestedHours;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }

        public double getScore() {
            return score;
        }

        public void setScore(double score) {
            this.score = score;
        }
    }

    public static class HotelRecommendation {
        private String name;
        private String area;
        private String level;
        private int pricePerNight;
        private String location;
        private String priceLabel;
        private String priceConfidence;
        private double rating;
        private String reason;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getArea() {
            return area;
        }

        public void setArea(String area) {
            this.area = area;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }

        public int getPricePerNight() {
            return pricePerNight;
        }

        public void setPricePerNight(int pricePerNight) {
            this.pricePerNight = pricePerNight;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public String getPriceLabel() {
            return priceLabel;
        }

        public void setPriceLabel(String priceLabel) {
            this.priceLabel = priceLabel;
        }

        public String getPriceConfidence() {
            return priceConfidence;
        }

        public void setPriceConfidence(String priceConfidence) {
            this.priceConfidence = priceConfidence;
        }

        public double getRating() {
            return rating;
        }

        public void setRating(double rating) {
            this.rating = rating;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    public static class FoodRecommendation {
        private String name;
        private String area;
        private String location;
        private String taste;
        private int averagePrice;
        private String reason;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getArea() {
            return area;
        }

        public void setArea(String area) {
            this.area = area;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public String getTaste() {
            return taste;
        }

        public void setTaste(String taste) {
            this.taste = taste;
        }

        public int getAveragePrice() {
            return averagePrice;
        }

        public void setAveragePrice(int averagePrice) {
            this.averagePrice = averagePrice;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }

    public static class BudgetItem {
        private String name;
        private int amount;
        private String description;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getAmount() {
            return amount;
        }

        public void setAmount(int amount) {
            this.amount = amount;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }
}
