package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ItineraryPlannerCore {
    private final FoodRanker foodRanker;
    private final HotelRanker hotelRanker;
    private final DayClusterPlanner dayClusterPlanner;

    public ItineraryPlannerCore(FoodRanker foodRanker,
                                HotelRanker hotelRanker,
                                DayClusterPlanner dayClusterPlanner) {
        this.foodRanker = foodRanker;
        this.hotelRanker = hotelRanker;
        this.dayClusterPlanner = dayClusterPlanner;
    }

    public PlannerResult apply(TravelRequestDto request,
                               List<TravelPlanDto.DayPlan> dayPlans,
                               List<String> selectedHotelNames,
                               List<String> selectedFoodNames,
                               List<Hotel> hotels,
                               List<Food> allFoods,
                               List<ScenicSpot> scenicSpots) {
        List<Food> selectedFoods = selectedFoodModels(selectedFoodNames, allFoods);
        List<TravelPlanDto.DayPlan> enrichedDayPlans = enrichScenicScheduleItems(dayPlans, scenicSpots);
        enrichedDayPlans = enrichFoodScheduleItems(enrichedDayPlans, allFoods);
        List<TravelPlanDto.DayPlan> adjustedDayPlans = ensureFoodVarietyInDayPlans(request, enrichedDayPlans, selectedFoods, allFoods, scenicSpots);
        adjustedDayPlans = enrichFoodScheduleItems(adjustedDayPlans, allFoods);
        replaceRepeatedFoodItems(adjustedDayPlans, allFoods, scenicSpots);
        sortDaySchedulesByTime(adjustedDayPlans);
        normalizeMealItemsInSameSlot(adjustedDayPlans);
        applyRealisticScheduleTimes(request, adjustedDayPlans, allFoods, scenicSpots);
        sortDaySchedulesByTime(adjustedDayPlans);
        dayClusterPlanner.refreshRouteSummaries(adjustedDayPlans);
        List<String> hotelNames = hotelRanker.prioritizeHotelNames(selectedHotelNames, hotels);
        List<String> foodNames = resolveMealFoodNames(adjustedDayPlans, allFoods, selectedFoodNames);
        return new PlannerResult(adjustedDayPlans, hotelNames, foodNames);
    }

    private List<Food> selectedFoodModels(List<String> selectedNames, List<Food> candidates) {
        Map<String, Food> index = candidates.stream()
                .collect(Collectors.toMap(Food::getName, Function.identity(), (first, second) -> first));
        return selectedNames.stream()
                .map(String::trim)
                .filter(index::containsKey)
                .map(index::get)
                .collect(Collectors.toList());
    }

    private List<TravelPlanDto.DayPlan> enrichScenicScheduleItems(List<TravelPlanDto.DayPlan> dayPlans,
                                                                  List<ScenicSpot> scenicSpots) {
        if (dayPlans.isEmpty() || scenicSpots.isEmpty()) {
            return dayPlans;
        }
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            if (dayPlan.getSchedule() == null) {
                dayPlan.setSchedule(new ArrayList<>());
            }
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                ScenicSpot scenic = findMatchingScenic(item.getTitle(), scenicSpots);
                if (scenic == null) {
                    continue;
                }
                if (!StringUtils.hasText(item.getPlaceType())) {
                    item.setPlaceType("SCENIC");
                }
                if (!StringUtils.hasText(item.getLocation())) {
                    item.setLocation(scenic.getLocation());
                }
                if (!StringUtils.hasText(item.getCandidateId())) {
                    item.setCandidateId(firstNonBlank(scenic.getExternalPoiId(), buildScenicCandidateId(scenic)));
                }
            }
        }
        return dayPlans;
    }

    private ScenicSpot findMatchingScenic(String title, List<ScenicSpot> scenicSpots) {
        String normalizedTitle = normalize(title);
        if (!StringUtils.hasText(normalizedTitle)) {
            return null;
        }
        return scenicSpots.stream()
                .filter(spot -> matchesScenicTitle(normalizedTitle, normalize(spot.getName())))
                .findFirst()
                .orElse(null);
    }

    private boolean matchesScenicTitle(String title, String scenicName) {
        return StringUtils.hasText(scenicName)
                && (title.equals(scenicName) || title.contains(scenicName) || scenicName.contains(title));
    }

    private List<TravelPlanDto.DayPlan> enrichFoodScheduleItems(List<TravelPlanDto.DayPlan> dayPlans,
                                                                List<Food> foods) {
        if (dayPlans.isEmpty() || foods.isEmpty()) {
            return dayPlans;
        }
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            if (dayPlan.getSchedule() == null) {
                dayPlan.setSchedule(new ArrayList<>());
            }
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                Food food = findMatchingFood(item.getTitle(), foods);
                if (food != null) {
                    applyFoodToScheduleItem(item, food);
                }
            }
        }
        return dayPlans;
    }

    private Food findMatchingFood(String title, List<Food> foods) {
        String normalizedTitle = normalize(title);
        if (!StringUtils.hasText(normalizedTitle)) {
            return null;
        }
        return foods.stream()
                .filter(food -> matchesFoodTitle(normalizedTitle, normalize(food.getName())))
                .findFirst()
                .orElse(null);
    }

    private boolean matchesFoodTitle(String title, String foodName) {
        return StringUtils.hasText(foodName)
                && (title.equals(foodName) || title.contains(foodName));
    }

    private List<TravelPlanDto.DayPlan> ensureFoodVarietyInDayPlans(TravelRequestDto request,
                                                                    List<TravelPlanDto.DayPlan> dayPlans,
                                                                    List<Food> selectedFoods,
                                                                    List<Food> allFoods,
                                                                    List<ScenicSpot> scenicSpots) {
        if (dayPlans.isEmpty() || selectedFoods.isEmpty()) {
            return dayPlans;
        }
        List<TravelPlanDto.DayPlan> adjustedPlans = new ArrayList<>(dayPlans);
        Set<String> usedFoodNames = new LinkedHashSet<>();
        for (int index = 0; index < adjustedPlans.size(); index++) {
            TravelPlanDto.DayPlan dayPlan = adjustedPlans.get(index);
            if (dayPlan.getSchedule() == null) {
                dayPlan.setSchedule(new ArrayList<>());
            }
            boolean hasMealItem = false;
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                if (!mentionsFood(item, selectedFoods) && !isMealItem(item)) {
                    continue;
                }
                Food mealFood = chooseMealFood(index, dayPlan, item, selectedFoods, allFoods, scenicSpots, usedFoodNames);
                if (mealFood != null) {
                    usedFoodNames.add(mealFood.getName());
                    applyFoodToScheduleItem(item, mealFood);
                    hasMealItem = true;
                }
            }
            if (!hasMealItem) {
                Food dayFood = chooseDayFood(index, dayPlan, selectedFoods, allFoods, scenicSpots, usedFoodNames);
                if (dayFood == null) {
                    continue;
                }
                usedFoodNames.add(dayFood.getName());
                dayPlan.getSchedule().add(Math.min(dayPlan.getSchedule().size(), 2), foodScheduleItem(request, dayFood));
            }
        }
        return adjustedPlans;
    }

    private void replaceRepeatedFoodItems(List<TravelPlanDto.DayPlan> dayPlans,
                                          List<Food> allFoods,
                                          List<ScenicSpot> scenicSpots) {
        if (dayPlans.isEmpty() || allFoods.isEmpty()) {
            return;
        }
        Set<String> usedFoodNames = new LinkedHashSet<>();
        for (int dayIndex = 0; dayIndex < dayPlans.size(); dayIndex++) {
            TravelPlanDto.DayPlan dayPlan = dayPlans.get(dayIndex);
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                if (!"FOOD".equals(item.getPlaceType())) {
                    continue;
                }
                String title = item.getTitle();
                if (!usedFoodNames.contains(title)) {
                    usedFoodNames.add(title);
                    continue;
                }
                Food replacement = chooseDayFood(dayIndex, dayPlan, allFoods, allFoods, scenicSpots, usedFoodNames);
                if (replacement != null && !usedFoodNames.contains(replacement.getName())) {
                    applyFoodToScheduleItem(item, replacement);
                    usedFoodNames.add(replacement.getName());
                }
            }
        }
    }

    private void normalizeMealItemsInSameSlot(List<TravelPlanDto.DayPlan> dayPlans) {
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            if (dayPlan.getSchedule() == null || dayPlan.getSchedule().isEmpty()) {
                continue;
            }
            Set<String> usedMealSlots = new LinkedHashSet<>();
            List<TravelPlanDto.ScheduleItem> cleanedSchedule = new ArrayList<>();
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                if (!"FOOD".equals(item.getPlaceType())) {
                    cleanedSchedule.add(item);
                    continue;
                }
                String mealSlot = mealSlot(item);
                if ("OTHER".equals(mealSlot) || usedMealSlots.add(mealSlot)) {
                    cleanedSchedule.add(item);
                    continue;
                }
                if ("DINNER".equals(mealSlot) && usedMealSlots.add("LUNCH")) {
                    item.setTime(mealAnchorTime("LUNCH"));
                    cleanedSchedule.add(item);
                    continue;
                }
                if ("LUNCH".equals(mealSlot) && usedMealSlots.add("DINNER")) {
                    item.setTime(mealAnchorTime("DINNER"));
                    cleanedSchedule.add(item);
                }
            }
            dayPlan.setSchedule(cleanedSchedule);
        }
    }

    private void applyRealisticScheduleTimes(TravelRequestDto request,
                                             List<TravelPlanDto.DayPlan> dayPlans,
                                             List<Food> foods,
                                             List<ScenicSpot> scenicSpots) {
        Map<String, ScenicSpot> scenicIndex = scenicSpots.stream()
                .collect(Collectors.toMap(ScenicSpot::getName, Function.identity(), (first, second) -> first));
        Map<String, Food> foodIndex = foods.stream()
                .collect(Collectors.toMap(Food::getName, Function.identity(), (first, second) -> first));
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            if (dayPlan.getSchedule() == null || dayPlan.getSchedule().isEmpty()) {
                continue;
            }
            dayPlan.getSchedule().sort(Comparator.comparingInt(this::realisticOrderMinute));
            int cursor = dayStartMinute(request);
            TravelPlanDto.ScheduleItem previous = null;
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                if (previous != null) {
                    cursor += travelMinutes(request, previous, item);
                }
                String slot = "FOOD".equals(item.getPlaceType()) ? mealSlot(item) : "OTHER";
                if ("LUNCH".equals(slot)) {
                    cursor = alignLunch(cursor);
                } else if ("DINNER".equals(slot)) {
                    cursor = alignDinner(cursor);
                }
                cursor = roundToFiveMinutes(cursor);
                item.setTime(formatMinute(cursor));
                cursor += stayMinutes(request, item, scenicIndex, foodIndex);
                if ("LUNCH".equals(slot) && needsMiddayRest(request)) {
                    cursor += 35;
                }
                previous = item;
            }
        }
    }

    private int dayStartMinute(TravelRequestDto request) {
        String text = normalize(request.getTravelStyle())
                + normalize(request.getPeopleType())
                + normalize(request.getSpecialNeeds());
        if (containsAny(text, "慢", "休闲", "老人", "小孩", "亲子", "少走路", "午休", "不赶")) {
            return 10 * 60;
        }
        if (containsAny(text, "特种兵", "紧凑", "高强度", "多玩", "赶")) {
            return 8 * 60 + 30;
        }
        return 9 * 60;
    }

    private int stayMinutes(TravelRequestDto request,
                            TravelPlanDto.ScheduleItem item,
                            Map<String, ScenicSpot> scenicIndex,
                            Map<String, Food> foodIndex) {
        if ("SCENIC".equals(item.getPlaceType()) && scenicIndex.containsKey(item.getTitle())) {
            ScenicSpot scenic = scenicIndex.get(item.getTitle());
            int minutes = Math.max(45, Math.min(300, scenic.getSuggestedHours() * 60));
            return isSlowPace(request) ? Math.min(330, minutes + 20) : minutes;
        }
        if ("FOOD".equals(item.getPlaceType()) && foodIndex.containsKey(item.getTitle())) {
            return "DINNER".equals(mealSlot(item)) ? 90 : 70;
        }
        return 45;
    }

    private int travelMinutes(TravelRequestDto request,
                              TravelPlanDto.ScheduleItem from,
                              TravelPlanDto.ScheduleItem to) {
        double distanceKm = distanceKm(from.getLocation(), to.getLocation());
        if (distanceKm <= 0) {
            return defaultTravelMinutes(request);
        }
        String transport = normalize(request.getCityTransport()) + normalize(to.getTransport());
        int minutes;
        if (containsAny(transport, "步行", "走路")) {
            minutes = (int) Math.ceil(distanceKm / 4.2 * 60) + 5;
            return clamp(minutes, 8, 120);
        }
        if (containsAny(transport, "打车", "出租", "网约车", "自驾")) {
            minutes = (int) Math.ceil(distanceKm / 22.0 * 60) + 10;
            return clamp(minutes, 12, 70);
        }
        if (containsAny(transport, "地铁", "公交", "公共交通")) {
            minutes = (int) Math.ceil(distanceKm / 16.0 * 60) + 15;
            return clamp(minutes, 20, 90);
        }
        minutes = (int) Math.ceil(distanceKm / 18.0 * 60) + 12;
        return clamp(minutes, 15, 80);
    }

    private int defaultTravelMinutes(TravelRequestDto request) {
        String transport = normalize(request.getCityTransport());
        if (containsAny(transport, "步行", "走路")) {
            return 15;
        }
        if (containsAny(transport, "打车", "出租", "网约车", "自驾")) {
            return 20;
        }
        if (containsAny(transport, "地铁", "公交", "公共交通")) {
            return 30;
        }
        return 25;
    }

    private int alignLunch(int minute) {
        int earliest = 11 * 60 + 30;
        int preferred = 12 * 60;
        int latest = 14 * 60 + 30;
        if (minute <= earliest) {
            return preferred;
        }
        // 长时段景点不能把午餐拖成晚餐，午餐按中途就近用餐处理。
        return minute > latest ? 13 * 60 : minute;
    }

    private int alignDinner(int minute) {
        int earliest = 17 * 60 + 30;
        int preferred = 18 * 60 + 30;
        return minute <= earliest ? preferred : minute;
    }

    private boolean needsMiddayRest(TravelRequestDto request) {
        String text = normalize(request.getPeopleType()) + normalize(request.getSpecialNeeds());
        return containsAny(text, "老人", "小孩", "亲子", "少走路", "午休", "休息", "不赶");
    }

    private int realisticOrderMinute(TravelPlanDto.ScheduleItem item) {
        if ("FOOD".equals(item.getPlaceType())) {
            String slot = mealSlot(item);
            if ("LUNCH".equals(slot)) {
                return 11 * 60 + 50;
            }
            if ("DINNER".equals(slot)) {
                return 18 * 60;
            }
        }
        return scheduleMinute(item.getTime());
    }

    private boolean isSlowPace(TravelRequestDto request) {
        String text = normalize(request.getTravelStyle()) + normalize(request.getSpecialNeeds());
        return containsAny(text, "慢", "休闲", "少走路", "午休", "不赶");
    }

    private double distanceKm(String fromLocation, String toLocation) {
        double[] from = parseLocation(fromLocation);
        double[] to = parseLocation(toLocation);
        if (from == null || to == null) {
            return -1;
        }
        double earthRadiusKm = 6371.0;
        double lat1 = Math.toRadians(from[1]);
        double lat2 = Math.toRadians(to[1]);
        double deltaLat = Math.toRadians(to[1] - from[1]);
        double deltaLng = Math.toRadians(to[0] - from[0]);
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    private double[] parseLocation(String location) {
        if (!StringUtils.hasText(location)) {
            return null;
        }
        String[] parts = location.split(",");
        if (parts.length < 2) {
            return null;
        }
        try {
            return new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())};
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private int roundToFiveMinutes(int minute) {
        return ((minute + 4) / 5) * 5;
    }

    private String formatMinute(int minute) {
        int safeMinute = Math.max(0, Math.min(23 * 60 + 59, minute));
        return String.format("%02d:%02d", safeMinute / 60, safeMinute % 60);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private boolean containsAny(String text, String... keywords) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String mealSlot(TravelPlanDto.ScheduleItem item) {
        String text = normalize(item.getTitle()) + normalize(item.getDescription());
        int minute = scheduleMinute(item.getTime());
        // 餐段先看明确语义，避免“晚餐正餐”因为时间或“小吃”等词被误归到午餐。
        if (containsAny(text, "晚餐", "夜宵", "正餐")) {
            return "DINNER";
        }
        if (containsAny(text, "早餐", "午餐", "小吃", "简餐")) {
            return "LUNCH";
        }
        if (minute >= 17 * 60) {
            return "DINNER";
        }
        if (minute >= 10 * 60 && minute <= 15 * 60) {
            return "LUNCH";
        }
        return "OTHER";
    }

    private Food chooseMealFood(int dayIndex,
                                TravelPlanDto.DayPlan dayPlan,
                                TravelPlanDto.ScheduleItem mealItem,
                                List<Food> selectedFoods,
                                List<Food> allFoods,
                                List<ScenicSpot> scenicSpots,
                                Set<String> usedFoodNames) {
        Food mentionedFood = findMentionedUnusedFood(mealItem, allFoods, usedFoodNames);
        if (mentionedFood != null && ("LUNCH".equals(mealSlot(mealItem))
                || (isLunchPreferred(mentionedFood) && isDinnerSlot(mealItem)))) {
            return mentionedFood;
        }
        List<Food> slotSelectedFoods = foodsForMealSlot(selectedFoods, mealItem);
        List<Food> slotAllFoods = foodsForMealSlot(allFoods, mealItem);
        Food slotMatchedFood = chooseDayFood(dayIndex, dayPlan, slotSelectedFoods, slotAllFoods, scenicSpots, usedFoodNames);
        if (slotMatchedFood != null && !usedFoodNames.contains(slotMatchedFood.getName())) {
            return slotMatchedFood;
        }
        if (isExplicitDinnerMeal(mealItem)) {
            Food dinnerFood = chooseDayFood(
                    dayIndex,
                    dayPlan,
                    dinnerFoods(selectedFoods),
                    dinnerFoods(allFoods),
                    scenicSpots,
                    usedFoodNames
            );
            if (dinnerFood != null && !usedFoodNames.contains(dinnerFood.getName())) {
                return dinnerFood;
            }
        }
        return chooseDayFood(dayIndex, dayPlan, selectedFoods, allFoods, scenicSpots, usedFoodNames);
    }

    private Food chooseDayFood(int dayIndex,
                               TravelPlanDto.DayPlan dayPlan,
                               List<Food> selectedFoods,
                               List<Food> allFoods,
                               List<ScenicSpot> scenicSpots,
                               Set<String> usedFoodNames) {
        List<Food> safeSelectedFoods = selectedFoods == null ? List.of() : selectedFoods;
        List<Food> safeAllFoods = allFoods == null ? List.of() : allFoods;
        if (safeSelectedFoods.isEmpty() && safeAllFoods.isEmpty()) {
            return null;
        }
        ScenicSpot scenic = findFirstScenic(dayPlan, scenicSpots);
        Set<String> usedStyles = usedFoodNames.stream()
                .map(name -> foodStyleForName(name, safeAllFoods))
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Food nearestAll = foodRanker.chooseDayFood(scenic, safeAllFoods, usedFoodNames, usedStyles);
        if (nearestAll != null) {
            return nearestAll;
        }
        Food nearestSelected = foodRanker.chooseDayFood(scenic, safeSelectedFoods, usedFoodNames, usedStyles);
        if (nearestSelected != null) {
            return nearestSelected;
        }
        for (Food food : safeSelectedFoods) {
            if (!usedFoodNames.contains(food.getName())) {
                return food;
            }
        }
        return safeSelectedFoods.isEmpty() ? null : safeSelectedFoods.get(dayIndex % safeSelectedFoods.size());
    }

    private ScenicSpot findFirstScenic(TravelPlanDto.DayPlan dayPlan, List<ScenicSpot> scenicSpots) {
        Map<String, ScenicSpot> scenicIndex = scenicSpots.stream()
                .collect(Collectors.toMap(ScenicSpot::getName, Function.identity(), (first, second) -> first));
        return dayPlan.getSchedule().stream()
                .map(TravelPlanDto.ScheduleItem::getTitle)
                .filter(scenicIndex::containsKey)
                .map(scenicIndex::get)
                .findFirst()
                .orElse(null);
    }

    private String foodStyleForName(String name, List<Food> foods) {
        if (!StringUtils.hasText(name)) {
            return "";
        }
        return foods.stream()
                .filter(food -> name.equals(food.getName()))
                .map(food -> String.join(" ", List.of(
                        food.getName() == null ? "" : food.getName(),
                        food.getTaste() == null ? "" : food.getTaste(),
                        food.getReason() == null ? "" : food.getReason()
                )))
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse("");
    }

    private boolean mentionsFood(TravelPlanDto.ScheduleItem item, List<Food> selectedFoods) {
        String title = normalize(item.getTitle());
        String description = normalize(item.getDescription());
        for (Food food : selectedFoods) {
            String foodName = normalize(food.getName());
            if (StringUtils.hasText(foodName) && (title.contains(foodName) || description.contains(foodName))) {
                return true;
            }
        }
        return false;
    }

    private Food findMentionedUnusedFood(TravelPlanDto.ScheduleItem item, List<Food> foods, Set<String> usedFoodNames) {
        String title = normalize(item.getTitle());
        String description = normalize(item.getDescription());
        for (Food food : foods) {
            if (usedFoodNames.contains(food.getName())) {
                continue;
            }
            String foodName = normalize(food.getName());
            if (StringUtils.hasText(foodName) && (title.contains(foodName) || description.contains(foodName))) {
                return food;
            }
        }
        return null;
    }

    private boolean isMealItem(TravelPlanDto.ScheduleItem item) {
        String text = normalize(item.getTitle()) + normalize(item.getDescription());
        return text.contains("早餐")
                || text.contains("午餐")
                || text.contains("晚餐")
                || text.contains("夜宵")
                || text.contains("用餐")
                || text.contains("餐饮");
    }

    private List<Food> foodsForMealSlot(List<Food> foods, TravelPlanDto.ScheduleItem item) {
        if (foods == null || foods.isEmpty()) {
            return List.of();
        }
        boolean dinner = isDinnerSlot(item);
        boolean lunch = isLunchSlot(item);
        if (!dinner && !lunch) {
            return foods;
        }
        List<Food> filtered = foods.stream()
                .filter(food -> matchesMealSlot(food, dinner))
                .collect(Collectors.toList());
        return filtered.isEmpty() ? foods : filtered;
    }

    private boolean isLunchSlot(TravelPlanDto.ScheduleItem item) {
        int minute = scheduleMinute(item.getTime());
        String text = normalize(item.getTitle()) + normalize(item.getDescription());
        return (minute >= 10 * 60 && minute <= 15 * 60)
                || text.contains("早餐")
                || text.contains("午餐")
                || text.contains("小吃")
                || text.contains("简餐");
    }

    private boolean isDinnerSlot(TravelPlanDto.ScheduleItem item) {
        int minute = scheduleMinute(item.getTime());
        String text = normalize(item.getTitle()) + normalize(item.getDescription());
        return minute >= 17 * 60
                || text.contains("晚餐")
                || text.contains("夜宵")
                || text.contains("正餐");
    }

    private boolean isExplicitDinnerMeal(TravelPlanDto.ScheduleItem item) {
        String text = normalize(item.getTitle()) + normalize(item.getDescription());
        return text.contains("晚餐") || text.contains("夜宵") || text.contains("正餐");
    }

    private List<Food> dinnerFoods(List<Food> foods) {
        if (foods == null || foods.isEmpty()) {
            return List.of();
        }
        List<Food> filtered = foods.stream()
                .filter(food -> matchesMealSlot(food, true))
                .collect(Collectors.toList());
        return filtered.isEmpty() ? foods : filtered;
    }

    private boolean matchesMealSlot(Food food, boolean dinner) {
        String text = normalize(food.getName()) + normalize(food.getTaste()) + normalize(food.getReason());
        if (dinner) {
            return containsAny(text, "晚餐", "正餐", "火锅")
                    || text.contains("涮")
                    || text.contains("烤")
                    || text.contains("宴席")
                    || text.contains("水席")
                    || !isLunchPreferred(food);
        }
        return isLunchPreferred(food)
                || containsAny(text, "小吃", "面", "粉", "汤", "火烧");
    }

    private boolean isLunchPreferred(Food food) {
        String text = normalize(food.getName()) + normalize(food.getTaste()) + normalize(food.getReason());
        return containsAny(text, "早餐", "午餐", "简餐");
    }

    private TravelPlanDto.ScheduleItem foodScheduleItem(TravelRequestDto request, Food food) {
        TravelPlanDto.ScheduleItem item = new TravelPlanDto.ScheduleItem();
        item.setTime(defaultMealTime(food));
        applyFoodToScheduleItem(item, food);
        item.setTransport(StringUtils.hasText(request.getCityTransport()) ? request.getCityTransport() : "就近安排");
        return item;
    }

    private String defaultMealTime(Food food) {
        String text = normalize(food.getName()) + normalize(food.getTaste()) + normalize(food.getReason());
        if (containsAny(text, "晚餐", "正餐", "火锅", "涮", "烤", "宴席", "水席")) {
            return mealAnchorTime("DINNER");
        }
        if (containsAny(text, "早餐", "午餐", "小吃", "简餐", "面", "粉", "汤", "火烧")) {
            return mealAnchorTime("LUNCH");
        }
        return mealAnchorTime("DINNER");
    }

    private String mealAnchorTime(String slot) {
        return formatMinute("DINNER".equals(slot) ? 18 * 60 : 12 * 60);
    }

    private void sortDaySchedulesByTime(List<TravelPlanDto.DayPlan> dayPlans) {
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            if (dayPlan.getSchedule() == null || dayPlan.getSchedule().size() < 2) {
                continue;
            }
            dayPlan.getSchedule().sort(Comparator.comparingInt(item -> scheduleMinute(item.getTime())));
        }
    }

    private int scheduleMinute(String time) {
        if (!StringUtils.hasText(time)) {
            return Integer.MAX_VALUE;
        }
        String[] parts = time.trim().split(":");
        if (parts.length < 2) {
            return Integer.MAX_VALUE;
        }
        try {
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1].replaceAll("[^0-9].*$", ""));
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                return Integer.MAX_VALUE;
            }
            return hour * 60 + minute;
        } catch (NumberFormatException ex) {
            return Integer.MAX_VALUE;
        }
    }

    private void applyFoodToScheduleItem(TravelPlanDto.ScheduleItem item, Food food) {
        item.setTitle(food.getName());
        item.setDescription(food.getReason());
        item.setCostHint("人均 " + food.getAveragePrice() + " 元");
        item.setCandidateId(firstNonBlank(food.getExternalPoiId(), buildFoodCandidateId(food)));
        item.setLocation(food.getLocation());
        item.setPlaceType("FOOD");
        if (!StringUtils.hasText(item.getTransport())) {
            item.setTransport("就近安排");
        }
    }

    private List<String> resolveMealFoodNames(List<TravelPlanDto.DayPlan> dayPlans, List<Food> candidates, List<String> fallbackNames) {
        Set<String> candidateNames = candidates.stream().map(Food::getName).collect(Collectors.toCollection(LinkedHashSet::new));
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            for (TravelPlanDto.ScheduleItem item : dayPlan.getSchedule()) {
                if ("FOOD".equals(item.getPlaceType()) && candidateNames.contains(item.getTitle())) {
                    names.add(item.getTitle());
                }
            }
        }
        if (names.isEmpty()) {
            names.addAll(fallbackNames);
        }
        return new ArrayList<>(names);
    }

    private String buildFoodCandidateId(Food food) {
        return "food:" + normalize(food.getCity()) + ":" + normalize(food.getName());
    }

    private String buildScenicCandidateId(ScenicSpot scenic) {
        return "scenic:" + normalize(scenic.getCity()) + ":" + normalize(scenic.getName());
    }

    private String firstNonBlank(String first, String fallback) {
        return StringUtils.hasText(first) ? first : fallback;
    }

    private String normalize(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").trim();
    }

    public static class PlannerResult {
        private final List<TravelPlanDto.DayPlan> dayPlans;
        private final List<String> hotelNames;
        private final List<String> foodNames;

        public PlannerResult(List<TravelPlanDto.DayPlan> dayPlans, List<String> hotelNames, List<String> foodNames) {
            this.dayPlans = dayPlans;
            this.hotelNames = hotelNames;
            this.foodNames = foodNames;
        }

        public List<TravelPlanDto.DayPlan> getDayPlans() {
            return dayPlans;
        }

        public List<String> getHotelNames() {
            return hotelNames;
        }

        public List<String> getFoodNames() {
            return foodNames;
        }
    }
}
