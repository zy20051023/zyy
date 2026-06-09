package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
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
                .queryParam("extensions", "base")
                .queryParam("output", "JSON")
                .build()
                .encode()
                .toUri();

        Map<String, Object> response = restTemplate.getForObject(uri, Map.class);
        if (response == null || !"1".equals(String.valueOf(response.get("status")))) {
            throw new IllegalStateException("天气服务返回异常");
        }

        Object livesValue = response.get("lives");
        if (!(livesValue instanceof List) || ((List<?>) livesValue).isEmpty()) {
            throw new IllegalStateException("天气服务缺少实时天气数据");
        }

        Map<String, Object> live = (Map<String, Object>) ((List<?>) livesValue).get(0);
        String city = value(live, "city", request.getDestinationCity());
        String weather = value(live, "weather", "未知天气");
        String temperature = value(live, "temperature", "未知温度");
        String windDirection = value(live, "winddirection", "未知风向");
        String windPower = value(live, "windpower", "未知风力");
        String reportTime = value(live, "reporttime", "当前");
        String summary = city + "实时天气：" + weather + "，气温 " + temperature
                + "℃，" + windDirection + "风 " + windPower + " 级。更新时间：" + reportTime
                + "。建议结合当天体感准备雨具、防晒和舒适鞋。";
        return new WeatherInfoDto("amap", summary, false);
    }

    private String resolveCityCode(String destinationCity) {
        return properties.resolveWeatherCityCode(destinationCity);
    }

    private String value(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null || String.valueOf(value).isBlank() ? fallback : String.valueOf(value);
    }
}
