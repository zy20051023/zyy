package com.travelassistant.scenicprice.controller;

import com.travelassistant.model.ScenicSpot;
import com.travelassistant.scenicprice.dto.AdminScenicTicketPriceCandidateDto;
import com.travelassistant.scenicprice.dto.AdminScenicTicketPriceDecisionRequest;
import com.travelassistant.scenicprice.dto.AdminScenicTicketPriceManualUpdateRequest;
import com.travelassistant.scenicprice.service.ScenicTicketPriceService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://127.0.0.1:5173",
        "http://localhost:5174",
        "http://127.0.0.1:5174"
})
public class AdminScenicTicketPriceController {
    private final ScenicTicketPriceService scenicTicketPriceService;

    public AdminScenicTicketPriceController(ScenicTicketPriceService scenicTicketPriceService) {
        this.scenicTicketPriceService = scenicTicketPriceService;
    }

    @GetMapping("/scenic-ticket-price-candidates")
    public List<AdminScenicTicketPriceCandidateDto> listCandidates(@RequestParam(required = false) String reviewStatus,
                                                                   @RequestParam(required = false) String city,
                                                                   @RequestParam(required = false) String keyword) {
        return scenicTicketPriceService.listCandidates(reviewStatus, city, keyword);
    }

    @PostMapping("/scenic-ticket-price-candidates/{id}/approve")
    public AdminScenicTicketPriceCandidateDto approve(@PathVariable Long id,
                                                      @RequestBody AdminScenicTicketPriceDecisionRequest request) {
        return scenicTicketPriceService.approveCandidate(id, request);
    }

    @PostMapping("/scenic-ticket-price-candidates/{id}/reject")
    public AdminScenicTicketPriceCandidateDto reject(@PathVariable Long id,
                                                     @RequestBody AdminScenicTicketPriceDecisionRequest request) {
        return scenicTicketPriceService.rejectCandidate(id, request);
    }

    @PatchMapping("/scenic-spots/{id}/ticket-price")
    public Map<String, Object> updateScenicSpotTicketPrice(@PathVariable Long id,
                                                           @RequestBody AdminScenicTicketPriceManualUpdateRequest request) {
        ScenicSpot spot = scenicTicketPriceService.updateScenicSpotTicketPrice(id, request);
        return Map.of(
                "id", spot.getId(),
                "name", spot.getName(),
                "city", spot.getCity(),
                "ticketPrice", spot.getTicketPrice(),
                "ticketPriceStatus", spot.getTicketPriceStatus(),
                "ticketPriceSource", spot.getTicketPriceSource(),
                "ticketPriceVerifiedAt", spot.getTicketPriceVerifiedAt(),
                "ticketPriceRemark", spot.getTicketPriceRemark()
        );
    }
}
