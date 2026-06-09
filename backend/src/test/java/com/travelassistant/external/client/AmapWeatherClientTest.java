package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.WeatherInfoDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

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
                .andExpect(queryParam("extensions", "base"))
                .andExpect(queryParam("output", "JSON"))
                .andRespond(withSuccess(weatherResponse("南京", "多云", "25"), MediaType.APPLICATION_JSON));

        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("南京");
        WeatherInfoDto weather = client.getWeather(request);

        assertTrue(weather.getSummary().contains("南京实时天气"));
        assertTrue(weather.getSummary().contains("多云"));
        assertFalse(weather.isFallback());
        server.verify();
    }

    private String weatherResponse(String city, String weather, String temperature) {
        return "{"
                + "\"status\":\"1\","
                + "\"lives\":[{\"city\":\"" + city + "\",\"weather\":\"" + weather + "\",\"temperature\":\"" + temperature
                + "\",\"winddirection\":\"东\",\"windpower\":\"3\",\"reporttime\":\"2026-06-05 10:00:00\"}]"
                + "}";
    }
}
