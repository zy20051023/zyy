package com.travelassistant.service.ai;

import com.travelassistant.model.Hotel;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HotelRankerTest {
    @Test
    void prefersKnownPriceHotelOverUnknownPriceHotel() {
        Hotel unknown = new Hotel("郑州", "待确认酒店", "二七广场", "舒适型", 0, 4.8, "价格待确认。");
        unknown.setPriceLabel("价格待确认");
        unknown.setPriceConfidence("UNKNOWN");
        Hotel estimated = new Hotel("郑州", "真实价格酒店", "二七广场", "舒适型", 320, 4.5, "交通便利。");
        estimated.setPriceLabel("约 320 元/晚");
        estimated.setPriceConfidence("ESTIMATED");

        HotelRanker ranker = new HotelRanker();
        List<String> ranked = ranker.prioritizeHotelNames(List.of("待确认酒店", "真实价格酒店"), List.of(unknown, estimated));

        assertEquals(List.of("真实价格酒店"), ranked);
    }
}
