package com.travelassistant.external.api.dto;

import java.util.Map;

public class ExternalApiEndpointTestResponse {
    private boolean success;
    private String message;
    private String provider;
    private String endpointType;
    private Integer statusCode;
    private Long durationMs;
    private String responsePreview;
    private Map<String, Object> mappedFields = Map.of();

    public ExternalApiEndpointTestResponse() {
    }

    public ExternalApiEndpointTestResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static ExternalApiEndpointTestResponse success(String message, String provider,
                                                          String endpointType, int statusCode,
                                                          long durationMs, String responsePreview,
                                                          Map<String, Object> mappedFields) {
        ExternalApiEndpointTestResponse response = new ExternalApiEndpointTestResponse(true, message);
        response.setProvider(provider);
        response.setEndpointType(endpointType);
        response.setStatusCode(statusCode);
        response.setDurationMs(durationMs);
        response.setResponsePreview(responsePreview);
        response.setMappedFields(mappedFields);
        return response;
    }

    public static ExternalApiEndpointTestResponse failure(String message, String provider, String endpointType) {
        ExternalApiEndpointTestResponse response = new ExternalApiEndpointTestResponse(false, message);
        response.setProvider(provider);
        response.setEndpointType(endpointType);
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getEndpointType() {
        return endpointType;
    }

    public void setEndpointType(String endpointType) {
        this.endpointType = endpointType;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getResponsePreview() {
        return responsePreview;
    }

    public void setResponsePreview(String responsePreview) {
        this.responsePreview = responsePreview;
    }

    public Map<String, Object> getMappedFields() {
        return mappedFields;
    }

    public void setMappedFields(Map<String, Object> mappedFields) {
        this.mappedFields = mappedFields == null ? Map.of() : mappedFields;
    }
}
