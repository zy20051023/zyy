package com.travelassistant.knowledge.retrieval.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.external.api.util.ExternalApiTemplateRenderer;
import com.travelassistant.external.api.util.JsonPathReader;
import com.travelassistant.knowledge.retrieval.model.AiRetrievalConfig;
import com.travelassistant.knowledge.retrieval.repository.AiRetrievalConfigRepository;
import com.travelassistant.security.SecretCryptoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AiKnowledgeRetrievalRuntimeService {
    private final AiRetrievalConfigRepository repository;
    private final RestTemplate restTemplate;
    private final SecretCryptoService cryptoService;
    private final ExternalApiTemplateRenderer templateRenderer = new ExternalApiTemplateRenderer();
    private final JsonPathReader jsonPathReader = new JsonPathReader();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public AiKnowledgeRetrievalRuntimeService(AiRetrievalConfigRepository repository,
                                              SecretCryptoService cryptoService) {
        this(repository, new RestTemplate(), cryptoService);
    }

    public AiKnowledgeRetrievalRuntimeService(AiRetrievalConfigRepository repository,
                                              RestTemplate restTemplate,
                                              SecretCryptoService cryptoService) {
        this.repository = repository;
        this.restTemplate = restTemplate;
        this.cryptoService = cryptoService;
    }

    @Transactional(readOnly = true)
    public boolean isLocalKnowledgeEnabled() {
        List<AiRetrievalConfig> configs = repository.findAllByOrderByPriorityAscIdAsc();
        Optional<AiRetrievalConfig> localConfig = configs.stream()
                .filter(config -> "knowledge-search".equalsIgnoreCase(config.getRetrievalType()))
                .filter(config -> "local-knowledge".equalsIgnoreCase(config.getProvider()))
                .findFirst();
        return localConfig.map(AiRetrievalConfig::isEnabled).orElse(true);
    }

    @Transactional(readOnly = true)
    public List<AiKnowledgeRetrievalResult> search(TravelRequestDto request, TravelPlanDto plan) {
        List<AiRetrievalConfig> configs = repository.findAllByOrderByPriorityAscIdAsc().stream()
                .filter(AiRetrievalConfig::isEnabled)
                .filter(config -> "web-search".equalsIgnoreCase(config.getRetrievalType()))
                .collect(Collectors.toList());
        if (configs.isEmpty()) {
            return List.of();
        }

        List<AiKnowledgeRetrievalResult> results = new ArrayList<>();
        for (AiRetrievalConfig config : configs) {
            if ("model-web-search".equalsIgnoreCase(config.getProvider())) {
                results.add(modelWebSearchHint(config));
            } else {
                invokeThirdPartySearch(config, request, plan).ifPresent(results::add);
            }
            if (results.size() >= 3) {
                break;
            }
        }
        return results;
    }

    private AiKnowledgeRetrievalResult modelWebSearchHint(AiRetrievalConfig config) {
        return new AiKnowledgeRetrievalResult(
                displayName(config),
                "已启用模型内置联网搜索。生成行程时请结合最新开放信息、预约要求、天气变化和临时闭馆情况核对。",
                config.getProvider()
        );
    }

    @SuppressWarnings("unchecked")
    private Optional<AiKnowledgeRetrievalResult> invokeThirdPartySearch(AiRetrievalConfig config,
                                                                        TravelRequestDto request,
                                                                        TravelPlanDto plan) {
        if (!StringUtils.hasText(config.getEndpointUrl())) {
            return Optional.empty();
        }
        Map<String, Object> variables = variables(config, request, plan);
        ExternalApiTemplateRenderer.RenderedTemplate rendered = templateRenderer.render(config.getRequestTemplate(), variables);
        String apiKey = cryptoService.decrypt(config.getApiKey());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        URI uri = buildUri(config, rendered.getQuery(), apiKey);
        HttpEntity<?> entity = buildEntity(config, rendered.getBody(), headers, apiKey);
        HttpMethod method = rendered.getBody().isEmpty() ? HttpMethod.GET : HttpMethod.POST;
        ResponseEntity<Map> responseEntity = restTemplate.exchange(
                uri,
                method,
                entity,
                Map.class
        );
        Map<String, Object> response = responseEntity.getBody();
        if (response == null) {
            return Optional.empty();
        }
        Map<String, String> mapping = mapping(config.getResponseMapping());
        Optional<Map<String, Object>> firstItem = readMappingListOfMaps(response, mapping.get("itemsPath"))
                .flatMap(items -> items.stream().findFirst());

        if (firstItem.isPresent()) {
            Map<String, Object> item = firstItem.get();
            String title = readMappedItem(item, mapping.get("titlePath"), displayName(config));
            String content = readMappedItem(item, mapping.get("contentPath"), preview(response));
            return Optional.of(new AiKnowledgeRetrievalResult(title, content, config.getProvider()));
        }

        String title = readMappedResponse(response, mapping.get("titlePath"), displayName(config));
        String content = readMappedResponse(response, mapping.get("contentPath"), preview(response));
        if (!StringUtils.hasText(content)) {
            return Optional.empty();
        }
        return Optional.of(new AiKnowledgeRetrievalResult(title, content, config.getProvider()));
    }

    private String readMappedItem(Map<String, Object> item, String path, String fallback) {
        if (!StringUtils.hasText(path)) {
            return fallback;
        }
        return jsonPathReader.readString(item, path).orElse(fallback);
    }

    @SuppressWarnings("unchecked")
    private Optional<List<Map<String, Object>>> readMappingListOfMaps(Map<String, Object> response, String path) {
        if (!StringUtils.hasText(path)) {
            return Optional.empty();
        }
        return jsonPathReader.read(response, path)
                .filter(value -> value instanceof List)
                .map(value -> (List<?>) value)
                .map(list -> list.stream()
                        .filter(item -> item instanceof Map)
                        .map(item -> (Map<String, Object>) item)
                        .collect(Collectors.toList()));
    }

    private String readMappedResponse(Map<String, Object> response, String path, String fallback) {
        if (!StringUtils.hasText(path)) {
            return fallback;
        }
        return jsonPathReader.readString(response, path).orElse(fallback);
    }

    private URI buildUri(AiRetrievalConfig config, Map<String, String> query, String apiKey) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(config.getEndpointUrl());
        Map<String, String> queryParams = new LinkedHashMap<>(query);
        if ("query-key".equalsIgnoreCase(config.getAuthType()) && StringUtils.hasText(apiKey)) {
            queryParams.put(defaultText(config.getKeyParamName(), "key"), apiKey);
        }
        queryParams.forEach(builder::queryParam);
        return builder.build().encode().toUri();
    }

    private HttpEntity<?> buildEntity(AiRetrievalConfig config, Map<String, Object> body,
                                      HttpHeaders headers, String apiKey) {
        String authType = config.getAuthType();
        if (("bearer-token".equalsIgnoreCase(authType) || "bearer".equalsIgnoreCase(authType)
                || "header-bearer".equalsIgnoreCase(authType)) && StringUtils.hasText(apiKey)) {
            headers.setBearerAuth(apiKey);
        }
        if ("header-key".equalsIgnoreCase(authType) && StringUtils.hasText(apiKey)) {
            headers.set(defaultText(config.getKeyParamName(), "Authorization"), apiKey);
        }
        if (!body.isEmpty()) {
            return new HttpEntity<>(body, headers);
        }
        return new HttpEntity<>(headers);
    }

    private Map<String, String> mapping(String responseMapping) {
        if (!StringUtils.hasText(responseMapping)) {
            return Map.of();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(responseMapping, new TypeReference<>() {
            });
            return parsed.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            entry -> entry.getValue() == null ? "" : String.valueOf(entry.getValue()),
                            (left, right) -> right,
                            LinkedHashMap::new
                    ));
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("AI 检索响应映射不是合法 JSON", ex);
        }
    }

    private Map<String, Object> variables(AiRetrievalConfig config, TravelRequestDto request, TravelPlanDto plan) {
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("provider", config.getProvider());
        variables.put("retrievalType", config.getRetrievalType());
        variables.put("displayName", displayName(config));
        variables.put("city", request.getDestinationCity());
        variables.put("days", request.getDays());
        variables.put("peopleType", request.getPeopleType());
        variables.put("peopleCount", request.getPeopleCount());
        variables.put("travelStyle", request.getTravelStyle());
        variables.put("preferences", String.join(" ", request.getScenicPreferences()));
        variables.put("specialNeeds", nullToBlank(request.getSpecialNeeds()));
        variables.put("scenicNames", plan.getScenicSpots().stream()
                .map(TravelPlanDto.ScenicRecommendation::getName)
                .collect(Collectors.joining(" ")));
        variables.put("query", (request.getDestinationCity() + " " + String.join(" ", request.getScenicPreferences())).trim());
        return variables;
    }

    private String preview(Map<String, Object> response) {
        try {
            String text = objectMapper.writeValueAsString(response);
            return text.length() > 1200 ? text.substring(0, 1200) + "..." : text;
        } catch (JsonProcessingException ex) {
            return String.valueOf(response);
        }
    }

    private String displayName(AiRetrievalConfig config) {
        if (StringUtils.hasText(config.getDisplayName())) {
            return config.getDisplayName().trim();
        }
        return StringUtils.hasText(config.getProvider()) ? config.getProvider().trim() : "AI 外部检索";
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }
}
