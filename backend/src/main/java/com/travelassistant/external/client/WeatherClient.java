package com.travelassistant.external.client;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.WeatherInfoDto;

public interface WeatherClient {
    WeatherInfoDto getWeather(TravelRequestDto request);
}
