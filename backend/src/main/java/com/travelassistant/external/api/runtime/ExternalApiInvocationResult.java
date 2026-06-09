package com.travelassistant.external.api.runtime;

import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.util.JsonPathReader;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ExternalApiInvocationResult {
    private final String provider;
    private final ExternalApiEndpoint endpoint;
    private final Map<String, Object> response;
    private final Map<String, String> responseMapping;
    private final int statusCode;
    private final String responsePreview;
    private final JsonPathReader jsonPathReader = new JsonPathReader();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ExternalApiInvocationResult(String provider, ExternalApiEndpoint endpoint,
                                       Map<String, Object> response, Map<String, String> responseMapping) {
        this(provider, endpoint, response, responseMapping, 200);
    }

    public ExternalApiInvocationResult(String provider, ExternalApiEndpoint endpoint,
                                       Map<String, Object> response, Map<String, String> responseMapping,
                                       int statusCode) {
        this.provider = provider;
        this.endpoint = endpoint;
        this.response = response;
        this.responseMapping = responseMapping == null ? Map.of() : responseMapping;
        this.statusCode = statusCode;
        this.responsePreview = preview(response);
    }

    public String getProvider() {
        return provider;
    }

    public ExternalApiEndpoint getEndpoint() {
        return endpoint;
    }

    public String getEndpointType() {
        return endpoint == null ? "" : endpoint.getEndpointType();
    }

    public Map<String, Object> getResponse() {
        return response;
    }

    public Map<String, String> getResponseMapping() {
        return responseMapping;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponsePreview() {
        return responsePreview;
    }

    public Map<String, Object> getMappedFields() {
        if (responseMapping.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> mappedFields = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : responseMapping.entrySet()) {
            String field = entry.getKey();
            String path = entry.getValue();
            if (path == null || path.isBlank()) {
                throw new IllegalStateException("Response mapping failed for field '" + field + "': path is blank.");
            }
            Optional<Object> value = readMappedValue(field, path);
            if (value.isPresent()) {
                mappedFields.put(field, value.get());
                continue;
            }
            if (isOptionalListItemField(field)) {
                continue;
            }
            throw new IllegalStateException(
                    "Response mapping failed for field '" + field + "': path '" + path + "' was not found.");
        }
        return mappedFields;
    }

    private boolean isOptionalListItemField(String field) {
        return firstMappedItem().isPresent()
                && !"itemsPath".equals(field)
                && (field.endsWith("Path") || field.endsWith("path"));
    }

    private Optional<Object> readMappedValue(String field, String path) {
        Optional<Object> directValue = jsonPathReader.read(response, path);
        if (directValue.isPresent()) {
            return directValue;
        }
        if ("itemsPath".equals(field)) {
            return Optional.empty();
        }
        return firstMappedItem().flatMap(item -> jsonPathReader.read(item, path));
    }

    private Optional<Map<String, Object>> firstMappedItem() {
        String itemsPath = responseMapping.get("itemsPath");
        if (itemsPath == null || itemsPath.isBlank()) {
            return Optional.empty();
        }
        return readListItem(itemsPath);
    }

    @SuppressWarnings("unchecked")
    private Optional<Map<String, Object>> readListItem(String itemsPath) {
        return jsonPathReader.read(response, itemsPath)
                .filter(value -> value instanceof List)
                .map(value -> (List<?>) value)
                .flatMap(list -> list.stream()
                        .filter(item -> item instanceof Map)
                        .map(item -> (Map<String, Object>) item)
                        .findFirst());
    }

    public Optional<String> readMapping(String mappingKey) {
        String path = responseMapping.get(mappingKey);
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        return jsonPathReader.readString(response, path);
    }

    public Optional<Object> readMappingObject(String mappingKey) {
        String path = responseMapping.get(mappingKey);
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        return jsonPathReader.read(response, path);
    }

    @SuppressWarnings("unchecked")
    public Optional<List<Map<String, Object>>> readMappingListOfMaps(String mappingKey) {
        return readMappingObject(mappingKey)
                .filter(value -> value instanceof List)
                .map(value -> (List<?>) value)
                .map(list -> list.stream()
                        .filter(item -> item instanceof Map)
                        .map(item -> (Map<String, Object>) item)
                        .collect(java.util.stream.Collectors.toList()));
    }

    private String preview(Map<String, Object> response) {
        if (response == null) {
            return "";
        }
        String text;
        try {
            text = objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException ex) {
            text = String.valueOf(response);
        }
        int limit = 1200;
        return text.length() > limit ? text.substring(0, limit) + "..." : text;
    }
}
