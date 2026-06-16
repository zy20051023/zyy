package com.travelassistant.service.ai;

import com.travelassistant.model.Food;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.service.GeoFeatureService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class FoodRanker {
    private final GeoFeatureService geoFeatureService;

    public FoodRanker(GeoFeatureService geoFeatureService) {
        this.geoFeatureService = geoFeatureService;
    }

    public Food chooseDayFood(ScenicSpot scenic,
                              List<Food> foods,
                              Set<String> usedFoodNames,
                              Set<String> usedStyles) {
        if (foods == null || foods.isEmpty()) {
            return null;
        }
        Food best = null;
        int bestScore = Integer.MAX_VALUE;
        Set<String> safeUsedNames = usedFoodNames == null ? Set.of() : usedFoodNames;
        Set<String> safeUsedStyles = usedStyles == null ? Set.of() : usedStyles;
        Set<String> usedBrands = safeUsedNames.stream()
                .map(this::foodBrandKey)
                .collect(Collectors.toSet());
        Set<String> usedStyleKeys = safeUsedStyles.stream()
                .flatMap(style -> foodStyleKeys(style).stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        for (Food food : foods) {
            if (safeUsedNames.contains(food.getName())) {
                continue;
            }
            if (usedBrands.contains(foodBrandKey(food.getName()))) {
                continue;
            }
            if (usesRepeatedStyle(food, usedStyleKeys)) {
                continue;
            }
            int score = distanceScore(scenic, food);
            if (best == null || score < bestScore) {
                best = food;
                bestScore = score;
            }
        }
        if (best != null) {
            return best;
        }
        for (Food food : foods) {
            if (safeUsedNames.contains(food.getName())) {
                continue;
            }
            if (usedBrands.contains(foodBrandKey(food.getName()))) {
                continue;
            }
            int score = distanceScore(scenic, food) + stylePenalty(food, usedStyleKeys);
            if (best == null || score < bestScore) {
                best = food;
                bestScore = score;
            }
        }
        if (best != null) {
            return best;
        }
        for (Food food : foods) {
            int score = distanceScore(scenic, food) + stylePenalty(food, usedStyleKeys);
            if (best == null || score < bestScore) {
                best = food;
                bestScore = score;
            }
        }
        return best;
    }

    private String foodBrandKey(String name) {
        if (!StringUtils.hasText(name)) {
            return "";
        }
        String text = name.toLowerCase(Locale.ROOT)
                .replaceAll("[（(].*?[）)]", "")
                .replaceAll("(洛阳总店|总店|旗舰店|直营店|分店|老店|新店|店)$", "")
                .replaceAll("[\\s·・\\-_/]", "")
                .trim();
        return text;
    }

    private int distanceScore(ScenicSpot scenic, Food food) {
        String scenicName = scenic == null ? "" : scenic.getName();
        return geoFeatureService.proximityScore(scenicName, food.getArea(), food.getLocation());
    }

    private int stylePenalty(Food food, Set<String> usedStyles) {
        return usesRepeatedStyle(food, usedStyles) ? 100 : 0;
    }

    private boolean usesRepeatedStyle(Food food, Set<String> usedStyleKeys) {
        if (usedStyleKeys == null || usedStyleKeys.isEmpty()) {
            return false;
        }
        Set<String> currentKeys = foodStyleKeys(foodStyleText(food));
        return currentKeys.stream().anyMatch(usedStyleKeys::contains);
    }

    private String foodStyleText(Food food) {
        if (food == null) {
            return "";
        }
        return String.join(" ", List.of(
                food.getName() == null ? "" : food.getName(),
                food.getTaste() == null ? "" : food.getTaste(),
                food.getReason() == null ? "" : food.getReason()
        ));
    }

    private Set<String> foodStyleKeys(String taste) {
        if (!StringUtils.hasText(taste)) {
            return Set.of();
        }
        Set<String> keys = new LinkedHashSet<>();
        for (String rawToken : taste.split("[,，、/|;；\\s]+")) {
            String token = rawToken.trim();
            if (!StringUtils.hasText(token) || isGenericStyleToken(token)) {
                continue;
            }
            keys.add(token);
            String category = canonicalStyleCategory(token);
            if (StringUtils.hasText(category)) {
                keys.add(category);
            }
        }
        return keys;
    }

    private boolean isGenericStyleToken(String token) {
        return Set.of("本地特色", "地方特色", "特色", "美食", "餐饮", "餐厅", "人气", "网红", "老字号")
                .contains(token);
    }

    private String canonicalStyleCategory(String token) {
        if (token.contains("汤")) {
            return "汤类";
        }
        if (token.contains("火锅")) {
            return "火锅";
        }
        if (token.contains("面") || token.contains("粉") || token.contains("米线")) {
            return "面粉类";
        }
        if (token.contains("水席") || token.contains("宴席")) {
            return "宴席";
        }
        if (token.contains("烧烤") || token.contains("烤")) {
            return "烧烤";
        }
        if (token.contains("甜品") || token.contains("饮品") || token.contains("奶茶")) {
            return "甜饮";
        }
        return "";
    }
}
