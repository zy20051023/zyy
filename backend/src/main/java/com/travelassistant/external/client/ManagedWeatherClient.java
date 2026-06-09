package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.api.runtime.ExternalApiInvocationResult;
import com.travelassistant.external.api.runtime.ExternalApiRuntimeService;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;

import java.util.Map;

public class ManagedWeatherClient implements WeatherClient {
    private final ExternalApiRuntimeService runtimeService;
    private final WeatherClient fallback;
    private final ExternalInfoProperties properties;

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
    public WeatherInfoDto getWeather(TravelRequestDto request) {
        if (runtimeService.findEndpoint("weather", "weather-live").isEmpty()) {
            return fallback.getWeather(request);
        }
        try {
            ExternalApiInvocationResult result = runtimeService.invoke("weather", "weather-live",
                    Map.of(
                            "city", request.getDestinationCity(),
                            // 高德天气接口的 city 参数需要 adcode，模板保留 city/cityCode 两种变量以兼容通用天气服务。
                            "cityCode", properties.resolveWeatherCityCode(request.getDestinationCity())
                    ));
            String city = result.readMapping("cityPath").orElse(request.getDestinationCity());
            String weather = result.readMapping("weatherPath").orElse("未知天气");
            String temperature = result.readMapping("temperaturePath").orElse("未知温度");
            String windDirection = result.readMapping("windDirectionPath").orElse("未知风向");
            String windPower = result.readMapping("windPowerPath").orElse("未知风力");
            String reportTime = result.readMapping("reportTimePath").orElse("当前");
            String summary = city + "实时天气：" + weather + "，气温 " + temperature
                    + "℃，" + windDirection + "风 " + windPower + " 级。更新时间：" + reportTime
                    + "。建议结合当天体感准备雨具、防晒和舒适鞋。";
            return new WeatherInfoDto(result.getProvider(), summary, false);
        } catch (RuntimeException ex) {
            return fallback.getWeather(request);
        }
    }
}
