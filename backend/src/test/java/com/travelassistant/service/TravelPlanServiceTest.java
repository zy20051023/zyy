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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TravelPlanServiceTest {
    @Test
    void generateKeepsRequestedCityAndUsesAiPlannerOutput() {
        TravelRequestDto request = request("郑州");
        DestinationResources resources = new DestinationResources("郑州", List.of(), List.of(), List.of(), false, false);
        TravelPlanDto aiPlan = aiPlan("郑州");
        ScenicSpotRepository scenicSpotRepository = mock(ScenicSpotRepository.class);
        ExternalInfoService externalInfoService = mock(ExternalInfoService.class);
        DestinationResourceService destinationResourceService = mock(DestinationResourceService.class);
        AiTravelPlannerService aiTravelPlannerService = mock(AiTravelPlannerService.class);

        when(destinationResourceService.load(request)).thenReturn(resources);
        when(aiTravelPlannerService.generate(request, resources)).thenReturn(aiPlan);
        when(externalInfoService.enrich(request, aiPlan.getScenicSpots())).thenReturn(new ExternalInfoDto());

        TravelPlanDto plan = new TravelPlanService(
                scenicSpotRepository,
                externalInfoService,
                destinationResourceService,
                aiTravelPlannerService
        ).generate(request);

        assertEquals("郑州2日AI旅行计划", plan.getTitle());
        assertEquals("郑州", plan.getCity());
        assertFalse(plan.getOverview().contains("成都"));
    }

    @Test
    void optionsComeFromDatabaseSeedDataWhenAvailable() {
        ScenicSpotRepository scenicSpotRepository = mock(ScenicSpotRepository.class);
        when(scenicSpotRepository.findDistinctCities()).thenReturn(List.of("郑州", "洛阳"));

        TravelPlanService service = new TravelPlanService(
                scenicSpotRepository,
                mock(ExternalInfoService.class),
                mock(DestinationResourceService.class),
                mock(AiTravelPlannerService.class)
        );

        assertEquals(List.of("郑州", "洛阳"), service.getOptions().get("cities"));
    }

    @Test
    void optionsDoNotInventDefaultCitiesWhenDatabaseIsEmpty() {
        ScenicSpotRepository scenicSpotRepository = mock(ScenicSpotRepository.class);
        when(scenicSpotRepository.findDistinctCities()).thenReturn(List.of());

        TravelPlanService service = new TravelPlanService(
                scenicSpotRepository,
                mock(ExternalInfoService.class),
                mock(DestinationResourceService.class),
                mock(AiTravelPlannerService.class)
        );

        assertEquals(List.of(), service.getOptions().get("cities"));
    }

    private TravelRequestDto request(String city) {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity(city);
        request.setDays(2);
        request.setPeopleCount(2);
        request.setBudget(BigDecimal.valueOf(2600));
        request.setSpecialNeeds("想少走路");
        return request;
    }

    private TravelPlanDto aiPlan(String city) {
        TravelPlanDto plan = new TravelPlanDto();
        plan.setTitle(city + "2日AI旅行计划");
        plan.setCity(city);
        plan.setDays(2);
        plan.setOverview("AI 已基于" + city + "真实候选地点生成路线。");
        plan.setUnderstoodNeeds(List.of("想少走路"));
        plan.setPlanningStrategy("慢节奏路线");
        return plan;
    }
}
