package com.travelassistant.service;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.model.ScenicSpot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScenicNeedMatcherTest {
    @Test
    void doesNotTreatNegatedScenicNeedAsRequestedSpot() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("洛阳");
        request.setSpecialNeeds("不想去白马寺，想去龙门石窟");

        List<String> requestedNames = ScenicNeedMatcher.requestedScenicSpots(request, List.of(
                        scenicSpot("白马寺"),
                        scenicSpot("龙门石窟")
                ))
                .stream()
                .map(ScenicSpot::getName)
                .collect(Collectors.toList());

        assertEquals(List.of("龙门石窟"), requestedNames);
    }

    @Test
    void extractsNamedScenicKeywordFromNaturalComplaintSentence() {
        List<String> keywords = ScenicNeedMatcher.keywordsFromSpecialNeeds("我想去白马寺规划里面必须有");

        assertTrue(keywords.contains("白马寺"));
    }

    @Test
    void treatsDoNotMissAsPositiveNamedScenicNeed() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("洛阳");
        request.setSpecialNeeds("白马寺别漏掉，想轻松少走路");

        List<String> requestedNames = ScenicNeedMatcher.requestedScenicSpots(request, List.of(
                        scenicSpot("白马寺"),
                        scenicSpot("洛阳博物馆")
                ))
                .stream()
                .map(ScenicSpot::getName)
                .collect(Collectors.toList());

        assertEquals(List.of("白马寺"), requestedNames);
    }

    @Test
    void matchesRequestedShortNameToLongerScenicCandidate() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("北京");
        request.setSpecialNeeds("想去天安门，其他按路线顺路安排");

        List<String> requestedNames = ScenicNeedMatcher.requestedScenicSpots(request, List.of(
                        scenicSpot("故宫博物院"),
                        scenicSpot("天安门广场"),
                        scenicSpot("天坛公园")
                ))
                .stream()
                .map(ScenicSpot::getName)
                .collect(Collectors.toList());

        assertEquals(List.of("天安门广场"), requestedNames);
    }

    private ScenicSpot scenicSpot(String name) {
        return new ScenicSpot("洛阳", name, "历史文化", "历史文化", "洛阳", 0, 4.6, 88, 2, "真实候选景点");
    }
}
