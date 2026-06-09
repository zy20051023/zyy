package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;

public class MockWeatherClient implements WeatherClient {
    private final ExternalInfoProperties properties;

    public MockWeatherClient(ExternalInfoProperties properties) {
        this.properties = properties;
    }

    @Override
    public WeatherInfoDto getWeather(TravelRequestDto request) {
        String base = request.getDestinationCity() + "出行建议：";
        String summary;
        if (request.getStartDate() == null || request.getStartDate().isBlank()) {
            summary = base + "未填写出发日期，建议出发前一天查看天气，准备雨伞、防晒和舒适鞋。";
        } else {
            summary = base + request.getStartDate() + " 前后建议关注实时天气。夏季优先防晒补水，春秋带薄外套，雨季携带雨伞。";
        }
        return new WeatherInfoDto(properties.getWeatherProvider(), summary, true);
    }
}
