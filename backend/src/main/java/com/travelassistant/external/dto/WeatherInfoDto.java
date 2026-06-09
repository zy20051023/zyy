package com.travelassistant.external.dto;

public class WeatherInfoDto {
    private String provider;
    private String summary;
    private boolean fallback;

    public WeatherInfoDto() {
    }

    public WeatherInfoDto(String provider, String summary, boolean fallback) {
        this.provider = provider;
        this.summary = summary;
        this.fallback = fallback;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public boolean isFallback() {
        return fallback;
    }

    public void setFallback(boolean fallback) {
        this.fallback = fallback;
    }
}
