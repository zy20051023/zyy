package com.travelassistant.external.api.service;

import com.travelassistant.audit.service.AuditLogService;
import com.travelassistant.external.api.dto.ExternalApiConfigRequest;
import com.travelassistant.external.api.dto.ExternalApiConfigResponse;
import com.travelassistant.external.api.dto.ExternalApiConfigTestResponse;
import com.travelassistant.external.api.dto.ExternalApiEndpointRequest;
import com.travelassistant.external.api.dto.ExternalApiEndpointResponse;
import com.travelassistant.external.api.dto.ExternalApiEndpointTestRequest;
import com.travelassistant.external.api.dto.ExternalApiEndpointTestResponse;
import com.travelassistant.external.api.model.ExternalApiConfig;
import com.travelassistant.external.api.model.ExternalApiEndpoint;
import com.travelassistant.external.api.repository.ExternalApiConfigRepository;
import com.travelassistant.external.api.repository.ExternalApiEndpointRepository;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.security.SecretCryptoService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ExternalApiConfigService {
    private final ExternalApiConfigRepository configRepository;
    private final ExternalApiEndpointRepository endpointRepository;
    private final ExternalApiRuntimeService runtimeService;
    private final SecretCryptoService cryptoService;
    private final AuditLogService auditLogService;

    public ExternalApiConfigService(ExternalApiConfigRepository configRepository,
                                    ExternalApiEndpointRepository endpointRepository,
                                    ExternalApiRuntimeService runtimeService,
                                    SecretCryptoService cryptoService,
                                    AuditLogService auditLogService) {
        this.configRepository = configRepository;
        this.endpointRepository = endpointRepository;
        this.runtimeService = runtimeService;
        this.cryptoService = cryptoService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<ExternalApiConfigResponse> list() {
        return configRepository.findAll().stream()
                .map(ExternalApiConfigResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ExternalApiConfigResponse detail(Long id) {
        return ExternalApiConfigResponse.from(findConfig(id));
    }

    @Transactional
    public ExternalApiConfigResponse create(ExternalApiConfigRequest request) {
        ExternalApiConfig config = new ExternalApiConfig();
        applyConfig(config, request);
        ExternalApiConfig saved = configRepository.save(config);
        if (saved.isEnabled()) {
            enableOnly(saved);
        }
        auditLogService.record("external_api_config.create", "external_api_config", saved.getId(), configDetails(saved));
        return ExternalApiConfigResponse.from(saved);
    }

    @Transactional
    public ExternalApiConfigResponse update(Long id, ExternalApiConfigRequest request) {
        ExternalApiConfig config = findConfig(id);
        applyConfig(config, request);
        ExternalApiConfig saved = configRepository.save(config);
        if (saved.isEnabled()) {
            enableOnly(saved);
        }
        auditLogService.record("external_api_config.update", "external_api_config", saved.getId(), configDetails(saved));
        return ExternalApiConfigResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        ExternalApiConfig config = findConfig(id);
        auditLogService.record("external_api_config.delete", "external_api_config", config.getId(), configDetails(config));
        configRepository.delete(config);
    }

    @Transactional
    public ExternalApiConfigResponse enable(Long id) {
        ExternalApiConfig config = findConfig(id);
        config.setEnabled(true);
        enableOnly(config);
        auditLogService.record("external_api_config.enable", "external_api_config", config.getId(), configDetails(config));
        return ExternalApiConfigResponse.from(config);
    }

    @Transactional
    public ExternalApiEndpointResponse createEndpoint(Long configId, ExternalApiEndpointRequest request) {
        ExternalApiConfig config = findConfig(configId);
        ExternalApiEndpoint endpoint = new ExternalApiEndpoint();
        endpoint.setConfig(config);
        applyEndpoint(endpoint, request, false);
        ExternalApiEndpoint saved = endpointRepository.save(endpoint);
        config.getEndpoints().add(saved);
        auditLogService.record("external_api_endpoint.create", "external_api_endpoint", saved.getId(), endpointDetails(config, saved));
        return ExternalApiEndpointResponse.from(saved);
    }

    @Transactional
    public ExternalApiEndpointResponse updateEndpoint(Long configId, Long endpointId, ExternalApiEndpointRequest request) {
        findConfig(configId);
        ExternalApiEndpoint endpoint = findEndpoint(endpointId);
        ensureEndpointBelongsToConfig(configId, endpoint);
        applyEndpoint(endpoint, request, true);
        ExternalApiEndpoint saved = endpointRepository.save(endpoint);
        auditLogService.record("external_api_endpoint.update", "external_api_endpoint", saved.getId(), endpointDetails(saved.getConfig(), saved));
        return ExternalApiEndpointResponse.from(saved);
    }

    @Transactional
    public void deleteEndpoint(Long configId, Long endpointId) {
        findConfig(configId);
        ExternalApiEndpoint endpoint = findEndpoint(endpointId);
        ensureEndpointBelongsToConfig(configId, endpoint);
        auditLogService.record("external_api_endpoint.delete", "external_api_endpoint", endpoint.getId(), endpointDetails(endpoint.getConfig(), endpoint));
        endpointRepository.delete(endpoint);
    }

    @Transactional
    public ExternalApiEndpointTestResponse testEndpoint(Long configId, Long endpointId,
                                                        ExternalApiEndpointTestRequest request) {
        ExternalApiConfig config = findConfig(configId);
        ExternalApiEndpoint endpoint = findEndpoint(endpointId);
        ensureEndpointBelongsToConfig(configId, endpoint);
        ExternalApiEndpointTestResponse response = runEndpointTest(config, endpoint, request);
        auditLogService.record("external_api_endpoint.test", "external_api_endpoint", endpoint.getId(), endpointDetails(config, endpoint));
        return response;
    }

    @Transactional
    public ExternalApiConfigTestResponse testConfig(Long configId, ExternalApiEndpointTestRequest request) {
        ExternalApiConfig config = findConfig(configId);
        List<ExternalApiEndpoint> enabledEndpoints = config.getEndpoints().stream()
                .filter(ExternalApiEndpoint::isEnabled)
                .collect(Collectors.toList());
        if (enabledEndpoints.isEmpty()) {
            auditLogService.record("external_api_config.test", "external_api_config", config.getId(), configDetails(config));
            return ExternalApiConfigTestResponse.noEnabledEndpoint(config.getProvider(), config.getAbilityType());
        }

        List<ExternalApiEndpointTestResponse> results = enabledEndpoints.stream()
                .map(endpoint -> runEndpointTest(config, endpoint, request))
                .collect(Collectors.toList());
        auditLogService.record("external_api_config.test", "external_api_config", config.getId(), configDetails(config));
        return ExternalApiConfigTestResponse.from(config.getProvider(), config.getAbilityType(), results);
    }

    private ExternalApiEndpointTestResponse runEndpointTest(ExternalApiConfig config, ExternalApiEndpoint endpoint,
                                                            ExternalApiEndpointTestRequest request) {
        if (!StringUtils.hasText(endpoint.getUrl())) {
            return ExternalApiEndpointTestResponse.failure("Endpoint URL is not configured.",
                    config.getProvider(), endpoint.getEndpointType());
        }
        if (requiresApiKey(endpoint.getAuthType()) && !hasConfiguredApiKey(endpoint.getApiKey())) {
            return ExternalApiEndpointTestResponse.failure("测试失败：未配置 API Key，请填写密钥后再测试。",
                    config.getProvider(), endpoint.getEndpointType());
        }

        Map<String, Object> variables = request == null ? Map.of() : request.getVariables();
        try {
            long startedAt = System.nanoTime();
            ExternalApiInvocationResult result = runtimeService.invokeEndpointForTest(config.getId(), endpoint.getId(), variables);
            long durationMs = (System.nanoTime() - startedAt) / 1_000_000;
            String businessFailure = describeBusinessFailure(result);
            if (StringUtils.hasText(businessFailure)) {
                return ExternalApiEndpointTestResponse.failure(businessFailure,
                        result.getProvider(), result.getEndpointType());
            }
            Map<String, Object> mappedFields = result.getMappedFields();
            return ExternalApiEndpointTestResponse.success("Endpoint test succeeded.",
                    result.getProvider(),
                    result.getEndpointType(),
                    result.getStatusCode(),
                    durationMs,
                    result.getResponsePreview(),
                    mappedFields);
        } catch (RuntimeException ex) {
            return ExternalApiEndpointTestResponse.failure(describeTestFailure(ex),
                    config.getProvider(), endpoint.getEndpointType());
        }
    }

    private String describeTestFailure(RuntimeException ex) {
        if (ex instanceof RestClientResponseException) {
            RestClientResponseException responseException = (RestClientResponseException) ex;
            int statusCode = responseException.getRawStatusCode();
            String responseBody = responseException.getResponseBodyAsString();
            if (statusCode == 401 || statusCode == 403) {
                return "测试失败：鉴权失败，请检查 API Key、Key 类型、模型账号权限或余额。"
                        + remoteDetail(responseBody, responseException.getStatusText());
            }
            if (statusCode == 404) {
                return "测试失败：接口地址或模型名称不存在，请检查 Base URL、Endpoint 路径和模型名。"
                        + remoteDetail(responseBody, responseException.getStatusText());
            }
            if (statusCode == 400 || statusCode == 422) {
                return "测试失败：请求参数不符合接口要求，请检查模型名、请求模板和测试变量。"
                        + remoteDetail(responseBody, responseException.getStatusText());
            }
            if (statusCode == 429) {
                return "测试失败：请求频率或额度受限，请稍后重试或检查服务商配额。"
                        + remoteDetail(responseBody, responseException.getStatusText());
            }
            return "测试失败：远程接口返回 HTTP " + statusCode + "。"
                    + remoteDetail(responseBody, responseException.getStatusText());
        }
        if (ex instanceof ResourceAccessException) {
            return "测试失败：无法连接到接口地址，请检查 Base URL、网络、防火墙或本地模型服务是否启动。";
        }
        String message = ex.getMessage();
        if (!StringUtils.hasText(message)) {
            return "测试失败：调用接口时发生未知错误。";
        }
        return "测试失败：" + message;
    }

    private String describeBusinessFailure(ExternalApiInvocationResult result) {
        if (result == null || result.getResponse() == null) {
            return "";
        }
        if ("amap".equalsIgnoreCase(result.getProvider())) {
            return describeAmapBusinessFailure(result);
        }
        return "";
    }

    private String describeAmapBusinessFailure(ExternalApiInvocationResult result) {
        Map<String, Object> response = result.getResponse();
        String status = text(response.get("status"));
        String info = text(response.get("info"));
        String infocode = text(response.get("infocode"));
        if ("0".equals(status)) {
            return "测试失败：高德接口返回错误"
                    + detailPart(info, infocode)
                    + "。请检查 Web 服务 Key 是否有效、是否开通该接口能力、IP/Referer 白名单和账号额度。";
        }
        if ("weather-live".equalsIgnoreCase(result.getEndpointType()) && !hasNonEmptyList(response.get("lives"))) {
            return "测试失败：高德实时天气没有返回 lives 数据"
                    + detailPart(info, infocode)
                    + "。请确认测试城市使用 adcode，例如成都 510100；同时检查 Key 是否开通天气查询能力。";
        }
        return "";
    }

    private boolean hasNonEmptyList(Object value) {
        return value instanceof List && !((List<?>) value).isEmpty();
    }

    private String detailPart(String info, String infocode) {
        if (!StringUtils.hasText(info) && !StringUtils.hasText(infocode)) {
            return "";
        }
        StringBuilder builder = new StringBuilder("：");
        if (StringUtils.hasText(info)) {
            builder.append(info);
        }
        if (StringUtils.hasText(infocode)) {
            if (StringUtils.hasText(info)) {
                builder.append("，");
            }
            builder.append("infocode=").append(infocode);
        }
        return builder.toString();
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String remoteDetail(String responseBody, String fallback) {
        String detail = StringUtils.hasText(responseBody) ? responseBody.trim() : defaultText(fallback, "");
        if (!StringUtils.hasText(detail)) {
            return "";
        }
        detail = detail.replaceAll("\\s+", " ");
        if (detail.length() > 220) {
            detail = detail.substring(0, 220) + "...";
        }
        return " 远程返回：" + detail;
    }

    private boolean requiresApiKey(String authType) {
        if (!StringUtils.hasText(authType)) {
            return false;
        }
        String normalized = authType.trim().toLowerCase(Locale.ROOT);
        return "query-key".equals(normalized)
                || "header-key".equals(normalized)
                || "bearer".equals(normalized)
                || "bearer-token".equals(normalized);
    }

    private boolean hasConfiguredApiKey(String encryptedApiKey) {
        return StringUtils.hasText(cryptoService.decrypt(encryptedApiKey));
    }

    private void applyConfig(ExternalApiConfig config, ExternalApiConfigRequest request) {
        String abilityType = normalizeRequired(request.getAbilityType(), "abilityType");
        String provider = normalizeRequired(request.getProvider(), "provider");
        config.setAbilityType(abilityType);
        config.setProvider(provider);
        config.setDisplayName(defaultText(request.getDisplayName(), provider));
        config.setEnabled(request.isEnabled());
        config.setPriority(request.getPriority());
        config.setRemark(nullToBlank(request.getRemark()));
    }

    private void applyEndpoint(ExternalApiEndpoint endpoint, ExternalApiEndpointRequest request, boolean retainBlankKey) {
        endpoint.setEndpointType(normalizeRequired(request.getEndpointType(), "endpointType"));
        endpoint.setUrl(requiredText(request.getUrl(), "url"));
        endpoint.setMethod(defaultText(request.getMethod(), "GET").toUpperCase(Locale.ROOT));
        endpoint.setAuthType(defaultText(request.getAuthType(), "none"));
        if (!retainBlankKey || StringUtils.hasText(request.getApiKey())) {
            String apiKey = nullToBlank(request.getApiKey());
            validateApiKeyInput(apiKey);
            endpoint.setApiKey(cryptoService.encrypt(apiKey));
        }
        endpoint.setKeyParamName(defaultText(request.getKeyParamName(), "key"));
        endpoint.setRequestTemplate(defaultText(request.getRequestTemplate(), "{}"));
        endpoint.setResponseMapping(defaultText(request.getResponseMapping(), "{}"));
        endpoint.setEnabled(request.isEnabled());
    }

    private void enableOnly(ExternalApiConfig target) {
        List<ExternalApiConfig> configs = configRepository.findByAbilityTypeAndEnabledTrue(target.getAbilityType());
        for (ExternalApiConfig config : configs) {
            if (!config.getId().equals(target.getId())) {
                config.setEnabled(false);
            }
        }
        target.setEnabled(true);
        configRepository.saveAll(configs);
        configRepository.save(target);
    }

    private ExternalApiConfig findConfig(Long id) {
        return configRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API config not found."));
    }

    private ExternalApiEndpoint findEndpoint(Long id) {
        return endpointRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API endpoint not found."));
    }

    private void ensureEndpointBelongsToConfig(Long configId, ExternalApiEndpoint endpoint) {
        if (!configId.equals(endpoint.getConfig().getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "API endpoint not found.");
        }
    }

    private String configDetails(ExternalApiConfig config) {
        return "provider=" + config.getProvider()
                + ", abilityType=" + config.getAbilityType()
                + ", displayName=" + config.getDisplayName();
    }

    private String endpointDetails(ExternalApiConfig config, ExternalApiEndpoint endpoint) {
        return "provider=" + config.getProvider()
                + ", abilityType=" + config.getAbilityType()
                + ", endpointType=" + endpoint.getEndpointType()
                + ", url=" + endpoint.getUrl();
    }

    private String normalizeRequired(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " cannot be blank.");
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String requiredText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " cannot be blank.");
        }
        return value.trim();
    }

    private void validateApiKeyInput(String apiKey) {
        if (!StringUtils.hasText(apiKey)) {
            return;
        }
        String normalized = apiKey.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("authorization required")
                || normalized.contains("连接失败")
                || normalized.contains("测试失败")
                || normalized.contains("远程返回")
                || normalized.contains("api 配置测试失败")
                || normalized.contains("endpoint test")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "API Key 不能填写连接测试结果或错误提示，请粘贴服务商控制台生成的原始密钥。");
        }
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value.trim();
    }
}
