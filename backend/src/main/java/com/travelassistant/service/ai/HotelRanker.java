package com.travelassistant.service.ai;

import com.travelassistant.model.Hotel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class HotelRanker {
    public List<String> prioritizeHotelNames(List<String> selectedNames, List<Hotel> candidates) {
        Map<String, Hotel> index = candidates.stream()
                .collect(Collectors.toMap(Hotel::getName, hotel -> hotel, (first, second) -> first));
        List<String> knownPriceHotels = new ArrayList<>();
        List<String> unknownPriceHotels = new ArrayList<>();
        for (String name : selectedNames) {
            String trimmed = name == null ? "" : name.trim();
            Hotel hotel = index.get(trimmed);
            if (hotel == null) {
                continue;
            }
            if ("UNKNOWN".equalsIgnoreCase(hotel.getPriceConfidence())) {
                unknownPriceHotels.add(trimmed);
            } else {
                knownPriceHotels.add(trimmed);
            }
        }
        if (!knownPriceHotels.isEmpty()) {
            return knownPriceHotels;
        }
        return !unknownPriceHotels.isEmpty() ? unknownPriceHotels : selectedNames;
    }
}
