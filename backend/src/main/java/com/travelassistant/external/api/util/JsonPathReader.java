package com.travelassistant.external.api.util;

import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JsonPathReader {
    public Optional<Object> read(Object root, String path) {
        if (root == null || !StringUtils.hasText(path)) {
            return Optional.empty();
        }
        Object current = root;
        for (String segment : path.split("\\.")) {
            current = readSegment(current, segment);
            if (current == null) {
                return Optional.empty();
            }
        }
        return Optional.of(current);
    }

    public Optional<String> readString(Object root, String path) {
        return read(root, path)
                .map(String::valueOf)
                .filter(value -> !value.isBlank());
    }

    @SuppressWarnings("unchecked")
    private Object readSegment(Object current, String segment) {
        String remaining = segment;
        Object value = current;
        int bracketIndex = remaining.indexOf('[');
        String key = bracketIndex >= 0 ? remaining.substring(0, bracketIndex) : remaining;
        if (!key.isBlank()) {
            if (!(value instanceof Map)) {
                return null;
            }
            value = ((Map<String, Object>) value).get(key);
        }
        while (bracketIndex >= 0) {
            int closeIndex = remaining.indexOf(']', bracketIndex);
            if (closeIndex < 0) {
                return null;
            }
            int index = parseIndex(remaining.substring(bracketIndex + 1, closeIndex));
            if (!(value instanceof List) || index < 0 || index >= ((List<?>) value).size()) {
                return null;
            }
            value = ((List<?>) value).get(index);
            bracketIndex = remaining.indexOf('[', closeIndex + 1);
        }
        return value;
    }

    private int parseIndex(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
