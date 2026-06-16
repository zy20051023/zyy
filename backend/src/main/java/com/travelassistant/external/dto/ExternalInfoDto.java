package com.travelassistant.external.dto;

import java.util.ArrayList;
import java.util.List;

public class ExternalInfoDto {
    private boolean enabled;
    private String weatherSummary;
    private String routeSummary;
    private String dataFreshness;
    private List<WeatherInfoDto.ForecastDayDto> weatherForecasts = new ArrayList<>();
    private List<String> notices = new ArrayList<>();
    private List<String> sources = new ArrayList<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getWeatherSummary() {
        return weatherSummary;
    }

    public void setWeatherSummary(String weatherSummary) {
        this.weatherSummary = weatherSummary;
    }

    public String getRouteSummary() {
        return routeSummary;
    }

    public void setRouteSummary(String routeSummary) {
        this.routeSummary = routeSummary;
    }

    public String getDataFreshness() {
        return dataFreshness;
    }

    public void setDataFreshness(String dataFreshness) {
        this.dataFreshness = dataFreshness;
    }

    public List<WeatherInfoDto.ForecastDayDto> getWeatherForecasts() {
        return weatherForecasts;
    }

    public void setWeatherForecasts(List<WeatherInfoDto.ForecastDayDto> weatherForecasts) {
        this.weatherForecasts = weatherForecasts == null ? new ArrayList<>() : weatherForecasts;
    }

    public List<String> getNotices() {
        return notices;
    }

    public void setNotices(List<String> notices) {
        this.notices = notices;
    }

    public List<String> getSources() {
        return sources;
    }

    public void setSources(List<String> sources) {
        this.sources = sources;
    }
}
