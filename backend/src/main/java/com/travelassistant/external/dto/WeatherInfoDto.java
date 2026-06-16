package com.travelassistant.external.dto;

import java.util.ArrayList;
import java.util.List;

public class WeatherInfoDto {
    private String provider;
    private String summary;
    private boolean fallback;
    private List<ForecastDayDto> forecasts = new ArrayList<>();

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

    public List<ForecastDayDto> getForecasts() {
        return forecasts;
    }

    public void setForecasts(List<ForecastDayDto> forecasts) {
        this.forecasts = forecasts == null ? new ArrayList<>() : forecasts;
    }

    public static class ForecastDayDto {
        private String date;
        private String dayWeather;
        private String nightWeather;
        private String dayTemp;
        private String nightTemp;

        public ForecastDayDto() {
        }

        public ForecastDayDto(String date, String dayWeather, String nightWeather, String dayTemp, String nightTemp) {
            this.date = date;
            this.dayWeather = dayWeather;
            this.nightWeather = nightWeather;
            this.dayTemp = dayTemp;
            this.nightTemp = nightTemp;
        }

        public String getDate() {
            return date;
        }

        public void setDate(String date) {
            this.date = date;
        }

        public String getDayWeather() {
            return dayWeather;
        }

        public void setDayWeather(String dayWeather) {
            this.dayWeather = dayWeather;
        }

        public String getNightWeather() {
            return nightWeather;
        }

        public void setNightWeather(String nightWeather) {
            this.nightWeather = nightWeather;
        }

        public String getDayTemp() {
            return dayTemp;
        }

        public void setDayTemp(String dayTemp) {
            this.dayTemp = dayTemp;
        }

        public String getNightTemp() {
            return nightTemp;
        }

        public void setNightTemp(String nightTemp) {
            this.nightTemp = nightTemp;
        }
    }
}
