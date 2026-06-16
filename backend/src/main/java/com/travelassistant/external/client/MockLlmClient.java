package com.travelassistant.external.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.LlmPlanTextDto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MockLlmClient implements LlmClient {
    private final ExternalInfoProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public MockLlmClient(ExternalInfoProperties properties) {
        this.properties = properties;
    }

    @Override
    public String generateTravelPlan(TravelRequestDto request, String prompt) {
        Map<String, Object> candidates = candidateResources(prompt);
        List<Map<String, Object>> scenicSpots = itemMaps(candidates, "scenicSpots");
        List<Map<String, Object>> hotels = itemMaps(candidates, "hotels");
        List<String> scenicNames = names(candidates, "scenicSpots");
        List<String> hotelNames = names(candidates, "hotels");
        List<Map<String, Object>> foods = itemMaps(candidates, "foods");
        List<String> foodNames = names(candidates, "foods");
        List<String> selectedScenicNames = pick(scenicNames, Math.max(1, request.getDays() * 2));
        List<String> selectedHotelNames = pick(hotelNames, 1);
        List<String> selectedFoodNames = pick(foodNames, Math.max(1, request.getDays() * 2));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("title", request.getDestinationCity() + request.getDays() + "日AI旅行计划");
        response.put("overview", "已根据当前候选景点、酒店、美食和你的出行信息生成可运行行程。");
        response.put("understoodNeeds", understoodNeeds(request));
        response.put("planningStrategy", "按用户节奏、候选停留时长、餐段和市内交通方式组合路线，不编造候选外地点。");
        response.put("selectedScenicSpotNames", selectedScenicNames);
        response.put("selectedHotelNames", selectedHotelNames);
        response.put("selectedFoodNames", selectedFoodNames);
        response.put("dayPlans", dayPlans(request, scenicSpots, foods));
        response.put("budgetItems", budgetItems(request, scenicSpots, hotels, foods,
                selectedScenicNames, selectedHotelNames, selectedFoodNames));
        response.put("tips", List.of(
                "所有地点均来自后端候选资源，缺少价格或营业信息时请出发前二次确认。",
                "配置真实大模型 API 后，可在同一候选数据基础上获得更自然的个性化表达。"
        ));
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("构建候选行程失败", ex);
        }
    }

    @Override
    public LlmPlanTextDto polishPlan(TravelRequestDto request, TravelPlanDto plan) {
        String overview = request.getDestinationCity()
                + request.getDays() + "日行程已根据当前候选资源、预算和出行偏好整理完成。";
        List<String> tips = List.of("地点、价格和营业状态以候选数据及出发前实时查询为准。");
        return new LlmPlanTextDto(properties.getLlmProvider(), overview, tips, true);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> candidateResources(String prompt) {
        if (prompt == null) {
            return Map.of();
        }
        int jsonStart = prompt.indexOf('{');
        if (jsonStart < 0) {
            return Map.of();
        }
        try {
            Map<String, Object> payload = objectMapper.readValue(
                    prompt.substring(jsonStart),
                    new TypeReference<Map<String, Object>>() {
                    }
            );
            Object value = payload.get("candidateResources");
            if (value instanceof Map) {
                return (Map<String, Object>) value;
            }
        } catch (JsonProcessingException ignored) {
            return Map.of();
        }
        return Map.of();
    }

    private List<String> names(Map<String, Object> candidates, String key) {
        return itemMaps(candidates, key).stream()
                .map(this::nameOf)
                .filter(name -> !name.isBlank())
                .collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> itemMaps(Map<String, Object> candidates, String key) {
        Object value = candidates.get(key);
        if (!(value instanceof List)) {
            return List.of();
        }
        List<?> items = (List<?>) value;
        List<Map<String, Object>> maps = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map) {
                maps.add((Map<String, Object>) item);
            }
        }
        return maps;
    }

    private String nameOf(Map<String, Object> item) {
        Object name = item.get("name");
        return name == null ? "" : String.valueOf(name).trim();
    }

    private List<String> understoodNeeds(TravelRequestDto request) {
        if (request.getSpecialNeeds() == null || request.getSpecialNeeds().trim().isEmpty()) {
            return List.of("已读取目的地、天数、预算、交通方式和偏好。");
        }
        return List.of(request.getSpecialNeeds().trim());
    }

    private List<String> pick(List<String> values, int count) {
        return values.stream()
                .limit(Math.max(0, count))
                .collect(Collectors.toList());
    }

    private List<Map<String, Object>> dayPlans(TravelRequestDto request, List<Map<String, Object>> scenicSpots, List<Map<String, Object>> foods) {
        List<Map<String, Object>> days = new ArrayList<>();
        List<String> scenicNames = scenicSpots.stream().map(this::nameOf).filter(name -> !name.isBlank()).collect(Collectors.toList());
        Map<String, Map<String, Object>> scenicIndex = indexByName(scenicSpots);
        Map<String, Map<String, Object>> foodIndex = indexByName(foods);
        List<String> lunchNames = foodNamesForSlot(foods, "lunch");
        List<String> dinnerNames = foodNamesForSlot(foods, "dinner");
        List<String> fallbackFoodNames = foods.stream().map(this::nameOf).filter(name -> !name.isBlank()).collect(Collectors.toList());
        for (int day = 1; day <= request.getDays(); day++) {
            List<String> dayScenicNames = rotatingValues(scenicNames, (day - 1) * 2, 2);
            if (dayScenicNames.isEmpty()) {
                dayScenicNames = List.of("城市漫游");
            }
            String lunchName = valueAt(lunchNames.isEmpty() ? fallbackFoodNames : lunchNames, day - 1, "");
            String dinnerName = valueAt(dinnerNames.isEmpty() ? fallbackFoodNames : dinnerNames, day - 1, "");
            if (dinnerName.equals(lunchName)) {
                dinnerName = firstDifferent(dinnerNames.isEmpty() ? fallbackFoodNames : dinnerNames, lunchName);
            }
            List<Map<String, Object>> schedule = new ArrayList<>();
            schedule.add(scheduleItem(initialTime(request, "FIRST_SCENIC"), dayScenicNames.get(0),
                    scenicDescription(scenicIndex.get(dayScenicNames.get(0)), request, dayScenicNames.get(0)),
                    request.getCityTransport(), "门票以候选数据为准。"));
            if (!lunchName.isBlank()) {
                schedule.add(scheduleItem(initialTime(request, "LUNCH"), lunchName,
                        foodDescription(foodIndex.get(lunchName), "午餐"),
                        "步行或短途打车", "人均价格以候选数据为准。"));
            }
            if (dayScenicNames.size() > 1) {
                schedule.add(scheduleItem(initialTime(request, "SECOND_SCENIC"), dayScenicNames.get(1),
                        scenicDescription(scenicIndex.get(dayScenicNames.get(1)), request, dayScenicNames.get(1)),
                        request.getCityTransport(), "门票以候选数据为准。"));
            }
            if (!dinnerName.isBlank()) {
                schedule.add(scheduleItem(initialTime(request, "DINNER"), dinnerName,
                        foodDescription(foodIndex.get(dinnerName), "晚餐"),
                        "步行或短途打车", "人均价格以候选数据为准。"));
            }

            Map<String, Object> dayPlan = new LinkedHashMap<>();
            dayPlan.put("day", day);
            dayPlan.put("theme", "第" + day + "天：" + dayScenicNames.get(0) + "周边" + valueOf(request.getTravelStyle()) + "路线");
            dayPlan.put("routeSummary", schedule.stream()
                    .map(item -> String.valueOf(item.get("title")))
                    .collect(Collectors.joining(" -> ")));
            dayPlan.put("schedule", schedule);
            days.add(dayPlan);
        }
        return days;
    }

    private List<String> foodNamesForSlot(List<Map<String, Object>> foods, String slot) {
        return foods.stream()
                .filter(food -> matchesMealSlot(food, slot))
                .map(this::nameOf)
                .filter(name -> !name.isBlank())
                .collect(Collectors.toList());
    }

    private boolean matchesMealSlot(Map<String, Object> food, String slot) {
        String text = String.join(" ",
                valueOf(food.get("name")),
                valueOf(food.get("taste")),
                valueOf(food.get("reason"))
        );
        if ("lunch".equals(slot)) {
            return text.contains("午餐")
                    || text.contains("早餐")
                    || text.contains("小吃")
                    || text.contains("简餐")
                    || text.contains("加餐")
                    || text.contains("面")
                    || text.contains("粉")
                    || text.contains("汤");
        }
        return text.contains("晚餐")
                || text.contains("正餐")
                || text.contains("火锅")
                || text.contains("涮")
                || text.contains("烤")
                || text.contains("宴席")
                || text.contains("水席");
    }

    private Map<String, Map<String, Object>> indexByName(List<Map<String, Object>> items) {
        Map<String, Map<String, Object>> index = new LinkedHashMap<>();
        for (Map<String, Object> item : items) {
            String name = nameOf(item);
            if (!name.isBlank()) {
                index.putIfAbsent(name, item);
            }
        }
        return index;
    }

    private String initialTime(TravelRequestDto request, String slot) {
        int start = dayStartMinute(request);
        int minute;
        switch (slot) {
            case "LUNCH":
                minute = Math.max(11 * 60 + 30, start + 180);
                break;
            case "SECOND_SCENIC":
                minute = Math.max(14 * 60, start + 300);
                break;
            case "DINNER":
                minute = Math.max(18 * 60, start + 510);
                break;
            case "FIRST_SCENIC":
            default:
                minute = start;
                break;
        }
        return formatMinute(roundToFiveMinutes(minute));
    }

    private int dayStartMinute(TravelRequestDto request) {
        String text = valueOf(request.getTravelStyle()) + valueOf(request.getPeopleType()) + valueOf(request.getSpecialNeeds());
        if (containsAny(text, "慢", "休闲", "老人", "小孩", "亲子", "少走路", "午休", "不赶")) {
            return 10 * 60;
        }
        if (containsAny(text, "特种兵", "紧凑", "高强度", "多玩", "赶")) {
            return 8 * 60 + 30;
        }
        return 9 * 60;
    }

    private String scenicDescription(Map<String, Object> scenic, TravelRequestDto request, String name) {
        String reason = scenic == null ? "" : valueOf(scenic.get("reason"));
        String hours = scenic == null ? "" : valueOf(scenic.get("suggestedHours"));
        StringBuilder description = new StringBuilder();
        if (valueOf(request.getSpecialNeeds()).contains(name)) {
            description.append("按你的补充需求优先安排。");
        }
        description.append(reason.isBlank() ? "结合当天路线顺路安排，减少来回折返。" : reason);
        if (!hours.isBlank() && !"0".equals(hours)) {
            description.append("建议预留 ").append(hours).append(" 小时。");
        }
        return description.toString();
    }

    private String foodDescription(Map<String, Object> food, String slot) {
        String reason = food == null ? "" : valueOf(food.get("reason"));
        String area = food == null ? "" : valueOf(food.get("area"));
        if (!reason.isBlank()) {
            return slot + "安排：" + reason;
        }
        return slot + "安排在" + (area.isBlank() ? "顺路片区" : area) + "，出发前确认营业时间。";
    }

    private String valueOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private List<String> rotatingValues(List<String> values, int startIndex, int count) {
        if (values == null || values.isEmpty() || count <= 0) {
            return List.of();
        }
        List<String> selected = new ArrayList<>();
        int targetCount = Math.min(count, values.size());
        for (int offset = 0; offset < values.size() && selected.size() < targetCount; offset++) {
            String value = values.get(Math.floorMod(startIndex + offset, values.size()));
            if (value != null && !value.isBlank() && !selected.contains(value)) {
                selected.add(value);
            }
        }
        return selected;
    }

    private Map<String, Object> scheduleItem(String time, String title, String description, String transport, String costHint) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("time", time);
        item.put("title", title);
        item.put("description", description);
        item.put("transport", transport == null || transport.isBlank() ? "市内交通" : transport);
        item.put("costHint", costHint);
        return item;
    }

    private List<Map<String, Object>> budgetItems(TravelRequestDto request,
                                                  List<Map<String, Object>> scenicSpots,
                                                  List<Map<String, Object>> hotels,
                                                  List<Map<String, Object>> foods,
                                                  List<String> scenicNames,
                                                  List<String> hotelNames,
                                                  List<String> foodNames) {
        int peopleCount = Math.max(1, request.getPeopleCount());
        int ticketAmount = scenicSpots.stream()
                .filter(item -> scenicNames.contains(nameOf(item)))
                .mapToInt(item -> intValue(item.get("ticketPrice")))
                .filter(price -> price > 0)
                .sum() * peopleCount;
        int roomCount = Math.max(1, (peopleCount + 1) / 2);
        int nights = Math.max(0, request.getDays() - 1);
        int hotelAmount = hotels.stream()
                .filter(item -> hotelNames.isEmpty() || hotelNames.contains(nameOf(item)))
                .findFirst()
                .map(item -> intValue(item.get("pricePerNight")))
                .orElse(0) * nights * roomCount;
        int foodAmount = foods.stream()
                .filter(item -> foodNames.contains(nameOf(item)))
                .mapToInt(item -> intValue(item.get("averagePrice")))
                .sum() * peopleCount;
        return List.of(
                budgetItem("住宿", hotelAmount, "按候选酒店价格、人数和晚数估算。"),
                budgetItem("餐饮", foodAmount, "按候选餐厅人均价和每天餐次估算。"),
                budgetItem("门票体验", ticketAmount, "按候选景点已知门票估算。"),
                budgetItem("市内交通", cityTransportBudget(request, peopleCount), "按市内交通方式和天数预留。")
        );
    }

    private int cityTransportBudget(TravelRequestDto request, int peopleCount) {
        int days = Math.max(1, request.getDays());
        String transport = valueOf(request.getCityTransport());
        if (containsAny(transport, "步行", "走路")) {
            return 10 * peopleCount * days;
        }
        if (containsAny(transport, "打车", "出租", "网约车", "自驾")) {
            int carCount = Math.max(1, (peopleCount + 3) / 4);
            return 100 * carCount * days;
        }
        if (containsAny(transport, "地铁", "公交", "公共交通")) {
            return 30 * peopleCount * days;
        }
        return 40 * peopleCount * days;
    }

    private int intValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return value == null ? 0 : Integer.parseInt(String.valueOf(value).replaceAll("[^0-9]", ""));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private Map<String, Object> budgetItem(String name, double amount, String description) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("amount", Math.round(amount * 100.0) / 100.0);
        item.put("description", description);
        return item;
    }

    private String valueAt(List<String> values, int index, String fallback) {
        if (values.isEmpty()) {
            return fallback;
        }
        return values.get(index % values.size());
    }

    private String firstDifferent(List<String> values, String current) {
        for (String value : values) {
            if (!value.equals(current)) {
                return value;
            }
        }
        return "";
    }

    private int roundToFiveMinutes(int minute) {
        return ((minute + 4) / 5) * 5;
    }

    private String formatMinute(int minute) {
        int safeMinute = Math.max(0, Math.min(23 * 60 + 59, minute));
        return String.format("%02d:%02d", safeMinute / 60, safeMinute % 60);
    }

    private boolean containsAny(String text, String... keywords) {
        if (text == null || text.isBlank()) {
            return false;
        }
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
