package com.travelassistant.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeoFeatureServiceTest {
    @Test
    void normalizesKnownAreaTokensFromNameAndAreaText() {
        GeoFeatureService service = new GeoFeatureService();

        assertEquals("南门", service.normalizeAreaToken("南门公园", "南门片区"));
        assertEquals("北门", service.normalizeAreaToken("北门文创园", "北门片区"));
        assertEquals("春熙路", service.normalizeAreaToken("春熙路地标", "春熙路商圈"));
    }

    @Test
    void buildsCompactRouteSummaryFromScenicAndMealTitles() {
        GeoFeatureService service = new GeoFeatureService();

        assertEquals("南门公园 -> 南门火锅", service.routeSummaryOf("南门公园", "南门火锅"));
    }
}
