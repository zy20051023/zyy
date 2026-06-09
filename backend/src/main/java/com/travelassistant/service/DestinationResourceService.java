package com.travelassistant.service;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.api.util.JsonPathReader;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class DestinationResourceService {
    private final ScenicSpotRepository scenicSpotRepository;
    private final HotelRepository hotelRepository;
    private final FoodRepository foodRepository;
    private final ExternalInfoProperties properties;
    private final RestTemplate restTemplate;
    private final ExternalApiRuntimeService runtimeService;
    private final JsonPathReader jsonPathReader = new JsonPathReader();

    @Autowired
    public DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                                      HotelRepository hotelRepository,
                                      FoodRepository foodRepository,
                                      ExternalInfoProperties properties,
                                      ExternalApiRuntimeService runtimeService) {
        this(scenicSpotRepository, hotelRepository, foodRepository, properties, new RestTemplate(), runtimeService);
    }

    DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository,
                               ExternalInfoProperties properties) {
        this(scenicSpotRepository, hotelRepository, foodRepository, properties, new RestTemplate(), null);
    }

    DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository,
                               ExternalInfoProperties properties,
                               RestTemplate restTemplate) {
        this(scenicSpotRepository, hotelRepository, foodRepository, properties, restTemplate, null);
    }

    DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository,
                               ExternalInfoProperties properties,
                               RestTemplate restTemplate,
                               ExternalApiRuntimeService runtimeService) {
        this.scenicSpotRepository = scenicSpotRepository;
        this.hotelRepository = hotelRepository;
        this.foodRepository = foodRepository;
        this.properties = properties;
        this.restTemplate = restTemplate;
        this.runtimeService = runtimeService;
    }

    public DestinationResources load(TravelRequestDto request) {
        String city = normalizeCity(request.getDestinationCity());
        boolean externalAvailable = canSearchExternalPoi();
        List<ScenicSpot> scenicSpots = externalAvailable ? searchScenicSpots(request, city) : List.of();
        List<Hotel> hotels = externalAvailable ? searchHotels(city) : List.of();
        List<Food> foods = externalAvailable ? searchFoods(request, city) : List.of();
        boolean usedExternal = !scenicSpots.isEmpty() || !hotels.isEmpty() || !foods.isEmpty();
        if (scenicSpots.isEmpty()) {
            scenicSpots = scenicSpotRepository.findByCity(city);
        }
        if (hotels.isEmpty()) {
            hotels = hotelRepository.findByCity(city);
        }
        if (foods.isEmpty()) {
            foods = foodRepository.findByCity(city);
        }

        return new DestinationResources(city, scenicSpots, hotels, foods, usedExternal, externalAvailable);
    }

    private List<ScenicSpot> searchScenicSpots(TravelRequestDto request, String city) {
        if (!canSearchExternalPoi()) {
            return List.of();
        }
        List<Map<String, Object>> pois = queryScenicPois(request, city);
        List<ScenicSpot> spots = new ArrayList<>();
        for (Map<String, Object> poi : pois) {
            String name = value(poi, "name", "");
            if (!StringUtils.hasText(name)) {
                continue;
            }
            String type = simplifyType(value(poi, "type", "景点"));
            String address = value(poi, "address", city);
            ScenicSpot spot = new ScenicSpot(city, name, type, type + ",外部POI", address,
                    0, rating(poi), 70, 2,
                    "来自外部 POI 搜索，请出发前确认开放时间、预约要求和实时人流。");
            spot.setLocation(value(poi, "location", ""));
            spots.add(spot);
        }
        return spots;
    }

    private List<Hotel> searchHotels(String city) {
        if (!canSearchExternalPoi()) {
            return List.of();
        }
        List<Map<String, Object>> pois = queryPois(city, "酒店");
        List<Hotel> hotels = new ArrayList<>();
        for (Map<String, Object> poi : pois) {
            String name = value(poi, "name", "");
            if (!StringUtils.hasText(name)) {
                continue;
            }
            hotels.add(new Hotel(city, name, value(poi, "business_area", city), "待确认",
                    cost(poi, 350), rating(poi),
                    "来自外部 POI 搜索，预订前请在酒店平台确认价格、评分和取消规则。"));
        }
        return hotels;
    }

    private List<Food> searchFoods(TravelRequestDto request, String city) {
        if (!canSearchExternalPoi()) {
            return List.of();
        }
        String keyword = StringUtils.hasText(request.getFoodPreference())
                ? request.getFoodPreference() + " 美食"
                : "美食";
        List<Map<String, Object>> pois = queryPois(city, keyword);
        List<Food> foods = new ArrayList<>();
        for (Map<String, Object> poi : pois) {
            String name = value(poi, "name", "");
            if (!StringUtils.hasText(name)) {
                continue;
            }
            foods.add(new Food(city, name, value(poi, "business_area", city),
                    StringUtils.hasText(request.getFoodPreference()) ? request.getFoodPreference() : "本地美食",
                    cost(poi, 60),
                    "来自外部 POI 搜索，建议结合评分、排队情况和营业时间二次确认。"));
        }
        return foods;
    }

    private List<Map<String, Object>> queryPois(String city, String keywords) {
        List<Map<String, Object>> managedPois = queryManagedPois(city, keywords);
        if (!managedPois.isEmpty()) {
            return managedPois;
        }
        if (canSearchLegacyAmap()) {
            return queryAmapPois(city, keywords);
        }
        return List.of();
    }

    private List<Map<String, Object>> queryScenicPois(TravelRequestDto request, String city) {
        for (String keyword : scenicKeywords(request)) {
            List<Map<String, Object>> pois = queryPois(city, keyword);
            if (!pois.isEmpty()) {
                return pois;
            }
        }
        return List.of();
    }

    private List<Map<String, Object>> queryManagedPois(String city, String keywords) {
        if (!hasManagedPoiSearch()) {
            return List.of();
        }
        try {
            ExternalApiInvocationResult result = runtimeService.invoke("search", "poi-search",
                    Map.of(
                            "city", city,
                            "keywords", keywords,
                            "spotName", keywords
                    ));
            List<Map<String, Object>> items = result.readMappingListOfMaps("itemsPath")
                    .orElseGet(() -> result.readMappingListOfMaps("poisPath").orElse(List.of()));
            List<Map<String, Object>> normalized = new ArrayList<>();
            for (Map<String, Object> item : items) {
                normalized.add(normalizePoiItem(result, item));
            }
            return normalized;
        } catch (RuntimeException ex) {
            return List.of();
        }
    }

    private Map<String, Object> normalizePoiItem(ExternalApiInvocationResult result, Map<String, Object> item) {
        Map<String, Object> poi = new LinkedHashMap<>(item);
        putMappedValue(poi, "name", result, item, "namePath", "name");
        putMappedValue(poi, "type", result, item, "typePath", "type");
        putMappedValue(poi, "address", result, item, "addressPath", "address");
        putMappedValue(poi, "location", result, item, "locationPath", "location");
        putMappedValue(poi, "business_area", result, item, "businessAreaPath", "business_area");
        return poi;
    }

    private void putMappedValue(Map<String, Object> target,
                                String targetKey,
                                ExternalApiInvocationResult result,
                                Map<String, Object> item,
                                String mappingKey,
                                String fallbackKey) {
        readMappedItem(result, item, mappingKey)
                .or(() -> jsonPathReader.read(item, fallbackKey))
                .ifPresent(value -> target.put(targetKey, value));
    }

    private Optional<Object> readMappedItem(ExternalApiInvocationResult result,
                                            Map<String, Object> item,
                                            String mappingKey) {
        String path = result.getResponseMapping().get(mappingKey);
        if (!StringUtils.hasText(path)) {
            return Optional.empty();
        }
        return jsonPathReader.read(item, path);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> queryAmapPois(String city, String keywords) {
        URI uri = UriComponentsBuilder.fromHttpUrl(properties.getSearchEndpoint())
                .queryParam("key", properties.resolveSearchApiKey())
                .queryParam("keywords", keywords)
                .queryParam("city", city)
                .queryParam("offset", 8)
                .queryParam("extensions", "all")
                .queryParam("output", "JSON")
                .build()
                .encode()
                .toUri();
        Map<String, Object> response = restTemplate.getForObject(uri, Map.class);
        if (response == null || !"1".equals(String.valueOf(response.get("status")))) {
            return List.of();
        }
        Object pois = response.get("pois");
        if (!(pois instanceof List)) {
            return List.of();
        }
        return (List<Map<String, Object>>) pois;
    }

    private String scenicKeyword(TravelRequestDto request) {
        if (request.getScenicPreferences() != null && !request.getScenicPreferences().isEmpty()) {
            return String.join(" ", request.getScenicPreferences());
        }
        return "景点";
    }

    private List<String> scenicKeywords(TravelRequestDto request) {
        List<String> keywords = new ArrayList<>();
        for (String keyword : List.of("景点", "旅游景点", "风景名胜")) {
            addKeyword(keywords, keyword);
        }
        if (request.getScenicPreferences() != null) {
            for (String preference : request.getScenicPreferences()) {
                for (String keyword : scenicPreferenceKeywords(preference)) {
                    addKeyword(keywords, keyword);
                }
            }
        }
        return keywords;
    }

    private List<String> scenicPreferenceKeywords(String preference) {
        if (!StringUtils.hasText(preference)) {
            return List.of();
        }
        String normalized = preference.trim();
        if (normalized.contains("历史") || normalized.contains("文化")) {
            return List.of("历史文化景点", "历史景点");
        }
        if (normalized.contains("自然") || normalized.contains("风景")) {
            return List.of("自然风景景点", "风景名胜");
        }
        if (normalized.contains("博物馆")) {
            return List.of("博物馆", "博物馆景点");
        }
        if (normalized.contains("亲子")) {
            return List.of("亲子景点");
        }
        if (normalized.contains("夜景")) {
            return List.of("夜景景点");
        }
        if (normalized.contains("休闲")) {
            return List.of("休闲旅游景点");
        }
        if (normalized.contains("拍照") || normalized.contains("打卡")) {
            return List.of("网红景点", "拍照景点");
        }
        if (normalized.contains("购物") || normalized.contains("美食")) {
            return List.of();
        }
        return List.of(normalized + "景点");
    }

    private void addKeyword(List<String> keywords, String keyword) {
        if (StringUtils.hasText(keyword) && !keywords.contains(keyword)) {
            keywords.add(keyword);
        }
    }

    private boolean canSearchExternalPoi() {
        return hasManagedPoiSearch() || canSearchLegacyAmap();
    }

    private boolean hasManagedPoiSearch() {
        return properties.isEnabled()
                && runtimeService != null
                && runtimeService.findEndpoint("search", "poi-search").isPresent();
    }

    private boolean canSearchLegacyAmap() {
        return properties.isEnabled()
                && "amap".equalsIgnoreCase(properties.getSearchProvider())
                && StringUtils.hasText(properties.resolveSearchApiKey());
    }

    private String normalizeCity(String city) {
        return city == null ? "" : city.trim();
    }

    private String simplifyType(String type) {
        if (!StringUtils.hasText(type)) {
            return "景点";
        }
        String[] parts = type.split(";");
        return parts.length == 0 ? type : parts[parts.length - 1];
    }

    @SuppressWarnings("unchecked")
    private double rating(Map<String, Object> poi) {
        Object bizExt = poi.get("biz_ext");
        if (bizExt instanceof Map) {
            String rating = value((Map<String, Object>) bizExt, "rating", "");
            if (StringUtils.hasText(rating) && !"[]".equals(rating)) {
                try {
                    return Double.parseDouble(rating);
                } catch (NumberFormatException ignored) {
                    return 4.2;
                }
            }
        }
        return 4.2;
    }

    @SuppressWarnings("unchecked")
    private int cost(Map<String, Object> poi, int fallback) {
        Object bizExt = poi.get("biz_ext");
        if (bizExt instanceof Map) {
            String cost = value((Map<String, Object>) bizExt, "cost", "");
            if (StringUtils.hasText(cost) && !"[]".equals(cost)) {
                try {
                    return Math.max(1, (int) Math.round(Double.parseDouble(cost)));
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    private String value(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null || String.valueOf(value).isBlank() || "[]".equals(String.valueOf(value))
                ? fallback
                : String.valueOf(value);
    }

    public static class DestinationResources {
        private final String city;
        private final List<ScenicSpot> scenicSpots;
        private final List<Hotel> hotels;
        private final List<Food> foods;
        private final boolean usedExternalSearch;
        private final boolean externalSearchAvailable;

        public DestinationResources(String city, List<ScenicSpot> scenicSpots, List<Hotel> hotels, List<Food> foods,
                                    boolean usedExternalSearch, boolean externalSearchAvailable) {
            this.city = city;
            this.scenicSpots = scenicSpots;
            this.hotels = hotels;
            this.foods = foods;
            this.usedExternalSearch = usedExternalSearch;
            this.externalSearchAvailable = externalSearchAvailable;
        }

        public String getCity() {
            return city;
        }

        public List<ScenicSpot> getScenicSpots() {
            return scenicSpots;
        }

        public List<Hotel> getHotels() {
            return hotels;
        }

        public List<Food> getFoods() {
            return foods;
        }

        public boolean isUsedExternalSearch() {
            return usedExternalSearch;
        }

        public boolean isExternalSearchAvailable() {
            return externalSearchAvailable;
        }
    }
}
