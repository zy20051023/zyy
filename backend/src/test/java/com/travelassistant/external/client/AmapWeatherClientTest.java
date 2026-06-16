package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AmapWeatherClientTest {
    @Test
    void getWeatherUsesExpandedCityCodeForCommonDestinations() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setWeatherApiKey("test-key");
        properties.setWeatherEndpoint("https://amap.test/v3/weather/weatherInfo");
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AmapWeatherClient client = new AmapWeatherClient(properties, restTemplate);

        server.expect(requestTo(startsWith("https://amap.test/v3/weather/weatherInfo")))
                .andExpect(queryParam("key", "test-key"))
                .andExpect(queryParam("city", "320100"))
                .andExpect(queryParam("extensions", "all"))
                .andExpect(queryParam("output", "JSON"))
                .andRespond(withSuccess(forecastResponse(), MediaType.APPLICATION_JSON));

        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("南京");
        WeatherInfoDto weather = client.getWeather(request);

        assertTrue(weather.getSummary().contains("南京未来 3 天天气"));
        assertTrue(weather.getSummary().contains("晴"));
        assertEquals(3, weather.getForecasts().size());
        assertFalse(weather.isFallback());
        server.verify();
    }

    @Test
    void getWeatherIncludesThreeDayForecastCards() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setWeatherApiKey("test-key");
        properties.setWeatherEndpoint("https://amap.test/v3/weather/weatherInfo");
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AmapWeatherClient client = new AmapWeatherClient(properties, restTemplate);

        server.expect(requestTo(startsWith("https://amap.test/v3/weather/weatherInfo")))
                .andExpect(queryParam("key", "test-key"))
                .andExpect(queryParam("city", "320100"))
                .andExpect(queryParam("extensions", "all"))
                .andExpect(queryParam("output", "JSON"))
                .andRespond(withSuccess(forecastResponse(), MediaType.APPLICATION_JSON));

        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("南京");
        request.setDays(3);
        WeatherInfoDto weather = client.getWeather(request);

        assertEquals(3, weather.getForecasts().size());
        assertEquals("2026-07-01", weather.getForecasts().get(0).getDate());
        assertEquals("晴", weather.getForecasts().get(0).getDayWeather());
        assertEquals("27", weather.getForecasts().get(0).getDayTemp());
        assertTrue(weather.getSummary().contains("未来 3 天天气"));
        server.verify();
    }

    private String weatherResponse(String city, String weather, String temperature) {
        return "{"
                + "\"status\":\"1\","
                + "\"lives\":[{\"city\":\"" + city + "\",\"weather\":\"" + weather + "\",\"temperature\":\"" + temperature
                + "\",\"winddirection\":\"东\",\"windpower\":\"3\",\"reporttime\":\"2026-06-05 10:00:00\"}]"
                + "}";
    }

    private String forecastResponse() {
        return "{"
                + "\"status\":\"1\","
                + "\"forecasts\":[{"
                + "\"city\":\"南京\","
                + "\"casts\":["
                + "{\"date\":\"2026-07-01\",\"dayweather\":\"晴\",\"nightweather\":\"多云\",\"daytemp\":\"27\",\"nighttemp\":\"21\"},"
                + "{\"date\":\"2026-07-02\",\"dayweather\":\"多云\",\"nightweather\":\"小雨\",\"daytemp\":\"26\",\"nighttemp\":\"22\"},"
                + "{\"date\":\"2026-07-03\",\"dayweather\":\"小雨\",\"nightweather\":\"阴\",\"daytemp\":\"24\",\"nighttemp\":\"20\"}"
                + "]}]}";
    }
}
