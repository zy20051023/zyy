package com.travelassistant.user.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.user.dto.AdminUserDto;
import com.travelassistant.user.dto.SavedTravelPlanDto;
import com.travelassistant.user.model.AppUser;
import com.travelassistant.user.model.UserTravelPlan;
import com.travelassistant.user.repository.AppUserRepository;
import com.travelassistant.user.repository.UserTravelPlanRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserAdminService {
    private final AppUserRepository appUserRepository;
    private final UserTravelPlanRepository userTravelPlanRepository;
    private final ObjectMapper objectMapper;

    public UserAdminService(AppUserRepository appUserRepository,
                            UserTravelPlanRepository userTravelPlanRepository,
                            ObjectMapper objectMapper) {
        this.appUserRepository = appUserRepository;
        this.userTravelPlanRepository = userTravelPlanRepository;
        this.objectMapper = objectMapper;
    }

    public List<AdminUserDto> listUsers() {
        return appUserRepository.findAll().stream()
                .map(this::toUserDto)
                .collect(Collectors.toList());
    }

    public AdminUserDto getUser(Long id) {
        return toUserDto(findUser(id));
    }

    public List<SavedTravelPlanDto> listTravelPlans(Long userId) {
        findUser(userId);
        return userTravelPlanRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(this::toTravelPlanDto)
                .collect(Collectors.toList());
    }

    public AdminUserDto updateStatus(Long id, boolean enabled) {
        AppUser user = findUser(id);
        user.setEnabled(enabled);
        return toUserDto(appUserRepository.save(user));
    }

    private AppUser findUser(Long id) {
        return appUserRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private AdminUserDto toUserDto(AppUser user) {
        AdminUserDto dto = new AdminUserDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setDisplayName(user.getDisplayName());
        dto.setEnabled(user.isEnabled());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }

    private SavedTravelPlanDto toTravelPlanDto(UserTravelPlan plan) {
        SavedTravelPlanDto dto = new SavedTravelPlanDto();
        dto.setId(plan.getId());
        dto.setTitle(plan.getTitle());
        dto.setCity(plan.getCity());
        dto.setDays(plan.getDays());
        dto.setFavorite(plan.isFavorite());
        dto.setCreatedAt(plan.getCreatedAt());
        dto.setUpdatedAt(plan.getUpdatedAt());
        dto.setPlan(readJson(plan.getPlanJson()));
        return dto;
    }

    private com.fasterxml.jackson.databind.JsonNode readJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Travel plan content cannot be read", e);
        }
    }
}
