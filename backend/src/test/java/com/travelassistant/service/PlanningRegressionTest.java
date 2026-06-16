package com.travelassistant.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlanningRegressionTest {
    @Test
    void externalHotelWithoutCostIsNotFrozenAsDefault350Price() {
        ScenicSpotRepository scenicRepo = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepo = mock(HotelRepository.class);
        FoodRepository foodRepo = mock(FoodRepository.class);
        RestTemplate restTemplate = mock(RestTemplate.class);
        ExternalInfoProperties properties = amapSearchProperties();

        when(scenicRepo.findByCity("成都")).thenReturn(List.of());
        when(hotelRepo.findByCity("成都")).thenReturn(List.of());
        when(foodRepo.findByCity("成都")).thenReturn(List.of());
        when(restTemplate.getForObject(any(URI.class), eq(Map.class))).thenReturn(
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of()),
                Map.of("status", "1", "pois", List.of(Map.of(
                        "name", "成都待确认酒店",
                        "type", "住宿服务;酒店",
                        "business_area", "春熙路",
                        "location", "104.080,30.660",
                        "biz_ext", Map.of("rating", "4.7")
                ))),
                Map.of("status", "1", "pois", List.of())
        );

        DestinationResourceService service = new DestinationResourceService(
                scenicRepo, hotelRepo, foodRepo, properties, restTemplate
        );

        DestinationResourceService.DestinationResources resources = service.load(request("成都"));

        assertNotEquals(350, resources.getHotels().get(0).getPricePerNight(),
                "missing external hotel cost must not be represented as a real 350 yuan price");
    }

    @Test
    void scheduleItemHasStableCandidateFieldsForMapTimelineAlignment() {
        assertDoesNotThrow(() -> TravelPlanDto.ScheduleItem.class.getDeclaredField("candidateId"));
        assertDoesNotThrow(() -> TravelPlanDto.ScheduleItem.class.getDeclaredField("location"));
        assertDoesNotThrow(() -> TravelPlanDto.ScheduleItem.class.getDeclaredField("placeType"));
    }

    private ExternalInfoProperties amapSearchProperties() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setEnabled(true);
        properties.setSearchProvider("amap");
        properties.setAmapWebServiceKey("amap-key");
        return properties;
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
