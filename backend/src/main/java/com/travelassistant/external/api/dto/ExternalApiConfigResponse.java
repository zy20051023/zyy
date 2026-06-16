package com.travelassistant.external.api.dto;

import com.travelassistant.external.api.model.ExternalApiConfig;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class ExternalApiConfigResponse {
    private Long id;
    private String abilityType;
    private String provider;
    private String displayName;
    private boolean enabled;
    private int priority;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ExternalApiEndpointResponse> endpoints;

    public static ExternalApiConfigResponse from(ExternalApiConfig config) {
        ExternalApiConfigResponse response = new ExternalApiConfigResponse();
        response.setId(config.getId());
        response.setAbilityType(config.getAbilityType());
        response.setProvider(config.getProvider());
        response.setDisplayName(config.getDisplayName());
        response.setEnabled(config.isEnabled());
        response.setPriority(config.getPriority());
        response.setRemark(config.getRemark());
        response.setCreatedAt(config.getCreatedAt());
        response.setUpdatedAt(config.getUpdatedAt());
        response.setEndpoints(config.getEndpoints().stream()
                .map(ExternalApiEndpointResponse::from)
                .collect(Collectors.toList()));
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAbilityType() {
        return abilityType;
    }

    public void setAbilityType(String abilityType) {
        this.abilityType = abilityType;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ExternalApiEndpointResponse> getEndpoints() {
        return endpoints;
    }

    public void setEndpoints(List<ExternalApiEndpointResponse> endpoints) {
        this.endpoints = endpoints;
    }
}
