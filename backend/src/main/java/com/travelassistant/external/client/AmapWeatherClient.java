package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AmapWeatherClient implements WeatherClient {
    private final ExternalInfoProperties properties;
    private final RestTemplate restTemplate;

    public AmapWeatherClient(ExternalInfoProperties properties) {
        this(properties, new RestTemplate());
    }

    AmapWeatherClient(ExternalInfoProperties properties, RestTemplate restTemplate) {
        this.properties = properties;
        this.restTemplate = restTemplate;
    }

    @Override
    @SuppressWarnings("unchecked")
    public WeatherInfoDto getWeather(TravelRequestDto request) {
        URI uri = UriComponentsBuilder.fromHttpUrl(properties.getWeatherEndpoint())
                .queryParam("key", properties.resolveWeatherApiKey())
                .queryParam("city", resolveCityCode(request.getDestinationCity()))
                .queryParam("extensions", "all")
                .queryParam("output", "JSON")
                .build()
                .encode()
                .toUri();

        Map<String, Object> response = restTemplate.getForObject(uri, Map.class);
        if (response == null || !"1".equals(String.valueOf(response.get("status")))) {
            throw new IllegalStateException("天气服务返回异常");
        }

        Object forecastsValue = response.get("forecasts");
        if (!(forecastsValue instanceof List) || ((List<?>) forecastsValue).isEmpty()) {
            throw new IllegalStateException("天气服务缺少预报天气数据");
        }

        Map<String, Object> forecast = (Map<String, Object>) ((List<?>) forecastsValue).get(0);
        String city = value(forecast, "city", request.getDestinationCity());
        Object castsValue = forecast.get("casts");
        if (!(castsValue instanceof List) || ((List<?>) castsValue).isEmpty()) {
            throw new IllegalStateException("天气服务缺少未来天气列表");
        }

        List<WeatherInfoDto.ForecastDayDto> forecasts = new ArrayList<>();
        for (Object castValue : (List<?>) castsValue) {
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

        String firstWeather = forecasts.isEmpty() ? "未知" : forecasts.get(0).getDayWeather();
        String summary = city + "未来 3 天天气：首日 " + firstWeather + "，建议结合早晚温差准备外套、雨具和舒适鞋。";
        WeatherInfoDto weatherInfo = new WeatherInfoDto("amap", summary, false);
        weatherInfo.setForecasts(forecasts);
        return weatherInfo;
    }

    private String resolveCityCode(String destinationCity) {
        return properties.resolveWeatherCityCode(destinationCity);
    }

    private String value(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null || String.valueOf(value).isBlank() ? fallback : String.valueOf(value);
    }
}
