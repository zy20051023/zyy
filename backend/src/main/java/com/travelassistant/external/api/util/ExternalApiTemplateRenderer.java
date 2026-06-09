package com.travelassistant.external.api.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ExternalApiTemplateRenderer {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_.-]+)\\s*}}");
    private static final Pattern WHOLE_PLACEHOLDER = Pattern.compile("^\\s*\\{\\{\\s*([A-Za-z0-9_.-]+)\\s*}}\\s*$");

    private final ObjectMapper objectMapper = new ObjectMapper();

    public RenderedTemplate render(String template, Map<String, ?> variables) {
        if (!StringUtils.hasText(template)) {
            return new RenderedTemplate(Map.of(), Map.of());
        }
        Map<String, Object> parsed = parseJson(template);
        boolean hasQuerySection = parsed.get("query") instanceof Map;
        boolean hasBodySection = parsed.get("body") instanceof Map;
        if (!hasQuerySection && !hasBodySection) {
            return RenderedTemplate.flat(section(parsed, variables), objectSection(parsed, variables));
        }
        Map<String, String> query = section(parsed.get("query"), variables);
        Map<String, Object> body = objectSection(parsed.get("body"), variables);
        return RenderedTemplate.sections(query, body);
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> section(Object value, Map<String, ?> variables) {
        if (!(value instanceof Map)) {
            return Map.of();
        }
        Map<String, Object> source = (Map<String, Object>) value;
        return source.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> renderValue(entry.getValue(), variables),
                        (left, right) -> right,
                        LinkedHashMap::new
                ));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> objectSection(Object value, Map<String, ?> variables) {
        if (!(value instanceof Map)) {
            return Map.of();
        }
        Map<String, Object> source = (Map<String, Object>) value;
        Map<String, Object> rendered = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            rendered.put(entry.getKey(), renderObject(entry.getValue(), variables));
        }
        return rendered;
    }

    @SuppressWarnings("unchecked")
    private Object renderObject(Object value, Map<String, ?> variables) {
        if (value instanceof Map) {
            Map<String, Object> rendered = new LinkedHashMap<>();
            ((Map<String, Object>) value).forEach((key, child) -> rendered.put(key, renderObject(child, variables)));
            return rendered;
        }
        if (value instanceof Iterable) {
            java.util.List<Object> rendered = new java.util.ArrayList<>();
            for (Object child : (Iterable<?>) value) {
                rendered.add(renderObject(child, variables));
            }
            return rendered;
        }
        return renderObjectValue(value, variables);
    }

    private String renderValue(Object value, Map<String, ?> variables) {
        if (value == null) {
            return "";
        }
        Matcher matcher = PLACEHOLDER.matcher(String.valueOf(value));
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            Object replacement = variables.get(matcher.group(1));
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement == null ? "" : String.valueOf(replacement)));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private Object renderObjectValue(Object value, Map<String, ?> variables) {
        if (value == null) {
            return null;
        }
        if (!(value instanceof String)) {
            return value;
        }
        String text = (String) value;
        Matcher wholeMatcher = WHOLE_PLACEHOLDER.matcher(text);
        if (wholeMatcher.matches()) {
            Object replacement = variables.get(wholeMatcher.group(1));
            return replacement == null ? "" : replacement;
        }
        return renderValue(text, variables);
    }

    private Map<String, Object> parseJson(String template) {
        try {
            return objectMapper.readValue(template, new TypeReference<>() {
            });
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("API 请求模板不是合法 JSON", ex);
        }
    }

    public static class RenderedTemplate {
        private final Map<String, String> query;
        private final Map<String, Object> body;
        private final Map<String, String> queryForPost;
        private final Map<String, Object> bodyForPost;

        public RenderedTemplate(Map<String, String> query, Map<String, Object> body) {
            this.query = query;
            this.body = body;
            this.queryForPost = query;
            this.bodyForPost = body;
        }

        private RenderedTemplate(Map<String, String> query, Map<String, Object> body,
                                 Map<String, String> queryForPost, Map<String, Object> bodyForPost) {
            this.query = query;
            this.body = body;
            this.queryForPost = queryForPost;
            this.bodyForPost = bodyForPost;
        }

        public static RenderedTemplate sections(Map<String, String> query, Map<String, Object> body) {
            return new RenderedTemplate(query, body, query, body);
        }

        public static RenderedTemplate flat(Map<String, String> queryForGet, Map<String, Object> bodyForPost) {
            return new RenderedTemplate(queryForGet, Map.of(), Map.of(), bodyForPost);
        }

        public Map<String, String> getQuery() {
            return query;
        }

        public Map<String, Object> getBody() {
            return body;
        }

        public Map<String, String> getQueryForGet() {
            return query;
        }

        public Map<String, String> getQueryForPost() {
            return queryForPost;
        }

        public Map<String, Object> getBodyForPost() {
            return bodyForPost;
        }
    }
}
