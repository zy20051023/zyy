package com.travelassistant.service;

import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.planning.candidate.PlaceCandidate;
import com.travelassistant.planning.candidate.PriceInfo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CandidateNormalizeServiceTest {
    @Test
    void normalizesScenicHotelAndFoodIntoPlaceCandidates() {
        ScenicSpot scenic = new ScenicSpot("成都", "成都博物馆", "博物馆", "历史文化", "青羊区小河街1号", 20, 4.8, 90, 2, "核心景点");
        scenic.setExternalPoiId("scenic-1");
        scenic.setLocation("104.063,30.659");
        Hotel hotel = new Hotel("成都", "成都中心酒店", "天府广场", "舒适型", 320, 4.6, "交通便利");
        hotel.setExternalPoiId("hotel-1");
        hotel.setLocation("104.065,30.661");
        hotel.setPriceLabel("约 320 元/晚");
        hotel.setPriceConfidence("ESTIMATED");
        Food food = new Food("成都", "老成都川菜馆", "宽窄巷子", "川菜,本地特色", 60, "适合午餐");
        food.setExternalPoiId("food-1");
        food.setLocation("104.055,30.667");

        CandidateNormalizeService service = new CandidateNormalizeService();
        List<PlaceCandidate> candidates = service.build("成都", List.of(scenic), List.of(hotel), List.of(food), "AMAP");

        assertEquals(3, candidates.size());
        assertTrue(candidates.stream().anyMatch(candidate -> "scenic-1".equals(candidate.getCandidateId()) && "SCENIC".equals(candidate.getPlaceType())));
        assertTrue(candidates.stream().anyMatch(candidate -> "hotel-1".equals(candidate.getCandidateId()) && "HOTEL".equals(candidate.getPlaceType())));
        assertTrue(candidates.stream().anyMatch(candidate -> "food-1".equals(candidate.getCandidateId()) && "FOOD".equals(candidate.getPlaceType())));
        PlaceCandidate hotelCandidate = candidates.stream().filter(candidate -> "hotel-1".equals(candidate.getCandidateId())).findFirst().orElseThrow();
        PriceInfo priceInfo = hotelCandidate.getPriceInfo();
        assertNotNull(priceInfo);
        assertEquals("ESTIMATED", priceInfo.getConfidence());
    }
}
