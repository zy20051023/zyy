package com.travelassistant.service;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CandidateRecallServiceTest {
    @Test
    void blankDestinationDoesNotFallbackToFixedCity() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();

        when(scenicRepo.findByCity("")).thenReturn(List.of());
        when(hotelRepo.findByCity("")).thenReturn(List.of());
        when(foodRepo.findByCity("")).thenReturn(List.of());

        CandidateRecallService service = new CandidateRecallService(scenicRepo, hotelRepo, foodRepo, properties, restTemplate, null, null);
        CandidateRecallService.RecallBundle bundle = service.recall(request("   "));

        assertEquals("", bundle.getCity());
        assertTrue(bundle.getScenicSpots().isEmpty());
        assertTrue(bundle.getHotels().isEmpty());
        assertTrue(bundle.getFoods().isEmpty());
    }

    @Test
    void recallsExternalScenicHotelAndFoodBeforeFallingBackToLocalSeed() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("成都")).thenReturn(List.of(new ScenicSpot("成都", "本地景点", "博物馆", "历史文化", "本地地址", 0, 4.0, 60, 2, "本地")));
        when(hotelRepo.findByCity("成都")).thenReturn(List.of(new Hotel("成都", "本地酒店", "本地区域", "舒适型", 280, 4.2, "本地")));
        when(foodRepo.findByCity("成都")).thenReturn(List.of(new Food("成都", "本地餐厅", "本地区域", "本地特色", 35, "本地")));
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of(Map.of("id", "scenic-1", "name", "外部景点", "type", "风景名胜;博物馆", "address", "外部地址", "location", "104.1,30.1", "biz_ext", Map.of("rating", "4.8")))),
                Map.of("status", "1", "pois", List.of(Map.of("id", "hotel-1", "name", "外部酒店", "type", "住宿服务;酒店", "business_area", "外部酒店区", "location", "104.2,30.2", "biz_ext", Map.of("rating", "4.7")))),
                Map.of("status", "1", "pois", List.of(Map.of("id", "food-1", "name", "外部餐厅", "type", "餐饮服务;川菜", "business_area", "外部餐饮区", "location", "104.3,30.3", "biz_ext", Map.of("rating", "4.6")))),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of())
        );

        CandidateRecallService service = new CandidateRecallService(scenicRepo, hotelRepo, foodRepo, properties, restTemplate, null, null);
        CandidateRecallService.RecallBundle bundle = service.recall(request("成都"));

        assertEquals("外部景点", bundle.getScenicSpots().get(0).getName());
        assertEquals("外部酒店", bundle.getHotels().get(0).getName());
        assertEquals("外部餐厅", bundle.getFoods().get(0).getName());
    }

    @Test
    void keepsLocallyMaintainedRequestedScenicWhenExternalGenericSearchMissesIt() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        ScenicSpot baimasi = new ScenicSpot("洛阳", "白马寺", "历史文化", "历史文化,寺庙", "白马寺镇", 35, 4.6, 88, 2, "用户明确想去。");
        when(scenicRepo.findByCity("洛阳")).thenReturn(List.of(baimasi));
        when(hotelRepo.findByCity("洛阳")).thenReturn(List.of());
        when(foodRepo.findByCity("洛阳")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of(Map.of(
                        "id", "museum",
                        "name", "洛阳博物馆",
                        "type", "风景名胜;博物馆",
                        "address", "聂泰路",
                        "location", "112.430,34.620"
                ))),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of())
        );
        TravelRequestDto request = request("洛阳");
        request.setSpecialNeeds("想去白马寺");

        CandidateRecallService service = new CandidateRecallService(scenicRepo, hotelRepo, foodRepo, properties, restTemplate, null, null);
        CandidateRecallService.RecallBundle bundle = service.recall(request);

        assertTrue(bundle.getScenicSpots().stream().anyMatch(spot -> "白马寺".equals(spot.getName())),
                "外部泛搜命中其他景点时，也必须保留本地库中用户点名的白马寺");
    }

    @Test
    void filtersTransitFacilitiesAndStillAddsGenericScenicPoisForNamedNeed() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        ScenicSpot localTiananmen = new ScenicSpot("北京", "天安门广场", "历史文化", "历史文化,拍照打卡",
                "东城区东长安街", 0, 4.7, 95, 2, "北京核心地标。");
        when(scenicRepo.findByCity("北京")).thenReturn(List.of(localTiananmen));
        when(hotelRepo.findByCity("北京")).thenReturn(List.of());
        when(foodRepo.findByCity("北京")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of(
                        Map.of("id", "subway-west", "name", "天安门西(地铁站)", "type", "交通设施服务;地铁站", "address", "西长安街", "location", "116.391,39.907"),
                        Map.of("id", "bus-east", "name", "天安门东(公交站)", "type", "交通设施服务;公交车站", "address", "东长安街", "location", "116.401,39.907"),
                        Map.of("id", "police", "name", "北京市公安局天安门地区分局", "type", "政府机构及社会团体;公检法机构;公安警察", "address", "东交民巷", "location", "116.400,39.905"),
                        Map.of("id", "ticket-office", "name", "天安门城楼售票处(暂停营业)", "type", "生活服务;售票处", "address", "天安门", "location", "116.397,39.908"),
                        Map.of("id", "stone-lion", "name", "天安门前石狮子", "type", "风景名胜;风景名胜相关", "address", "天安门", "location", "116.397,39.908"),
                        Map.of("id", "mile-zero", "name", "天安门广场中国公路零公里点", "type", "风景名胜;风景名胜相关", "address", "天安门广场", "location", "116.397,39.908"),
                        Map.of("id", "flag", "name", "天安门广场-国旗", "type", "风景名胜;风景名胜相关", "address", "天安门广场", "location", "116.397,39.908"),
                        Map.of("id", "qianmen", "name", "天安门广场-正阳门", "type", "风景名胜;风景名胜相关", "address", "天安门广场", "location", "116.397,39.908"),
                        Map.of("id", "huabiao", "name", "天安门华表", "type", "风景名胜;风景名胜相关", "address", "天安门", "location", "116.397,39.908"),
                        Map.of("id", "tower", "name", "天安门-城楼", "type", "风景名胜;风景名胜相关", "address", "天安门", "location", "116.397,39.908"),
                        Map.of("id", "gate", "name", "天安门", "type", "风景名胜;国家级景点", "address", "东长安街", "location", "116.397,39.908"),
                        Map.of("id", "square", "name", "天安门广场", "type", "风景名胜;公园广场;国家级景点", "address", "东城区东长安街", "location", "116.397,39.908")
                )),
                Map.of("status", "1", "pois", List.of(
                        Map.of("id", "palace", "name", "故宫博物院", "type", "风景名胜;博物馆", "address", "景山前街4号", "location", "116.397,39.917"),
                        Map.of("id", "temple", "name", "天坛公园", "type", "风景名胜;公园广场;公园", "address", "天坛东路甲1号", "location", "116.410,39.882")
                )),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of())
        );
        TravelRequestDto request = request("北京");
        request.setScenicPreferences(List.of());
        request.setSpecialNeeds("想去天安门，其他按路线顺路安排");

        CandidateRecallService service = new CandidateRecallService(scenicRepo, hotelRepo, foodRepo, properties, restTemplate, null, null);
        CandidateRecallService.RecallBundle bundle = service.recall(request);
        List<String> names = bundle.getScenicSpots().stream()
                .map(ScenicSpot::getName)
                .collect(Collectors.toList());

        assertTrue(names.contains("天安门广场"));
        assertTrue(names.contains("故宫博物院"));
        assertTrue(names.contains("天坛公园"));
        assertFalse(names.contains("天安门"));
        assertFalse(names.contains("天安门西(地铁站)"));
        assertFalse(names.contains("天安门东(公交站)"));
        assertFalse(names.contains("北京市公安局天安门地区分局"));
        assertFalse(names.contains("天安门城楼售票处(暂停营业)"));
        assertFalse(names.contains("天安门前石狮子"));
        assertFalse(names.contains("天安门广场中国公路零公里点"));
        assertFalse(names.contains("天安门广场-国旗"));
        assertFalse(names.contains("天安门广场-正阳门"));
        assertFalse(names.contains("天安门华表"));
        assertFalse(names.contains("天安门-城楼"));
    }

    @Test
    void fillsKnownLocalCoordinatesForRepositoryFallbackPlaces() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("mock");

        ScenicSpot baimasi = new ScenicSpot("洛阳", "白马寺", "历史文化", "历史文化,寺庙", "白马寺镇", 35, 4.6, 88, 2, "用户明确想去。");
        Food waterTable = new Food("洛阳", "洛阳水席", "老城", "宴席,本地特色", 60, "洛阳代表性宴席菜。");
        when(scenicRepo.findByCity("洛阳")).thenReturn(List.of(baimasi));
        when(hotelRepo.findByCity("洛阳")).thenReturn(List.of());
        when(foodRepo.findByCity("洛阳")).thenReturn(List.of(waterTable));

        CandidateRecallService service = new CandidateRecallService(scenicRepo, hotelRepo, foodRepo, properties, restTemplate, null, null);
        CandidateRecallService.RecallBundle bundle = service.recall(request("洛阳"));

        assertEquals("112.60113,34.72291", bundle.getScenicSpots().get(0).getLocation());
        assertEquals("112.47105,34.68151", bundle.getFoods().get(0).getLocation());
    }

    @Test
    void unknownPriceExternalHotelDoesNotExposeMapLocation() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");

        when(scenicRepo.findByCity("洛阳")).thenReturn(List.of());
        when(hotelRepo.findByCity("洛阳")).thenReturn(List.of());
        when(foodRepo.findByCity("洛阳")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of(Map.of(
                        "id", "hotel-unknown",
                        "name", "洛阳待确认酒店",
                        "type", "住宿服务;酒店",
                        "business_area", "洛阳站",
                        "location", "112.450,34.680",
                        "biz_ext", Map.of("rating", "4.7")
                ))),
                Map.of("status", "1", "pois", List.of())
        );

        CandidateRecallService service = new CandidateRecallService(scenicRepo, hotelRepo, foodRepo, properties, restTemplate, null, null);
        CandidateRecallService.RecallBundle bundle = service.recall(request("洛阳"));

        assertEquals("UNKNOWN", bundle.getHotels().get(0).getPriceConfidence());
        assertTrue(bundle.getHotels().get(0).getLocation() == null || bundle.getHotels().get(0).getLocation().isBlank(),
                "价格待确认酒店不能继续携带地图坐标进入路线候选");
    }

    private TravelRequestDto request(String city) {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity(city);
        request.setDays(2);
        request.setPeopleCount(2);
        request.setPeopleType("couple");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setArrivalTransport("rail");
        request.setCityTransport("taxi");
        request.setTravelStyle("normal");
        request.setScenicPreferences(List.of("history"));
        request.setFoodPreference("local");
        request.setHotelPreference("comfort");
        return request;
    }
}
