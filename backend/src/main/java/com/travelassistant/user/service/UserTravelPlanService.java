package com.travelassistant.user.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.user.dto.SavedTravelPlanDto;
import com.travelassistant.user.model.AppUser;
import com.travelassistant.user.model.UserTravelPlan;
import com.travelassistant.user.repository.UserTravelPlanRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserTravelPlanService {
    private final UserTravelPlanRepository userTravelPlanRepository;
    private final ObjectMapper objectMapper;

    public UserTravelPlanService(UserTravelPlanRepository userTravelPlanRepository, ObjectMapper objectMapper) {
        this.userTravelPlanRepository = userTravelPlanRepository;
        this.objectMapper = objectMapper;
    }

    public SavedTravelPlanDto save(AppUser user, JsonNode plan) {
        if (plan == null || plan.isNull()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "行程内容不能为空");
        }
        UserTravelPlan saved = new UserTravelPlan(
                user,
                textValue(plan, "title", "未命名行程"),
                textValue(plan, "city", ""),
                plan.path("days").asInt(0),
                toJson(plan)
        );
        return toDto(userTravelPlanRepository.save(saved));
    }

    public List<SavedTravelPlanDto> list(AppUser user) {
        return userTravelPlanRepository.findByUserIdOrderByUpdatedAtDesc(user.getId()).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public SavedTravelPlanDto detail(AppUser user, Long id) {
        return toDto(findOwnedPlan(user, id));
    }

    public SavedTravelPlanDto toggleFavorite(AppUser user, Long id) {
        UserTravelPlan plan = findOwnedPlan(user, id);
        plan.setFavorite(!plan.isFavorite());
        plan.setUpdatedAt(LocalDateTime.now());
        return toDto(userTravelPlanRepository.save(plan));
    }

    private UserTravelPlan findOwnedPlan(AppUser user, Long id) {
        return userTravelPlanRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "行程不存在"));
    }

    private SavedTravelPlanDto toDto(UserTravelPlan plan) {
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

    private String textValue(JsonNode node, String field, String fallback) {
        String value = node.path(field).asText("");
        return value.isBlank() ? fallback : value;
    }

    private String toJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "行程内容格式错误", e);
        }
    }

    private JsonNode readJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "行程内容读取失败", e);
        }
    }
}
