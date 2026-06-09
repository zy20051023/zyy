package com.travelassistant.knowledge.retrieval.dto;

import java.util.HashMap;
import java.util.Map;

public class AiRetrievalConfigTestRequest {
    private String query;
    private Map<String, Object> variables = new HashMap<>();

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables == null ? new HashMap<>() : variables;
    }
}
