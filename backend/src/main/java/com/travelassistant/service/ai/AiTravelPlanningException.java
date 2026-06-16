package com.travelassistant.service.ai;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class AiTravelPlanningException extends RuntimeException {
    public AiTravelPlanningException(String message) {
        super(message);
    }

    public AiTravelPlanningException(String message, Throwable cause) {
        super(message, cause);
    }
}
