package com.travelassistant.knowledge.retrieval.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.audit.service.AuditLogService;
import com.travelassistant.knowledge.retrieval.dto.AiRetrievalConfigRequest;
import com.travelassistant.knowledge.retrieval.dto.AiRetrievalConfigResponse;
import com.travelassistant.knowledge.retrieval.dto.AiRetrievalConfigTestRequest;
import com.travelassistant.knowledge.retrieval.dto.AiRetrievalConfigTestResponse;
import com.travelassistant.knowledge.retrieval.model.AiRetrievalConfig;
import com.travelassistant.knowledge.retrieval.repository.AiRetrievalConfigRepository;
import com.travelassistant.security.SecretCryptoService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AiRetrievalConfigService {
    private final AiRetrievalConfigRepository repository;
    private final ObjectMapper objectMapper;
    private final SecretCryptoService cryptoService;
    private final AuditLogService auditLogService;

    public AiRetrievalConfigService(AiRetrievalConfigRepository repository, ObjectMapper objectMapper,
                                    SecretCryptoService cryptoService,
                                    AuditLogService auditLogService) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.cryptoService = cryptoService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<AiRetrievalConfigResponse> list() {
        return repository.findAllByOrderByPriorityAscIdAsc().stream()
                .map(AiRetrievalConfigResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AiRetrievalConfigResponse detail(Long id) {
        return AiRetrievalConfigResponse.from(findConfig(id));
    }

    @Transactional
    public AiRetrievalConfigResponse create(AiRetrievalConfigRequest request) {
        AiRetrievalConfig config = new AiRetrievalConfig();
        apply(config, request, false);
        AiRetrievalConfig saved = repository.save(config);
        auditLogService.record("ai_retrieval_config.create", "ai_retrieval_config", saved.getId(), configDetails(saved));
        return AiRetrievalConfigResponse.from(saved);
    }

    @Transactional
    public AiRetrievalConfigResponse update(Long id, AiRetrievalConfigRequest request) {
        AiRetrievalConfig config = findConfig(id);
        apply(config, request, true);
        AiRetrievalConfig saved = repository.save(config);
        auditLogService.record("ai_retrieval_config.update", "ai_retrieval_config", saved.getId(), configDetails(saved));
        return AiRetrievalConfigResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        AiRetrievalConfig config = findConfig(id);
        auditLogService.record("ai_retrieval_config.delete", "ai_retrieval_config", config.getId(), configDetails(config));
        repository.delete(config);
    }

    @Transactional
    public AiRetrievalConfigResponse enable(Long id) {
        AiRetrievalConfig config = findConfig(id);
        config.setEnabled(true);
        AiRetrievalConfig saved = repository.save(config);
        auditLogService.record("ai_retrieval_config.enable", "ai_retrieval_config", saved.getId(), configDetails(saved));
        return AiRetrievalConfigResponse.from(saved);
    }

    @Transactional
    public AiRetrievalConfigResponse disable(Long id) {
        AiRetrievalConfig config = findConfig(id);
        config.setEnabled(false);
        AiRetrievalConfig saved = repository.save(config);
        auditLogService.record("ai_retrieval_config.disable", "ai_retrieval_config", saved.getId(), configDetails(saved));
        return AiRetrievalConfigResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public AiRetrievalConfigTestResponse test(Long id, AiRetrievalConfigTestRequest request) {
        AiRetrievalConfig config = findConfig(id);
        String query = request == null ? "" : nullToBlank(request.getQuery());
        Map<String, Object> variables = request == null ? Map.of() : request.getVariables();
        if (!config.isEnabled()) {
            auditLogService.record("ai_retrieval_config.test", "ai_retrieval_config", config.getId(), configDetails(config));
            return AiRetrievalConfigTestResponse.failure(
                    config.getProvider(),
                    config.getRetrievalType(),
                    query,
                    "Mock retrieval test failed: config is disabled."
            );
        }
        auditLogService.record("ai_retrieval_config.test", "ai_retrieval_config", config.getId(), configDetails(config));
        return AiRetrievalConfigTestResponse.success(
                config.getProvider(),
                config.getRetrievalType(),
                query,
                buildMockPreview(config, query, variables)
        );
    }

    private void apply(AiRetrievalConfig config, AiRetrievalConfigRequest request, boolean retainBlankKey) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required.");
        }
        String retrievalType = normalizeRequired(request.getRetrievalType(), "retrievalType");
        String provider = normalizeRequired(request.getProvider(), "provider");
        config.setRetrievalType(retrievalType);
        config.setProvider(provider);
        config.setDisplayName(defaultText(request.getDisplayName(), provider));
        config.setEndpointUrl(nullToBlank(request.getEndpointUrl()));
        config.setAuthType(defaultText(request.getAuthType(), "none"));
        if (!retainBlankKey || StringUtils.hasText(request.getApiKey())) {
            config.setApiKey(cryptoService.encrypt(nullToBlank(request.getApiKey())));
        }
        config.setKeyParamName(defaultText(request.getKeyParamName(), "key"));
        config.setRequestTemplate(defaultText(request.getRequestTemplate(), "{}"));
        config.setResponseMapping(defaultText(request.getResponseMapping(), "{}"));
        config.setEnabled(request.isEnabled());
        config.setPriority(request.getPriority());
        config.setRemark(nullToBlank(request.getRemark()));
    }

    private String buildMockPreview(AiRetrievalConfig config, String query, Map<String, Object> variables) {
        Map<String, Object> preview = new LinkedHashMap<>();
        preview.put("provider", config.getProvider());
        preview.put("retrievalType", config.getRetrievalType());
        preview.put("query", query);
        preview.put("endpointUrl", config.getEndpointUrl());
        preview.put("authType", config.getAuthType());
        preview.put("keyParamName", config.getKeyParamName());
        preview.put("requestTemplate", config.getRequestTemplate());
        preview.put("responseMapping", config.getResponseMapping());
        preview.put("variables", variables == null ? Map.of() : variables);
        preview.put("mockItems", List.of(
                Map.of(
                        "title", "Mock retrieval result",
                        "summary", "Preview generated locally for admin frontend integration."
                )
        ));
        try {
            return objectMapper.writeValueAsString(preview);
        } catch (JsonProcessingException ex) {
            return "{"
                    + "\"provider\":\"" + config.getProvider() + "\","
                    + "\"retrievalType\":\"" + config.getRetrievalType() + "\","
                    + "\"query\":\"" + query + "\""
                    + "}";
        }
    }

    private AiRetrievalConfig findConfig(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AI retrieval config not found."));
    }

    private String configDetails(AiRetrievalConfig config) {
        return "provider=" + config.getProvider()
                + ", retrievalType=" + config.getRetrievalType()
                + ", displayName=" + config.getDisplayName();
    }

    private String normalizeRequired(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " cannot be blank.");
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value.trim();
    }
}
