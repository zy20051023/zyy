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
import com.travelassistant.scenicprice.service.ScenicTicketPriceService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class CandidateRecallService {
    private static final int MAX_SCENIC_POI_COUNT = 10;
    private static final int MAX_NAMED_SCENIC_POI_COUNT = 1;
    private static final List<String> GENERIC_SCENIC_KEYWORDS = List.of("景点", "旅游景点", "风景名胜");
    private static final List<String> SCENIC_TYPE_KEYWORDS = List.of(
            "风景名胜", "公园广场", "旅游景点", "国家级景点", "博物馆", "纪念馆", "展览馆", "文物古迹",
            "遗址", "古城", "古镇", "寺", "庙", "宫", "陵", "园林", "主题乐园", "游乐园",
            "动物园", "植物园", "海洋馆", "scenic", "spot", "park", "museum", "culture"
    );
    private static final List<String> SCENIC_NAME_KEYWORDS = List.of(
            "景区", "景点", "风景区", "公园", "广场", "博物馆", "纪念馆", "展览馆", "遗址",
            "古城", "古镇", "寺", "庙", "宫", "陵", "乐园", "动物园", "植物园", "海洋馆",
            "故宫", "长城"
    );
    private static final List<String> NON_SCENIC_POI_KEYWORDS = List.of(
            "地铁站", "公交站", "公交车站", "火车站", "汽车站", "站台", "停车场", "停车区",
            "售票处", "售票点", "售票厅", "检票口", "出入口", "入口", "出口", "游客中心",
            "服务中心", "咨询处", "公安", "派出所", "分局", "政府", "管理处", "办事处",
            "厕所", "卫生间", "银行", "酒店", "宾馆", "餐厅", "饭店", "便利店", "商店",
            "超市", "售货亭", "观礼台", "石狮子", "纪念品", "办公室", "交通设施",
            "零公里点", "零公里", "国旗", "旗杆", "华表",
            "政府机构", "公共设施", "道路附属", "生活服务", "餐饮服务", "住宿服务",
            "购物服务", "公司企业", "商务住宅", "汽车服务", "金融保险", "医疗保健"
    );
    private static final Map<String, String> LOCAL_SCENIC_LOCATIONS = Map.ofEntries(
            Map.entry(localKey("洛阳", "白马寺"), "112.60113,34.72291"),
            Map.entry(localKey("洛阳", "龙门石窟"), "112.477463,34.558782"),
            Map.entry(localKey("洛阳", "洛阳博物馆"), "112.45287,34.64249"),
            Map.entry(localKey("洛阳", "洛邑古城"), "112.48495,34.68041"),
            Map.entry(localKey("洛阳", "丽景门"), "112.47105,34.68151"),
            Map.entry(localKey("洛阳", "应天门遗址博物馆"), "112.461577,34.673646"),
            Map.entry(localKey("洛阳", "关林景区"), "112.47722,34.60861")
    );
    private static final Map<String, String> LOCAL_FOOD_LOCATIONS = Map.ofEntries(
            Map.entry(localKey("洛阳", "洛阳水席"), "112.47105,34.68151"),
            Map.entry(localKey("洛阳", "白马寺驴肉汤"), "112.60113,34.72291"),
            Map.entry(localKey("洛阳", "牡丹燕菜"), "112.47105,34.68151"),
            Map.entry(localKey("洛阳", "不翻汤"), "112.47105,34.68151"),
            Map.entry(localKey("洛阳", "浆面条"), "112.461577,34.673646"),
            Map.entry(localKey("洛阳", "锅贴"), "112.461577,34.673646")
    );

    private final ScenicSpotRepository scenicSpotRepository;
    private final HotelRepository hotelRepository;
    private final FoodRepository foodRepository;
    private final ExternalInfoProperties properties;
    private final RestTemplate restTemplate;
    private final ExternalApiRuntimeService runtimeService;
    private final ScenicTicketPriceService scenicTicketPriceService;
    private final JsonPathReader jsonPathReader = new JsonPathReader();

    @org.springframework.beans.factory.annotation.Autowired
    public CandidateRecallService(ScenicSpotRepository scenicSpotRepository,
                                  HotelRepository hotelRepository,
                                  FoodRepository foodRepository,
                                  ExternalInfoProperties properties,
                                  ExternalApiRuntimeService runtimeService,
                                  ScenicTicketPriceService scenicTicketPriceService) {
        this(scenicSpotRepository, hotelRepository, foodRepository, properties, new RestTemplate(), runtimeService, scenicTicketPriceService);
    }

    CandidateRecallService(ScenicSpotRepository scenicSpotRepository,
                           HotelRepository hotelRepository,
                           FoodRepository foodRepository,
                           ExternalInfoProperties properties,
                           RestTemplate restTemplate,
                           ExternalApiRuntimeService runtimeService,
                           ScenicTicketPriceService scenicTicketPriceService) {
        this.scenicSpotRepository = scenicSpotRepository;
        this.hotelRepository = hotelRepository;
        this.foodRepository = foodRepository;
        this.properties = properties;
        this.restTemplate = restTemplate;
        this.runtimeService = runtimeService;
        this.scenicTicketPriceService = scenicTicketPriceService;
    }

    public RecallBundle recall(TravelRequestDto request) {
        String city = normalizeCity(request.getDestinationCity());
        boolean externalAvailable = canSearchExternalPoi();
        List<ScenicSpot> scenicSpots = externalAvailable ? searchScenicSpots(request, city) : List.of();
        List<Hotel> hotels = externalAvailable ? searchHotels(city) : List.of();
        List<Food> foods = externalAvailable ? searchFoods(request, city) : List.of();
        boolean usedExternal = !scenicSpots.isEmpty() || !hotels.isEmpty() || !foods.isEmpty();
        List<ScenicSpot> localScenicSpots = enrichLocalScenicLocations(scenicSpotRepository.findByCity(city));
        if (scenicSpots.isEmpty()) {
            scenicSpots = localScenicSpots;
        } else {
            scenicSpots = mergeScenicSpots(scenicSpots, ScenicNeedMatcher.requestedScenicSpots(request, localScenicSpots));
        }
        if (hotels.isEmpty()) {
            hotels = hotelRepository.findByCity(city);
        }
        if (foods.isEmpty()) {
            foods = foodRepository.findByCity(city);
        }
        scenicSpots = enrichLocalScenicLocations(scenicSpots);
        foods = enrichLocalFoodLocations(foods);
        return new RecallBundle(city, scenicSpots, hotels, foods, usedExternal, externalAvailable);
    }

    private List<ScenicSpot> enrichLocalScenicLocations(List<ScenicSpot> spots) {
        if (spots == null || spots.isEmpty()) {
            return List.of();
        }
        for (ScenicSpot spot : spots) {
            if (spot != null && !StringUtils.hasText(spot.getLocation())) {
                spot.setLocation(LOCAL_SCENIC_LOCATIONS.get(localKey(spot.getCity(), spot.getName())));
            }
        }
        return spots;
    }

    private List<Food> enrichLocalFoodLocations(List<Food> foods) {
        if (foods == null || foods.isEmpty()) {
            return List.of();
        }
        for (Food food : foods) {
            if (food != null && !StringUtils.hasText(food.getLocation())) {
                food.setLocation(LOCAL_FOOD_LOCATIONS.get(localKey(food.getCity(), food.getName())));
            }
        }
        return foods;
    }

    private static String localKey(String city, String name) {
        return (city == null ? "" : city.trim()) + "|" + (name == null ? "" : name.trim());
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
            ScenicSpot matchedSpot = scenicTicketPriceService == null ? null : scenicTicketPriceService.matchExistingSpot(city, name);
            ScenicSpot spot = matchedSpot == null
                    ? new ScenicSpot(city, name, type, type + ",外部POI", address, 0, rating(poi), 70, 2,
                    "来自外部 POI 搜索，请出发前确认开放时间、预约要求和实时人流。")
                    : copyOf(matchedSpot);
            spot.setType(type);
            spot.setAddress(address);
            spot.setLocation(value(poi, "location", ""));
            spot.setExternalPoiId(value(poi, "id", spot.getExternalPoiId()));
            if (scenicTicketPriceService != null) {
                scenicTicketPriceService.collectCandidate(city, poi, matchedSpot);
            }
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
            int price = cost(poi, 0);
            Hotel hotel = new Hotel(city, name, value(poi, "business_area", city), "待确认",
                    price, rating(poi),
                    "来自外部 POI 搜索，预订前请在酒店平台确认价格、评分和取消规则。");
            hotel.setExternalPoiId(value(poi, "id", ""));
            if (price > 0) {
                hotel.setLocation(value(poi, "location", ""));
                hotel.setPriceLabel("约 " + price + " 元/晚");
                hotel.setPriceConfidence("ESTIMATED");
            } else {
                hotel.setLocation("");
                hotel.setPriceLabel("价格待确认");
                hotel.setPriceConfidence("UNKNOWN");
            }
            hotels.add(hotel);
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
            Food food = new Food(city, name, value(poi, "business_area", city),
                    StringUtils.hasText(request.getFoodPreference()) ? request.getFoodPreference() : "本地美食",
                    cost(poi, 60),
                    "来自外部 POI 搜索，建议结合评分、排队情况和营业时间二次确认。");
            food.setExternalPoiId(value(poi, "id", ""));
            food.setLocation(value(poi, "location", ""));
            foods.add(food);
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
        boolean aggregateForNamedNeed = !specialScenicKeywords(request).isEmpty();
        List<Map<String, Object>> collected = new ArrayList<>();
        Set<String> seenNames = new LinkedHashSet<>();
        for (String keyword : scenicKeywords(request)) {
            List<Map<String, Object>> pois = filterScenicPois(city, keyword, queryPois(city, keyword));
            int maxFromKeyword = aggregateForNamedNeed && isSpecificScenicKeyword(keyword)
                    ? MAX_NAMED_SCENIC_POI_COUNT
                    : MAX_SCENIC_POI_COUNT;
            mergePoiResults(collected, seenNames, pois, maxFromKeyword);
            if (!aggregateForNamedNeed && !collected.isEmpty()) {
                return collected;
            }
            if (aggregateForNamedNeed && collected.size() >= MAX_SCENIC_POI_COUNT) {
                break;
            }
        }
        return collected;
    }

    private List<Map<String, Object>> filterScenicPois(String city,
                                                       String keyword,
                                                       List<Map<String, Object>> pois) {
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> poi : pois) {
            if (isUsableScenicPoi(city, keyword, poi)) {
                filtered.add(poi);
            }
        }
        filtered.sort(Comparator.comparingInt((Map<String, Object> poi) -> scenicPoiScore(city, keyword, poi)).reversed());
        return filtered;
    }

    private void mergePoiResults(List<Map<String, Object>> target,
                                 Set<String> seenNames,
                                 List<Map<String, Object>> pois,
                                 int maxFromKeyword) {
        int added = 0;
        for (Map<String, Object> poi : pois) {
            if (target.size() >= MAX_SCENIC_POI_COUNT || added >= maxFromKeyword) {
                return;
            }
            String key = normalizePlaceText(value(poi, "name", ""));
            if (StringUtils.hasText(key) && seenNames.add(key)) {
                target.add(poi);
                added++;
            }
        }
    }

    private boolean isUsableScenicPoi(String city, String keyword, Map<String, Object> poi) {
        String name = value(poi, "name", "");
        if (!StringUtils.hasText(name)) {
            return false;
        }
        String type = value(poi, "type", "");
        String normalizedName = normalizePlaceText(name);
        String normalizedType = normalizePlaceText(type);
        String rejectionText = normalizedName + " " + normalizedType;
        if (containsAny(rejectionText, NON_SCENIC_POI_KEYWORDS)) {
            return false;
        }
        if (isSubPoiOfNamedLandmark(keyword, name)) {
            return false;
        }
        if (containsAny(normalizedType, SCENIC_TYPE_KEYWORDS)) {
            return true;
        }
        if (containsAny(normalizedName, SCENIC_NAME_KEYWORDS)) {
            return true;
        }
        String normalizedKeyword = normalizePlaceText(keyword);
        return isSpecificScenicKeyword(keyword)
                && StringUtils.hasText(normalizedKeyword)
                && (normalizedName.contains(normalizedKeyword)
                || normalizedName.contains(normalizePlaceText(city) + normalizedKeyword));
    }

    private boolean isSubPoiOfNamedLandmark(String keyword, String name) {
        if (!isSpecificScenicKeyword(keyword) || !StringUtils.hasText(name)) {
            return false;
        }
        String normalizedName = normalizePlaceText(name);
        String normalizedKeyword = normalizePlaceText(keyword);
        if (!StringUtils.hasText(normalizedKeyword) || !normalizedName.contains(normalizedKeyword)) {
            return false;
        }
        // 点名大地标时，高德常返回“地标-子点”，这些更适合做地图标注，不适合作为独立游玩景点。
        return name.contains("-") || name.contains("－");
    }

    private int scenicPoiScore(String city, String keyword, Map<String, Object> poi) {
        String name = value(poi, "name", "");
        String normalizedName = normalizePlaceText(name);
        String normalizedType = normalizePlaceText(value(poi, "type", ""));
        String normalizedKeyword = normalizePlaceText(keyword);
        String cityKeyword = normalizePlaceText(city) + normalizedKeyword;
        int score = 0;
        if (containsAny(normalizedType, SCENIC_TYPE_KEYWORDS)) {
            score += 40;
        }
        if (containsAny(normalizedName, SCENIC_NAME_KEYWORDS)) {
            score += 20;
        }
        if (StringUtils.hasText(normalizedKeyword) && normalizedName.equals(normalizedKeyword)) {
            score += 60;
        } else if (StringUtils.hasText(cityKeyword) && normalizedName.equals(cityKeyword)) {
            score += 55;
        } else if (StringUtils.hasText(normalizedKeyword) && normalizedName.contains(normalizedKeyword)) {
            score += 30;
        }
        if (containsAny(normalizedName, "广场", "博物馆", "公园", "遗址", "景区", "故宫", "天坛", "长城")) {
            score += 12;
        }
        if (name.contains("-") || name.contains("－")) {
            score -= 8;
        }
        return score;
    }

    private boolean isSpecificScenicKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return false;
        }
        String normalized = keyword.trim();
        return !GENERIC_SCENIC_KEYWORDS.contains(normalized)
                && !normalized.contains("景点")
                && !normalized.contains("风景名胜");
    }

    private boolean containsAny(String text, List<String> keywords) {
        for (String keyword : keywords) {
            if (StringUtils.hasText(keyword) && text.contains(normalizePlaceText(keyword))) {
                return true;
            }
        }
        return false;
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (StringUtils.hasText(keyword) && text.contains(normalizePlaceText(keyword))) {
                return true;
            }
        }
        return false;
    }

    private String normalizePlaceText(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value.replaceAll("[\\s（）()【】\\[\\]·•/\\\\]", "")
                .toLowerCase(Locale.ROOT)
                .trim();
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
        putMappedValue(poi, "id", result, item, "idPath", "id");
        putMappedValue(poi, "name", result, item, "namePath", "name");
        putMappedValue(poi, "type", result, item, "typePath", "type");
        putMappedValue(poi, "address", result, item, "addressPath", "address");
        putMappedValue(poi, "location", result, item, "locationPath", "location");
        putMappedValue(poi, "business_area", result, item, "businessAreaPath", "business_area");
        putMappedValue(poi, "cost", result, item, "costPath", "cost");
        putMappedValue(poi, "rating", result, item, "ratingPath", "rating");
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
        for (String keyword : specialScenicKeywords(request)) {
            addKeyword(keywords, keyword);
        }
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

    private List<String> specialScenicKeywords(TravelRequestDto request) {
        return ScenicNeedMatcher.keywordsFromSpecialNeeds(request.getSpecialNeeds());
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
            return List.of("博物馆");
        }
        if (normalized.contains("亲子")) {
            return List.of("亲子景点", "儿童乐园");
        }
        if (normalized.contains("拍照") || normalized.contains("打卡")) {
            return List.of("网红打卡", "拍照景点");
        }
        if (normalized.contains("夜景")) {
            return List.of("夜景景点", "城市观景");
        }
        if (normalized.contains("休闲") || normalized.contains("娱乐")) {
            return List.of("休闲娱乐", "城市公园");
        }
        if (normalized.contains("购物")) {
            return List.of("购物中心", "商业街");
        }
        if (normalized.contains("美食")) {
            return List.of("美食街", "特色街区");
        }
        return List.of(normalized);
    }

    private void addKeyword(List<String> keywords, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return;
        }
        String trimmed = keyword.trim();
        if (!keywords.contains(trimmed)) {
            keywords.add(trimmed);
        }
    }

    private List<ScenicSpot> mergeScenicSpots(List<ScenicSpot> primary, List<ScenicSpot> additions) {
        List<ScenicSpot> merged = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (ScenicSpot spot : primary) {
            if (spot == null || !StringUtils.hasText(spot.getName())) {
                continue;
            }
            merged.add(spot);
            names.add(spot.getName().trim());
        }
        for (ScenicSpot spot : additions) {
            if (spot == null || !StringUtils.hasText(spot.getName())) {
                continue;
            }
            String name = spot.getName().trim();
            if (!names.contains(name)) {
                merged.add(0, spot);
                names.add(name);
            }
        }
        return merged;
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
                && StringUtils.hasText(properties.resolveSearchApiKey())
                && StringUtils.hasText(properties.getSearchEndpoint());
    }

    private String normalizeCity(String rawCity) {
        if (!StringUtils.hasText(rawCity)) {
            return "";
        }
        return rawCity.trim();
    }

    private String simplifyType(String rawType) {
        if (!StringUtils.hasText(rawType)) {
            return "景点";
        }
        String[] parts = rawType.split("[;|,]");
        return parts.length == 0 ? rawType : parts[parts.length - 1];
    }

    private int cost(Map<String, Object> poi, int defaultValue) {
        Object direct = poi.get("cost");
        Integer parsedDirect = parseAmount(direct);
        if (parsedDirect != null) {
            return parsedDirect;
        }
        Object bizExt = poi.get("biz_ext");
        if (bizExt instanceof Map) {
            Integer parsedNested = parseAmount(((Map<?, ?>) bizExt).get("cost"));
            if (parsedNested != null) {
                return parsedNested;
            }
        }
        return defaultValue;
    }

    private Integer parseAmount(Object raw) {
        if (raw == null) {
            return null;
        }
        String text = String.valueOf(raw).trim();
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String normalized = text.replace("元", "")
                .replace("/人", "")
                .replace("起", "")
                .replaceAll("[^0-9.]", "");
        if (!StringUtils.hasText(normalized)) {
            return null;
        }
        try {
            double value = Double.parseDouble(normalized);
            if (value < 0) {
                return null;
            }
            return (int) Math.round(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private double rating(Map<String, Object> poi) {
        Object direct = poi.get("rating");
        Double parsedDirect = parseDouble(direct);
        if (parsedDirect != null) {
            return parsedDirect;
        }
        Object bizExt = poi.get("biz_ext");
        if (bizExt instanceof Map) {
            Double parsedNested = parseDouble(((Map<?, ?>) bizExt).get("rating"));
            if (parsedNested != null) {
                return parsedNested;
            }
        }
        return 4.3;
    }

    private Double parseDouble(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            return Double.parseDouble(String.valueOf(raw));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String value(Map<String, Object> source, String key, String defaultValue) {
        Object value = source.get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            return defaultValue;
        }
        return String.valueOf(value);
    }

    private ScenicSpot copyOf(ScenicSpot source) {
        ScenicSpot copy = new ScenicSpot(source.getCity(), source.getName(), source.getType(), source.getTagsText(),
                source.getAddress(), source.getTicketPrice(), source.getRating(), source.getHeat(), source.getSuggestedHours(), source.getReason());
        copy.setId(source.getId());
        copy.setTicketPriceStatus(source.getTicketPriceStatus());
        copy.setTicketPriceSource(source.getTicketPriceSource());
        copy.setTicketPriceVerifiedAt(source.getTicketPriceVerifiedAt());
        copy.setTicketPriceRemark(source.getTicketPriceRemark());
        copy.setExternalPoiId(source.getExternalPoiId());
        copy.setLocation(source.getLocation());
        return copy;
    }

    public static class RecallBundle {
        private final String city;
        private final List<ScenicSpot> scenicSpots;
        private final List<Hotel> hotels;
        private final List<Food> foods;
        private final boolean usedExternalSearch;
        private final boolean externalSearchAvailable;

        public RecallBundle(String city, List<ScenicSpot> scenicSpots, List<Hotel> hotels, List<Food> foods,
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
