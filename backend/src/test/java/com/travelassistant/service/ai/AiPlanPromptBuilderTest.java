package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.scenicprice.service.ScenicTicketPriceViewMapper;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPlanPromptBuilderTest {
    @Test
    void promptKeepsRawSpecialNeedsAndCandidateNames() {
        TravelRequestDto request = request();
        DestinationResources resources = resources();

        String prompt = new AiPlanPromptBuilder(new ScenicTicketPriceViewMapper()).build(request, resources);

        assertTrue(prompt.contains("妈妈膝盖不太好，想少走路，中午希望回酒店休息"));
        assertTrue(prompt.contains("少林寺"));
        assertTrue(prompt.contains("郑州舒适酒店"));
        assertTrue(prompt.contains("只能从 candidateResources 中选择"));
        assertTrue(prompt.contains("只返回 JSON"));
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("郑州");
        request.setDays(2);
        request.setPeopleCount(3);
        request.setPeopleType("家庭");
        request.setBudget(BigDecimal.valueOf(3000));
        request.setArrivalTransport("高铁");
        request.setCityTransport("打车");
        request.setTravelStyle("慢节奏");
        request.setScenicPreferences(List.of("历史文化"));
        request.setFoodPreference("清淡");
        request.setHotelPreference("舒适型");
        request.setSpecialNeeds("妈妈膝盖不太好，想少走路，中午希望回酒店休息");
        return request;
    }

    private DestinationResources resources() {
        return new DestinationResources(
                "郑州",
                List.of(new ScenicSpot("郑州", "少林寺", "历史文化", "历史文化", "登封", 80, 4.7, 90, 3, "适合文化体验。")),
                List.of(new Hotel("郑州", "郑州舒适酒店", "二七广场", "舒适型", 320, 4.5, "交通便利。")),
                List.of(new Food("郑州", "胡辣汤", "二七广场", "本地特色", 20, "本地早餐。")),
                false,
                true
        );
    }
}
