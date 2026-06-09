package com.travelassistant.external.api.runtime;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.util.ExternalApiTemplateRenderer;
import com.travelassistant.security.SecretCryptoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ExternalApiRuntimeService {
    private final ExternalApiConfigRepository configRepository;
    private final ExternalApiEndpointRepository endpointRepository;
    private final RestTemplate restTemplate;
    private final SecretCryptoService cryptoService;
    private final ExternalApiTemplateRenderer templateRenderer = new ExternalApiTemplateRenderer();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public ExternalApiRuntimeService(ExternalApiConfigRepository configRepository,
                                     ExternalApiEndpointRepository endpointRepository,
                                     SecretCryptoService cryptoService) {
        this(configRepository, endpointRepository, new RestTemplate(), cryptoService);
    }

    public ExternalApiRuntimeService(ExternalApiConfigRepository configRepository,
                                     ExternalApiEndpointRepository endpointRepository,
                                     RestTemplate restTemplate) {
        this(configRepository, endpointRepository, restTemplate, new SecretCryptoService());
    }

    public ExternalApiRuntimeService(ExternalApiConfigRepository configRepository,
                                     ExternalApiEndpointRepository endpointRepository,
                                     RestTemplate restTemplate,
                                     SecretCryptoService cryptoService) {
        this.configRepository = configRepository;
        this.endpointRepository = endpointRepository;
        this.restTemplate = restTemplate;
        this.cryptoService = cryptoService;
    }

    public Optional<ExternalApiEndpoint> findEndpoint(String abilityType, String endpointType) {
        return findConfigForAbility(abilityType)
                .flatMap(config -> endpointRepository.findFirstByConfigIdAndEndpointTypeAndEnabledTrueOrderByIdAsc(
                        config.getId(), normalize(endpointType)));
    }

    public ExternalApiInvocationResult invoke(String abilityType, String endpointType, Map<String, ?> variables) {
        ExternalApiConfig config = findConfigForAbility(abilityType)
                .orElseThrow(() -> new IllegalStateException("No enabled API config: " + abilityType));
        ExternalApiEndpoint endpoint = endpointRepository.findFirstByConfigIdAndEndpointTypeAndEnabledTrueOrderByIdAsc(
                        config.getId(), normalize(endpointType))
                .orElseThrow(() -> new IllegalStateException("No enabled API endpoint: " + endpointType));
        return invokeResolved(config, endpoint, variables);
    }

    public ExternalApiInvocationResult invokeEndpointForTest(Long configId, Long endpointId, Map<String, ?> variables) {
        ExternalApiConfig config = configRepository.findById(configId)
                .orElseThrow(() -> new IllegalStateException("API config not found: " + configId));
        ExternalApiEndpoint endpoint = endpointRepository.findById(endpointId)
                .orElseThrow(() -> new IllegalStateException("API endpoint not found: " + endpointId));
        if (!configId.equals(endpoint.getConfig().getId())) {
            throw new IllegalStateException("API endpoint does not belong to config: " + endpointId);
        }
        return invokeResolved(config, endpoint, variables);
    }

    @SuppressWarnings("unchecked")
    private ExternalApiInvocationResult invokeResolved(ExternalApiConfig config,
                                                       ExternalApiEndpoint endpoint,
                                                       Map<String, ?> variables) {
        ExternalApiTemplateRenderer.RenderedTemplate rendered = templateRenderer.render(
                endpoint.getRequestTemplate(), variables == null ? Map.of() : variables);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String apiKey = cryptoService.decrypt(endpoint.getApiKey());
        boolean post = "POST".equalsIgnoreCase(endpoint.getMethod());
        URI uri = buildUri(endpoint, post ? rendered.getQueryForPost() : rendered.getQueryForGet(), apiKey);
        HttpEntity<?> entity = buildEntity(endpoint, post ? rendered.getBodyForPost() : rendered.getBody(),
                headers, apiKey);
        ResponseEntity<Map> responseEntity;
        if (post) {
            responseEntity = restTemplate.postForEntity(uri, entity, Map.class);
        } else {
            responseEntity = restTemplate.exchange(uri, HttpMethod.GET, entity, Map.class);
        }
        Map<String, Object> response = responseEntity.getBody();
        if (response == null) {
            throw new IllegalStateException("API endpoint returned an empty response: " + endpoint.getEndpointType());
        }
        return new ExternalApiInvocationResult(config.getProvider(), endpoint, response,
                mapping(endpoint.getResponseMapping()), responseEntity.getStatusCodeValue());
    }

    private URI buildUri(ExternalApiEndpoint endpoint, Map<String, String> query, String apiKey) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(endpoint.getUrl());
        Map<String, String> queryParams = new LinkedHashMap<>(query);
        if ("query-key".equalsIgnoreCase(endpoint.getAuthType()) && StringUtils.hasText(apiKey)) {
            queryParams.put(defaultText(endpoint.getKeyParamName(), "key"), apiKey);
        }
        queryParams.forEach(builder::queryParam);
        return builder.build().encode().toUri();
    }

    private HttpEntity<?> buildEntity(ExternalApiEndpoint endpoint, Map<String, Object> body,
                                      HttpHeaders headers, String apiKey) {
        if (isBearerAuth(endpoint.getAuthType()) && StringUtils.hasText(apiKey)) {
            headers.setBearerAuth(normalizeBearerToken(apiKey));
        } else if ("header-key".equalsIgnoreCase(endpoint.getAuthType()) && StringUtils.hasText(apiKey)) {
            headers.set(defaultText(endpoint.getKeyParamName(), "X-API-Key"), apiKey);
        }
        if ("POST".equalsIgnoreCase(endpoint.getMethod())) {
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
            throw new IllegalArgumentException("API response mapping is not valid JSON", ex);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    private Optional<ExternalApiConfig> findConfigForAbility(String abilityType) {
        String normalizedAbility = normalize(abilityType);
        Optional<ExternalApiConfig> directConfig =
                configRepository.findFirstByAbilityTypeAndEnabledTrueOrderByPriorityAscIdAsc(normalizedAbility);
        if (directConfig.isPresent()) {
            return directConfig;
        }
        // 高德 Web 服务的天气、地图和 POI 搜索共用一个后端 Key，后台用统一能力保存。
        if (isAmapWebServiceAlias(normalizedAbility)) {
            return configRepository.findFirstByAbilityTypeAndEnabledTrueOrderByPriorityAscIdAsc("amap-web-service");
        }
        return Optional.empty();
    }

    private boolean isAmapWebServiceAlias(String abilityType) {
        return "weather".equals(abilityType) || "map".equals(abilityType) || "search".equals(abilityType);
    }

    private boolean isBearerAuth(String authType) {
        return "bearer".equalsIgnoreCase(authType) || "bearer-token".equalsIgnoreCase(authType);
    }

    private String normalizeBearerToken(String apiKey) {
        String trimmed = apiKey == null ? "" : apiKey.trim();
        if (trimmed.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())) {
            return trimmed.substring("Bearer ".length()).trim();
        }
        return trimmed;
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }
}
