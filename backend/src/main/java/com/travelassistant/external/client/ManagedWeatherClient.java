package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.api.util.JsonPathReader;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ManagedWeatherClient implements WeatherClient {
    private final ExternalApiRuntimeService runtimeService;
    private final WeatherClient fallback;
    private final ExternalInfoProperties properties;
    private final JsonPathReader jsonPathReader = new JsonPathReader();

    public ManagedWeatherClient(ExternalApiRuntimeService runtimeService, WeatherClient fallback) {
        this(runtimeService, fallback, new ExternalInfoProperties());
    }

    public ManagedWeatherClient(ExternalApiRuntimeService runtimeService,
                                WeatherClient fallback,
                                ExternalInfoProperties properties) {
        this.runtimeService = runtimeService;
        this.fallback = fallback;
        this.properties = properties;
    }

    WeatherClient getFallback() {
        return fallback;
    }

    @Override
    @SuppressWarnings("unchecked")
    public WeatherInfoDto getWeather(TravelRequestDto request) {
        if (runtimeService.findEndpoint("weather", "weather-live").isEmpty()) {
            return fallback.getWeather(request);
        }
        try {
            ExternalApiInvocationResult result = runtimeService.invoke("weather", "weather-live",
                    Map.of(
                            "city", request.getDestinationCity(),
                            "cityCode", properties.resolveWeatherCityCode(request.getDestinationCity())
                    ));
            List<WeatherInfoDto.ForecastDayDto> forecasts = new ArrayList<>();
            Object forecastsObject = result.readMappingObject("forecastsPath").orElse(null);
            if (forecastsObject instanceof List && !((List<?>) forecastsObject).isEmpty()) {
                Object firstForecast = ((List<?>) forecastsObject).get(0);
                if (firstForecast instanceof Map) {
                    Object castsObject = jsonPathReader.read((Map<String, Object>) firstForecast, "casts").orElse(null);
                    if (castsObject instanceof List) {
                        for (Object castValue : (List<?>) castsObject) {
                            if (!(castValue instanceof Map)) {
                                continue;
                            }
                            Map<String, Object> cast = (Map<String, Object>) castValue;
                            forecasts.add(new WeatherInfoDto.ForecastDayDto(
                                    value(cast, "date", ""),
                                    value(cast, "dayweather", "未知"),
                                    value(cast, "nightweather", "未知"),
                                    value(cast, "daytemp", ""),
                                    value(cast, "nighttemp", "")
                            ));
                            if (forecasts.size() >= 3) {
                                break;
                            }
                        }
                    }
                }
            }

            String city = result.readMapping("cityPath").orElse(request.getDestinationCity());
            String weather = result.readMapping("weatherPath").orElse("");
            String temperature = result.readMapping("temperaturePath").orElse("");
            String windDirection = result.readMapping("windDirectionPath").orElse("");
            String windPower = result.readMapping("windPowerPath").orElse("");
            String reportTime = result.readMapping("reportTimePath").orElse("当前");

            String summary;
            if (!weather.isBlank()) {
                summary = city + "实时天气：" + weather + "，气温 " + (temperature.isBlank() ? "待确认" : temperature)
                        + "℃，" + (windDirection.isBlank() ? "风向待确认" : windDirection + "风")
                        + " " + (windPower.isBlank() ? "风力待确认" : windPower + " 级")
                        + "。更新时间：" + reportTime + "。建议结合当天体感准备雨具、防晒和舒适鞋。";
            } else if (!forecasts.isEmpty()) {
                summary = city + "未来 3 天天气：首日 " + forecasts.get(0).getDayWeather() + "，建议结合早晚温差准备外套、雨具和舒适鞋。";
            } else {
                summary = city + "未来天气待确认，建议出发前再次确认天气。";
            }
            WeatherInfoDto weatherInfo = new WeatherInfoDto(result.getProvider(), summary, false);
            weatherInfo.setForecasts(forecasts);
            return weatherInfo;
        } catch (RuntimeException ex) {
            return fallback.getWeather(request);
        }
    }

    private String value(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null || String.valueOf(value).isBlank() ? fallback : String.valueOf(value);
    }
}
