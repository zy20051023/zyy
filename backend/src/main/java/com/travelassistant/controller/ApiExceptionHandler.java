package com.travelassistant.controller;

import com.travelassistant.service.ai.AiTravelPlanningException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(AiTravelPlanningException.class)
    public ResponseEntity<Map<String, Object>> handleAiTravelPlanning(AiTravelPlanningException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", 400,
                "error", "AI_TRAVEL_PLANNING_FAILED",
                "message", ex.getMessage(),
                "time", LocalDateTime.now().toString()
        ));
    }
}
