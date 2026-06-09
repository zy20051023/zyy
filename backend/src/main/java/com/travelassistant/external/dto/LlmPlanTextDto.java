package com.travelassistant.external.dto;

import java.util.ArrayList;
import java.util.List;

public class LlmPlanTextDto {
    private String provider;
    private String overview;
    private List<String> tips = new ArrayList<>();
    private boolean fallback;

    public LlmPlanTextDto() {
    }

    public LlmPlanTextDto(String provider, String overview, List<String> tips, boolean fallback) {
        this.provider = provider;
        this.overview = overview;
        this.tips = tips;
        this.fallback = fallback;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public List<String> getTips() {
        return tips;
    }

    public void setTips(List<String> tips) {
        this.tips = tips;
    }

    public boolean isFallback() {
        return fallback;
    }

    public void setFallback(boolean fallback) {
        this.fallback = fallback;
    }
}
