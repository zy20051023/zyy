package com.travelassistant.external.api.dto;

import java.util.List;

public class ExternalApiConfigTestResponse {
    private boolean success;
    private String message;
    private String provider;
    private String abilityType;
    private int totalCount;
    private int passedCount;
    private int failedCount;
    private List<ExternalApiEndpointTestResponse> results = List.of();

    public static ExternalApiConfigTestResponse from(String provider, String abilityType,
                                                     List<ExternalApiEndpointTestResponse> results) {
        List<ExternalApiEndpointTestResponse> safeResults = results == null ? List.of() : results;
        int total = safeResults.size();
        int passed = (int) safeResults.stream().filter(ExternalApiEndpointTestResponse::isSuccess).count();
        int failed = total - passed;

        ExternalApiConfigTestResponse response = new ExternalApiConfigTestResponse();
        response.setSuccess(total > 0 && failed == 0);
        response.setProvider(provider);
        response.setAbilityType(abilityType);
        response.setTotalCount(total);
        response.setPassedCount(passed);
        response.setFailedCount(failed);
        response.setResults(safeResults);
        response.setMessage(response.isSuccess()
                ? "API 配置测试成功：" + passed + "/" + total + " 个 Endpoint 通过。"
                : "API 配置测试失败：" + passed + "/" + total + " 个 Endpoint 通过"
                + failedEndpointSuffix(safeResults) + "。");
        return response;
    }

    public static ExternalApiConfigTestResponse noEnabledEndpoint(String provider, String abilityType) {
        ExternalApiConfigTestResponse response = new ExternalApiConfigTestResponse();
        response.setSuccess(false);
        response.setMessage("没有启用的 Endpoint，请至少启用一个接口能力后再测试。");
        response.setProvider(provider);
        response.setAbilityType(abilityType);
        response.setResults(List.of());
        return response;
    }

    private static String failedEndpointSuffix(List<ExternalApiEndpointTestResponse> results) {
        String failedEndpoints = results.stream()
                .filter(result -> !result.isSuccess())
                .map(ExternalApiEndpointTestResponse::getEndpointType)
                .filter(endpointType -> endpointType != null && !endpointType.isBlank())
                .reduce((left, right) -> left + "," + right)
                .orElse("");
        return failedEndpoints.isBlank() ? "" : "；失败 Endpoint：" + failedEndpoints;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getAbilityType() {
        return abilityType;
    }

    public void setAbilityType(String abilityType) {
        this.abilityType = abilityType;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public int getPassedCount() {
        return passedCount;
    }

    public void setPassedCount(int passedCount) {
        this.passedCount = passedCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }

    public List<ExternalApiEndpointTestResponse> getResults() {
        return results;
    }

    public void setResults(List<ExternalApiEndpointTestResponse> results) {
        this.results = results == null ? List.of() : results;
    }
}
