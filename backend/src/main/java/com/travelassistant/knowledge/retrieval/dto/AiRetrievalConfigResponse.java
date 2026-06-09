package com.travelassistant.knowledge.retrieval.dto;

import com.travelassistant.knowledge.retrieval.model.AiRetrievalConfig;
import com.travelassistant.security.SecretCryptoService;

import java.time.LocalDateTime;

public class AiRetrievalConfigResponse {
    private static final SecretCryptoService CRYPTO_SERVICE = new SecretCryptoService();

    private Long id;
    private String retrievalType;
    private String provider;
    private String displayName;
    private String endpointUrl;
    private String authType;
    private String maskedApiKey;
    private String keyParamName;
    private String requestTemplate;
    private String responseMapping;
    private boolean enabled;
    private int priority;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AiRetrievalConfigResponse from(AiRetrievalConfig config) {
        AiRetrievalConfigResponse response = new AiRetrievalConfigResponse();
        response.setId(config.getId());
        response.setRetrievalType(config.getRetrievalType());
        response.setProvider(config.getProvider());
        response.setDisplayName(config.getDisplayName());
        response.setEndpointUrl(config.getEndpointUrl());
        response.setAuthType(config.getAuthType());
        response.setMaskedApiKey(mask(CRYPTO_SERVICE.decrypt(config.getApiKey())));
        response.setKeyParamName(config.getKeyParamName());
        response.setRequestTemplate(config.getRequestTemplate());
        response.setResponseMapping(config.getResponseMapping());
        response.setEnabled(config.isEnabled());
        response.setPriority(config.getPriority());
        response.setRemark(config.getRemark());
        response.setCreatedAt(config.getCreatedAt());
        response.setUpdatedAt(config.getUpdatedAt());
        return response;
    }

    private static String mask(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return "";
        }
        String value = apiKey.trim();
        if (value.length() <= 8) {
            return "****";
        }
        int prefixLength = value.length() <= 10 ? 3 : 4;
        return value.substring(0, prefixLength) + "****" + value.substring(value.length() - 4);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRetrievalType() {
        return retrievalType;
    }

    public void setRetrievalType(String retrievalType) {
        this.retrievalType = retrievalType;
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

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public void setEndpointUrl(String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    public String getAuthType() {
        return authType;
    }

    public void setAuthType(String authType) {
        this.authType = authType;
    }

    public String getMaskedApiKey() {
        return maskedApiKey;
    }

    public void setMaskedApiKey(String maskedApiKey) {
        this.maskedApiKey = maskedApiKey;
    }

    public String getKeyParamName() {
        return keyParamName;
    }

    public void setKeyParamName(String keyParamName) {
        this.keyParamName = keyParamName;
    }

    public String getRequestTemplate() {
        return requestTemplate;
    }

    public void setRequestTemplate(String requestTemplate) {
        this.requestTemplate = requestTemplate;
    }

    public String getResponseMapping() {
        return responseMapping;
    }

    public void setResponseMapping(String responseMapping) {
        this.responseMapping = responseMapping;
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
}
