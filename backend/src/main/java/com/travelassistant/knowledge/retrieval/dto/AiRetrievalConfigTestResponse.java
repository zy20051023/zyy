package com.travelassistant.knowledge.retrieval.dto;

public class AiRetrievalConfigTestResponse {
    private boolean success;
    private String provider;
    private String retrievalType;
    private String query;
    private int statusCode;
    private String message;
    private String preview;

    public static AiRetrievalConfigTestResponse success(String provider, String retrievalType,
                                                        String query, String preview) {
        AiRetrievalConfigTestResponse response = new AiRetrievalConfigTestResponse();
        response.setSuccess(true);
        response.setProvider(provider);
        response.setRetrievalType(retrievalType);
        response.setQuery(query);
        response.setStatusCode(200);
        response.setMessage("Mock retrieval test succeeded.");
        response.setPreview(preview);
        return response;
    }

    public static AiRetrievalConfigTestResponse failure(String provider, String retrievalType,
                                                        String query, String message) {
        AiRetrievalConfigTestResponse response = new AiRetrievalConfigTestResponse();
        response.setSuccess(false);
        response.setProvider(provider);
        response.setRetrievalType(retrievalType);
        response.setQuery(query);
        response.setStatusCode(0);
        response.setMessage(message);
        response.setPreview("");
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getRetrievalType() {
        return retrievalType;
    }

    public void setRetrievalType(String retrievalType) {
        this.retrievalType = retrievalType;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPreview() {
        return preview;
    }

    public void setPreview(String preview) {
        this.preview = preview;
    }
}
