package com.travelassistant.external.dto;

import java.util.ArrayList;
import java.util.List;

public class SearchInfoDto {
    private String provider;
    private List<String> notices = new ArrayList<>();
    private boolean fallback;

    public SearchInfoDto() {
    }

    public SearchInfoDto(String provider, List<String> notices, boolean fallback) {
        this.provider = provider;
        this.notices = notices;
        this.fallback = fallback;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public List<String> getNotices() {
        return notices;
    }

    public void setNotices(List<String> notices) {
        this.notices = notices;
    }

    public boolean isFallback() {
        return fallback;
    }

    public void setFallback(boolean fallback) {
        this.fallback = fallback;
    }
}
