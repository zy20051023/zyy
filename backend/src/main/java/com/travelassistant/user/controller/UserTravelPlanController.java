package com.travelassistant.user.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.travelassistant.user.dto.SavedTravelPlanDto;
import com.travelassistant.user.model.AppUser;
import com.travelassistant.user.service.UserAuthService;
import com.travelassistant.user.service.UserTravelPlanService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/user/travel-plans")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class UserTravelPlanController {
    private final UserAuthService userAuthService;
    private final UserTravelPlanService userTravelPlanService;

    public UserTravelPlanController(UserAuthService userAuthService, UserTravelPlanService userTravelPlanService) {
        this.userAuthService = userAuthService;
        this.userTravelPlanService = userTravelPlanService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedTravelPlanDto save(@RequestHeader(value = "Authorization", required = false) String authorization,
                                   @RequestBody JsonNode plan) {
        AppUser user = userAuthService.requireUser(authorization);
        return userTravelPlanService.save(user, plan);
    }

    @GetMapping
    public List<SavedTravelPlanDto> list(@RequestHeader(value = "Authorization", required = false) String authorization) {
        AppUser user = userAuthService.requireUser(authorization);
        return userTravelPlanService.list(user);
    }

    @GetMapping("/{id}")
    public SavedTravelPlanDto detail(@RequestHeader(value = "Authorization", required = false) String authorization,
                                     @PathVariable Long id) {
        AppUser user = userAuthService.requireUser(authorization);
        return userTravelPlanService.detail(user, id);
    }

    @PatchMapping("/{id}/favorite")
    public SavedTravelPlanDto favorite(@RequestHeader(value = "Authorization", required = false) String authorization,
                                       @PathVariable Long id) {
        AppUser user = userAuthService.requireUser(authorization);
        return userTravelPlanService.toggleFavorite(user, id);
    }
}
