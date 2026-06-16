package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
        WeatherInfoDto weatherInfo = new WeatherInfoDto(properties.getWeatherProvider(), summary, true);
        weatherInfo.setForecasts(mockForecasts(request));
        return weatherInfo;
    }

    private List<WeatherInfoDto.ForecastDayDto> mockForecasts(TravelRequestDto request) {
        List<WeatherInfoDto.ForecastDayDto> forecasts = new ArrayList<>();
        LocalDate start = parseStartDate(request.getStartDate());
        forecasts.add(new WeatherInfoDto.ForecastDayDto(start.toString(), "晴", "多云", "28", "21"));
        forecasts.add(new WeatherInfoDto.ForecastDayDto(start.plusDays(1).toString(), "多云", "小雨", "27", "22"));
        forecasts.add(new WeatherInfoDto.ForecastDayDto(start.plusDays(2).toString(), "小雨", "阴", "25", "20"));
        return forecasts;
    }

    private LocalDate parseStartDate(String startDate) {
        try {
            return (startDate == null || startDate.isBlank()) ? LocalDate.now() : LocalDate.parse(startDate);
        } catch (RuntimeException ex) {
            return LocalDate.now();
        }
    }
}
