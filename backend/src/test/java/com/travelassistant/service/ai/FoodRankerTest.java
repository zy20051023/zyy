package com.travelassistant.service.ai;

import com.travelassistant.model.Food;
import com.travelassistant.model.ScenicSpot;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FoodRankerTest {
    @Test
    void picksNearestUnusedFoodForCurrentScenicCluster() {
        ScenicSpot scenic = new ScenicSpot("成都", "南门公园", "休闲娱乐", "休闲娱乐", "南门片区", 0, 4.5, 80, 2, "适合轻松散步。");
        scenic.setLocation("104.060,30.620");
        Food nearest = food("南门火锅", "南门片区", "104.061,30.621", "food-south-hotpot", "火锅,本地特色", 120);
        Food far = food("远郊火锅", "远郊", "104.160,30.760", "food-far-hotpot", "火锅,本地特色", 118);

        FoodRanker ranker = new FoodRanker(new com.travelassistant.service.GeoFeatureService());
        Set<String> usedStyles = new LinkedHashSet<>();
        usedStyles.add("火锅");
        usedStyles.add("面");
        Food picked = ranker.chooseDayFood(scenic, List.of(nearest, far), new LinkedHashSet<>(), usedStyles);

        assertEquals("南门火锅", picked.getName());
    }

    @Test
    void avoidsReusingSameFoodStyleWhenAlternativeExists() {
        ScenicSpot scenic = new ScenicSpot("成都", "城市地标", "休闲娱乐", "休闲娱乐", "中心城区", 0, 4.5, 80, 2, "适合城市体验。");
        scenic.setLocation("104.070,30.660");
        Food noodle = food("担担面", "春熙路", "104.071,30.661", "food-dandan", "面,本地特色", 20);
        Food hotpot = food("川味火锅", "玉林", "104.072,30.662", "food-hotpot-style", "火锅,本地特色", 110);
        Set<String> usedStyles = new LinkedHashSet<>();
        usedStyles.add("面");

        FoodRanker ranker = new FoodRanker(new com.travelassistant.service.GeoFeatureService());
        Food picked = ranker.chooseDayFood(scenic, List.of(noodle, hotpot), new LinkedHashSet<>(), usedStyles);

        assertEquals("川味火锅", picked.getName());
    }

    @Test
    void avoidsSameRestaurantBrandAcrossDaysWhenAlternativeExists() {
        ScenicSpot scenic = new ScenicSpot("洛阳", "洛阳博物馆", "博物馆", "博物馆", "聂泰路", 0, 4.7, 90, 2, "城市景点。");
        scenic.setLocation("112.430,34.620");
        Food sameBrandBranch = food("龙鳞路第一家牛肉汤(洛宜路店)", "洛宜路", "112.431,34.621", "food-beef-branch", "牛肉汤,本地特色", 15);
        Food differentFood = food("洛阳水席", "老城", "112.450,34.640", "food-water-table", "宴席,本地特色", 60);
        Set<String> usedFoodNames = new LinkedHashSet<>();
        usedFoodNames.add("龙鳞路第一家牛肉汤(洛阳总店)");

        FoodRanker ranker = new FoodRanker(new com.travelassistant.service.GeoFeatureService());
        Food picked = ranker.chooseDayFood(scenic, List.of(sameBrandBranch, differentFood), usedFoodNames, new LinkedHashSet<>());

        assertEquals("洛阳水席", picked.getName());
    }

    @Test
    void avoidsSameFoodCategoryAcrossDaysWhenAlternativeExists() {
        ScenicSpot scenic = new ScenicSpot("洛阳", "白马寺", "历史文化", "寺庙", "白马寺镇", 35, 4.6, 88, 2, "城市景点。");
        scenic.setLocation("112.610,34.720");
        Food anotherSoup = food("白马寺驴肉汤", "白马寺镇", "112.611,34.721", "food-donkey-soup", "驴肉汤,本地特色", 28);
        Food waterTable = food("洛阳水席", "老城", "112.470,34.690", "food-water-table", "宴席,本地特色", 60);
        Set<String> usedStyles = new LinkedHashSet<>();
        usedStyles.add("牛肉汤,本地特色");

        FoodRanker ranker = new FoodRanker(new com.travelassistant.service.GeoFeatureService());
        Food picked = ranker.chooseDayFood(scenic, List.of(anotherSoup, waterTable), new LinkedHashSet<>(), usedStyles);

        assertEquals("洛阳水席", picked.getName());
    }

    @Test
    void infersFoodCategoryFromRestaurantNameWhenTasteIsGeneric() {
        ScenicSpot scenic = new ScenicSpot("洛阳", "洛阳博物馆", "博物馆", "博物馆", "聂泰路", 0, 4.7, 90, 2, "城市景点。");
        scenic.setLocation("112.430,34.620");
        Food anotherSoup = food("南关小碗牛肉汤", "老城", "112.431,34.621", "food-beef-soup", "本地特色", 18);
        Food waterTable = food("洛阳水席园", "老城", "112.450,34.640", "food-water-table", "本地特色", 68);
        Set<String> usedStyles = new LinkedHashSet<>();
        usedStyles.add("马杰山牛肉汤 本地特色");

        FoodRanker ranker = new FoodRanker(new com.travelassistant.service.GeoFeatureService());
        Food picked = ranker.chooseDayFood(scenic, List.of(anotherSoup, waterTable), new LinkedHashSet<>(), usedStyles);

        assertEquals("洛阳水席园", picked.getName());
    }

    private Food food(String name, String area, String location, String externalPoiId, String taste, int averagePrice) {
        Food food = new Food("成都", name, area, taste, averagePrice, "测试餐饮");
        food.setLocation(location);
        food.setExternalPoiId(externalPoiId);
        return food;
    }
}
