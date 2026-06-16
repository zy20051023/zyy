package com.travelassistant.external.api.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public class ExternalApiEndpointTestRequest {
    private Map<String, Object> variables = new LinkedHashMap<>();

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables == null ? new LinkedHashMap<>() : variables;
    }
}
