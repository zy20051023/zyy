package com.travelassistant.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.ExternalInfoDto;
import com.travelassistant.external.service.ExternalInfoService;
import com.travelassistant.repository.ScenicSpotRepository;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import com.travelassistant.service.ai.AiTravelPlannerService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TravelPlanLlmEnhancementTest {
    @Test
    void generateUsesAiPlannerResultAndAppendsExternalInfoTips() {
        ScenicSpotRepository scenicSpotRepository = mock(ScenicSpotRepository.class);
        ExternalInfoService externalInfoService = mock(ExternalInfoService.class);
        DestinationResourceService destinationResourceService = mock(DestinationResourceService.class);
        AiTravelPlannerService aiTravelPlannerService = mock(AiTravelPlannerService.class);
        TravelRequestDto request = request();
        DestinationResources resources = new DestinationResources("郑州", List.of(), List.of(), List.of(), false, false);
        TravelPlanDto aiPlan = aiPlan();

        when(destinationResourceService.load(request)).thenReturn(resources);
        when(aiTravelPlannerService.generate(request, resources)).thenReturn(aiPlan);
        when(externalInfoService.enrich(any(), any())).thenReturn(externalInfo());

        TravelPlanService service = new TravelPlanService(
                scenicSpotRepository,
                externalInfoService,
                destinationResourceService,
                aiTravelPlannerService
        );

        TravelPlanDto plan = service.generate(request);

        assertEquals("郑州2日AI旅行计划", plan.getTitle());
        assertEquals(List.of("少走路和午休"), plan.getUnderstoodNeeds());
        assertTrue(plan.getTips().stream().anyMatch(tip -> tip.contains("天气与穿衣")));
        assertTrue(plan.getTips().stream().anyMatch(tip -> tip.contains("地图路线")));
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("郑州");
        request.setDays(2);
        request.setPeopleCount(2);
        request.setBudget(BigDecimal.valueOf(2600));
        return request;
    }

    private TravelPlanDto aiPlan() {
        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle("郑州2日AI旅行计划");
        plan.setCity("郑州");
        plan.setDays(2);
        plan.setOverview("AI 已整合真实候选地点。");
        plan.setUnderstoodNeeds(List.of("少走路和午休"));
        plan.setPlanningStrategy("慢节奏路线");
        plan.setTips(new java.util.ArrayList<>(List.of("提前预约。")));
        return plan;
    }

    private ExternalInfoDto externalInfo() {
        ExternalInfoDto info = new ExternalInfoDto();
        info.setEnabled(true);
        info.setWeatherSummary("郑州晴，建议防晒。");
        info.setRouteSummary("路线已按打车优先估算。");
        info.getSources().add("mock 天气服务");
        return info;
    }
}
