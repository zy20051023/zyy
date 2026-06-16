package com.travelassistant.config;

import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DemoDataInitializerTest {
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void addsMissingLuoyangDemoScenicSpotWhenDatabaseAlreadyHasOtherCities() {
        ScenicSpotRepository scenicRepository = mock(ScenicSpotRepository.class);
        HotelRepository hotelRepository = mock(HotelRepository.class);
        FoodRepository foodRepository = mock(FoodRepository.class);
        when(scenicRepository.findFirstByCityAndName(anyString(), anyString()))
                .thenReturn(Optional.of(new ScenicSpot()));
        when(scenicRepository.findFirstByCityAndName(eq("洛阳"), eq("白马寺")))
                .thenReturn(Optional.empty());
        when(hotelRepository.findByCity(anyString())).thenReturn(List.of(new Hotel()));
        when(foodRepository.findByCity(anyString())).thenReturn(List.of(new Food()));

        new DemoDataInitializer(scenicRepository, hotelRepository, foodRepository).run();

        ArgumentCaptor<Iterable<ScenicSpot>> captor = ArgumentCaptor.forClass(Iterable.class);
        verify(scenicRepository).saveAll(captor.capture());
        assertTrue(StreamSupport.stream(captor.getValue().spliterator(), false)
                .anyMatch(spot -> "洛阳".equals(spot.getCity()) && "白马寺".equals(spot.getName())));
    }
}
