package com.travelassistant.external.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "external-info")
public class ExternalInfoProperties {
    /**
     * 总开关：关闭后只使用本地数据库数据生成行程。
     */
    private boolean enabled = true;

    /**
     * 当前阶段使用模拟外部数据；接入真实 API 后可以关闭 mock。
     */
    private boolean mockEnabled = true;

    private boolean weatherEnabled = true;
    private boolean mapEnabled = true;
    private boolean searchEnabled = false;
    private boolean llmEnabled = false;
    private String weatherProvider = "mock";
    private String mapProvider = "mock";
    private String searchProvider = "mock";
    private String llmProvider = "deepseek";
    private String amapWebServiceKey = "";
    private String weatherApiKey = "";
    private String weatherEndpoint = "https://restapi.amap.com/v3/weather/weatherInfo";
    private String mapApiKey = "";
    private String mapGeoEndpoint = "https://restapi.amap.com/v3/geocode/geo";
    private String mapWalkingEndpoint = "https://restapi.amap.com/v3/direction/walking";
    private String searchApiKey = "";
    private String searchEndpoint = "https://restapi.amap.com/v3/place/text";
    private String llmApiKey = "";
    private String llmEndpoint = "https://api.deepseek.com/chat/completions";
    private String llmModel = "deepseek-v4-flash";
    private int llmMaxTokens = 700;
    private String weatherDefaultCityCode = "510100";
    private String weatherCityCodeChengdu = "510100";
    private String weatherCityCodeChongqing = "500000";
    private String weatherCityCodeBeijing = "110000";
    private String weatherCityCodeXiamen = "350200";
    private String weatherCityCodeHangzhou = "330100";
    private String weatherCityCodes = "";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isMockEnabled() {
        return mockEnabled;
    }

    public void setMockEnabled(boolean mockEnabled) {
        this.mockEnabled = mockEnabled;
    }

    public boolean isWeatherEnabled() {
        return weatherEnabled;
    }

    public void setWeatherEnabled(boolean weatherEnabled) {
        this.weatherEnabled = weatherEnabled;
    }

    public boolean isMapEnabled() {
        return mapEnabled;
    }

    public void setMapEnabled(boolean mapEnabled) {
        this.mapEnabled = mapEnabled;
    }

    public boolean isSearchEnabled() {
        return searchEnabled;
    }

    public void setSearchEnabled(boolean searchEnabled) {
        this.searchEnabled = searchEnabled;
    }

    public boolean isLlmEnabled() {
        return llmEnabled;
    }

    public void setLlmEnabled(boolean llmEnabled) {
        this.llmEnabled = llmEnabled;
    }

    public String getWeatherProvider() {
        return weatherProvider;
    }

    public void setWeatherProvider(String weatherProvider) {
        this.weatherProvider = weatherProvider;
    }

    public String getMapProvider() {
        return mapProvider;
    }

    public void setMapProvider(String mapProvider) {
        this.mapProvider = mapProvider;
    }

    public String getSearchProvider() {
        return searchProvider;
    }

    public void setSearchProvider(String searchProvider) {
        this.searchProvider = searchProvider;
    }

    public String getLlmProvider() {
        return llmProvider;
    }

    public void setLlmProvider(String llmProvider) {
        this.llmProvider = llmProvider;
    }

    public String getWeatherApiKey() {
        return weatherApiKey;
    }

    public void setWeatherApiKey(String weatherApiKey) {
        this.weatherApiKey = weatherApiKey;
    }

    public String getAmapWebServiceKey() {
        return amapWebServiceKey;
    }

    public void setAmapWebServiceKey(String amapWebServiceKey) {
        this.amapWebServiceKey = amapWebServiceKey;
    }

    public String resolveWeatherApiKey() {
        return resolveSpecificOrSharedKey(weatherApiKey);
    }

    public String resolveMapApiKey() {
        return resolveSpecificOrSharedKey(mapApiKey);
    }

    public String resolveSearchApiKey() {
        return resolveSpecificOrSharedKey(searchApiKey);
    }

    public String getWeatherEndpoint() {
        return weatherEndpoint;
    }

    public void setWeatherEndpoint(String weatherEndpoint) {
        this.weatherEndpoint = weatherEndpoint;
    }

    public String getMapApiKey() {
        return mapApiKey;
    }

    public void setMapApiKey(String mapApiKey) {
        this.mapApiKey = mapApiKey;
    }

    public String getMapGeoEndpoint() {
        return mapGeoEndpoint;
    }

    public void setMapGeoEndpoint(String mapGeoEndpoint) {
        this.mapGeoEndpoint = mapGeoEndpoint;
    }

    public String getMapWalkingEndpoint() {
        return mapWalkingEndpoint;
    }

    public void setMapWalkingEndpoint(String mapWalkingEndpoint) {
        this.mapWalkingEndpoint = mapWalkingEndpoint;
    }

    public String getSearchApiKey() {
        return searchApiKey;
    }

    public void setSearchApiKey(String searchApiKey) {
        this.searchApiKey = searchApiKey;
    }

    public String getSearchEndpoint() {
        return searchEndpoint;
    }

    public void setSearchEndpoint(String searchEndpoint) {
        this.searchEndpoint = searchEndpoint;
    }

    public String getLlmApiKey() {
        return llmApiKey;
    }

    public void setLlmApiKey(String llmApiKey) {
        this.llmApiKey = llmApiKey;
    }

    public String getLlmEndpoint() {
        return llmEndpoint;
    }

    public void setLlmEndpoint(String llmEndpoint) {
        this.llmEndpoint = llmEndpoint;
    }

    public String getLlmModel() {
        return llmModel;
    }

    public void setLlmModel(String llmModel) {
        this.llmModel = llmModel;
    }

    public int getLlmMaxTokens() {
        return llmMaxTokens;
    }

    public void setLlmMaxTokens(int llmMaxTokens) {
        this.llmMaxTokens = llmMaxTokens;
    }

    public String getWeatherDefaultCityCode() {
        return weatherDefaultCityCode;
    }

    public void setWeatherDefaultCityCode(String weatherDefaultCityCode) {
        this.weatherDefaultCityCode = weatherDefaultCityCode;
    }

    public String getWeatherCityCodeChengdu() {
        return weatherCityCodeChengdu;
    }

    public void setWeatherCityCodeChengdu(String weatherCityCodeChengdu) {
        this.weatherCityCodeChengdu = weatherCityCodeChengdu;
    }

    public String getWeatherCityCodeChongqing() {
        return weatherCityCodeChongqing;
    }

    public void setWeatherCityCodeChongqing(String weatherCityCodeChongqing) {
        this.weatherCityCodeChongqing = weatherCityCodeChongqing;
    }

    public String getWeatherCityCodeBeijing() {
        return weatherCityCodeBeijing;
    }

    public void setWeatherCityCodeBeijing(String weatherCityCodeBeijing) {
        this.weatherCityCodeBeijing = weatherCityCodeBeijing;
    }

    public String getWeatherCityCodeXiamen() {
        return weatherCityCodeXiamen;
    }

    public void setWeatherCityCodeXiamen(String weatherCityCodeXiamen) {
        this.weatherCityCodeXiamen = weatherCityCodeXiamen;
    }

    public String getWeatherCityCodeHangzhou() {
        return weatherCityCodeHangzhou;
    }

    public void setWeatherCityCodeHangzhou(String weatherCityCodeHangzhou) {
        this.weatherCityCodeHangzhou = weatherCityCodeHangzhou;
    }

    public String getWeatherCityCodes() {
        return weatherCityCodes;
    }

    public void setWeatherCityCodes(String weatherCityCodes) {
        this.weatherCityCodes = weatherCityCodes;
    }

    public String resolveWeatherCityCode(String destinationCity) {
        String normalizedCity = normalizeCity(destinationCity);
        if (normalizedCity.isBlank()) {
            return weatherDefaultCityCode;
        }
        Map<String, String> codes = weatherCityCodeMap();
        String exactCode = codes.get(normalizedCity);
        if (exactCode != null) {
            return exactCode;
        }
        for (Map.Entry<String, String> entry : codes.entrySet()) {
            if (normalizedCity.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return weatherDefaultCityCode;
    }

    private Map<String, String> weatherCityCodeMap() {
        Map<String, String> codes = new LinkedHashMap<>();
        putCode(codes, "成都", weatherCityCodeChengdu);
        putCode(codes, "重庆", weatherCityCodeChongqing);
        putCode(codes, "北京", weatherCityCodeBeijing);
        putCode(codes, "厦门", weatherCityCodeXiamen);
        putCode(codes, "杭州", weatherCityCodeHangzhou);

        putCode(codes, "上海", "310000");
        putCode(codes, "广州", "440100");
        putCode(codes, "深圳", "440300");
        putCode(codes, "南京", "320100");
        putCode(codes, "苏州", "320500");
        putCode(codes, "西安", "610100");
        putCode(codes, "武汉", "420100");
        putCode(codes, "长沙", "430100");
        putCode(codes, "青岛", "370200");
        putCode(codes, "大理", "532900");
        putCode(codes, "丽江", "530700");
        putCode(codes, "三亚", "460200");
        putCode(codes, "天津", "120000");

        for (String entry : weatherCityCodes.split(",")) {
            String[] pair = entry.trim().split("[:：]", 2);
            if (pair.length != 2) {
                continue;
            }
            putCode(codes, pair[0], pair[1]);
        }
        return codes;
    }

    private void putCode(Map<String, String> codes, String city, String code) {
        String normalizedCity = normalizeCity(city);
        String normalizedCode = code == null ? "" : code.trim();
        if (!normalizedCity.isBlank() && !normalizedCode.isBlank()) {
            codes.put(normalizedCity, normalizedCode);
        }
    }

    private String normalizeCity(String city) {
        if (city == null) {
            return "";
        }
        String normalized = city.trim();
        if (normalized.endsWith("市")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private String resolveSpecificOrSharedKey(String specificKey) {
        if (specificKey != null && !specificKey.trim().isBlank()) {
            return specificKey.trim();
        }
        return amapWebServiceKey == null ? "" : amapWebServiceKey.trim();
    }
}
