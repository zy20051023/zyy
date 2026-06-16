package com.travelassistant.service;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.planning.candidate.PlaceCandidate;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import com.travelassistant.scenicprice.service.ScenicTicketPriceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class DestinationResourceService {
    private final CandidateRecallService candidateRecallService;
    private final CandidateNormalizeService candidateNormalizeService;

    @Autowired
    public DestinationResourceService(CandidateRecallService candidateRecallService,
                                      CandidateNormalizeService candidateNormalizeService) {
        this.candidateRecallService = candidateRecallService;
        this.candidateNormalizeService = candidateNormalizeService;
    }

    DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository,
                               ExternalInfoProperties properties) {
        this(new CandidateRecallService(scenicSpotRepository, hotelRepository, foodRepository, properties, new RestTemplate(), null, null),
                new CandidateNormalizeService());
    }

    DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository,
                               ExternalInfoProperties properties,
                               RestTemplate restTemplate) {
        this(new CandidateRecallService(scenicSpotRepository, hotelRepository, foodRepository, properties, restTemplate, null, null),
                new CandidateNormalizeService());
    }

    DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository,
                               ExternalInfoProperties properties,
                               RestTemplate restTemplate,
                               ExternalApiRuntimeService runtimeService) {
        this(new CandidateRecallService(scenicSpotRepository, hotelRepository, foodRepository, properties, restTemplate, runtimeService, null),
                new CandidateNormalizeService());
    }

    DestinationResourceService(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository,
                               ExternalInfoProperties properties,
                               RestTemplate restTemplate,
                               ExternalApiRuntimeService runtimeService,
                               ScenicTicketPriceService scenicTicketPriceService) {
        this(new CandidateRecallService(scenicSpotRepository, hotelRepository, foodRepository, properties, restTemplate, runtimeService, scenicTicketPriceService),
                new CandidateNormalizeService());
    }

    public DestinationResources load(TravelRequestDto request) {
        CandidateRecallService.RecallBundle bundle = candidateRecallService.recall(request);
        List<PlaceCandidate> placeCandidates = candidateNormalizeService.build(
                bundle.getCity(),
                bundle.getScenicSpots(),
                bundle.getHotels(),
                bundle.getFoods(),
                bundle.isUsedExternalSearch() ? "AMAP" : "DB"
        );
        return new DestinationResources(
                bundle.getCity(),
                bundle.getScenicSpots(),
                bundle.getHotels(),
                bundle.getFoods(),
                placeCandidates,
                bundle.isUsedExternalSearch(),
                bundle.isExternalSearchAvailable()
        );
    }

    public static class DestinationResources {
        private final String city;
        private final List<ScenicSpot> scenicSpots;
        private final List<Hotel> hotels;
        private final List<Food> foods;
        private final List<PlaceCandidate> placeCandidates;
        private final boolean usedExternalSearch;
        private final boolean externalSearchAvailable;

        public DestinationResources(String city, List<ScenicSpot> scenicSpots, List<Hotel> hotels, List<Food> foods,
                                    List<PlaceCandidate> placeCandidates, boolean usedExternalSearch, boolean externalSearchAvailable) {
            this.city = city;
            this.scenicSpots = scenicSpots;
            this.hotels = hotels;
            this.foods = foods;
            this.placeCandidates = placeCandidates;
            this.usedExternalSearch = usedExternalSearch;
            this.externalSearchAvailable = externalSearchAvailable;
        }

        public DestinationResources(String city, List<ScenicSpot> scenicSpots, List<Hotel> hotels, List<Food> foods,
                                    boolean usedExternalSearch, boolean externalSearchAvailable) {
            this(city, scenicSpots, hotels, foods, List.of(), usedExternalSearch, externalSearchAvailable);
        }

        public String getCity() {
            return city;
        }

        public List<ScenicSpot> getScenicSpots() {
            return scenicSpots;
        }

        public List<Hotel> getHotels() {
            return hotels;
        }

        public List<Food> getFoods() {
            return foods;
        }

        public List<PlaceCandidate> getPlaceCandidates() {
            return placeCandidates;
        }

        public boolean isUsedExternalSearch() {
            return usedExternalSearch;
        }

        public boolean isExternalSearchAvailable() {
            return externalSearchAvailable;
        }
    }
}
