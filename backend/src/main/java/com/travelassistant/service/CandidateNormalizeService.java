package com.travelassistant.service;

import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.planning.candidate.PlaceCandidate;
import com.travelassistant.planning.candidate.PriceInfo;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class CandidateNormalizeService {
    public List<PlaceCandidate> build(String city,
                                      List<ScenicSpot> scenicSpots,
                                      List<Hotel> hotels,
                                      List<Food> foods,
                                      String sourceType) {
        List<PlaceCandidate> candidates = new ArrayList<>();
        for (ScenicSpot spot : scenicSpots) {
            candidates.add(new PlaceCandidate(
                    firstNonBlank(spot.getExternalPoiId(), scenicCandidateId(spot)),
                    "SCENIC",
                    sourceType,
                    city,
                    spot.getName(),
                    normalizeCandidateName(spot.getName()),
                    extractDistrict(spot.getAddress()),
                    extractBusinessArea(spot.getAddress()),
                    spot.getLocation(),
                    spot.getTagsText(),
                    spot.getRating(),
                    spot.getHeat(),
                    spot.getSuggestedHours(),
                    new PriceInfo(spot.getTicketPrice(), spot.getTicketPrice(), spot.getTicketPriceStatus(), spot.getTicketPriceStatus(), spot.getTicketPriceSource()),
                    "HIGH",
                    StringUtils.hasText(spot.getLocation()) ? "HIGH" : "LOW"
            ));
        }
        for (Hotel hotel : hotels) {
            candidates.add(new PlaceCandidate(
                    firstNonBlank(hotel.getExternalPoiId(), hotelCandidateId(hotel)),
                    "HOTEL",
                    sourceType,
                    city,
                    hotel.getName(),
                    normalizeCandidateName(hotel.getName()),
                    hotel.getArea(),
                    hotel.getArea(),
                    hotel.getLocation(),
                    hotel.getLevel(),
                    hotel.getRating(),
                    0,
                    0,
                    new PriceInfo(hotel.getPricePerNight(), hotel.getPricePerNight(), hotel.getPriceLabel(), hotel.getPriceConfidence(), "HOTEL"),
                    "MEDIUM",
                    StringUtils.hasText(hotel.getLocation()) ? "MEDIUM" : "LOW"
            ));
        }
        for (Food food : foods) {
            candidates.add(new PlaceCandidate(
                    firstNonBlank(food.getExternalPoiId(), foodCandidateId(food)),
                    "FOOD",
                    sourceType,
                    city,
                    food.getName(),
                    normalizeCandidateName(food.getName()),
                    food.getArea(),
                    food.getArea(),
                    food.getLocation(),
                    food.getTaste(),
                    0,
                    0,
                    0,
                    new PriceInfo(food.getAveragePrice(), food.getAveragePrice(), "人均 " + food.getAveragePrice() + " 元", "ESTIMATED", "FOOD"),
                    "MEDIUM",
                    StringUtils.hasText(food.getLocation()) ? "MEDIUM" : "LOW"
            ));
        }
        return candidates;
    }

    private String scenicCandidateId(ScenicSpot spot) {
        return "scenic:" + normalizeCandidateName(spot.getCity()) + ":" + normalizeCandidateName(spot.getName());
    }

    private String hotelCandidateId(Hotel hotel) {
        return "hotel:" + normalizeCandidateName(hotel.getCity()) + ":" + normalizeCandidateName(hotel.getName());
    }

    private String foodCandidateId(Food food) {
        return "food:" + normalizeCandidateName(food.getCity()) + ":" + normalizeCandidateName(food.getName());
    }

    private String normalizeCandidateName(String value) {
        if (!StringUtils.hasText(value)) {
            return "unknown";
        }
        return value.replaceAll("\\s+", "").toLowerCase();
    }

    private String extractDistrict(String value) {
        return StringUtils.hasText(value) ? value : "待确认";
    }

    private String extractBusinessArea(String value) {
        return StringUtils.hasText(value) ? value : "待确认";
    }

    private String firstNonBlank(String first, String fallback) {
        return StringUtils.hasText(first) ? first : fallback;
    }
}
