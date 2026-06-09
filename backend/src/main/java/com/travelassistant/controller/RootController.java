package com.travelassistant.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RootController {
    @GetMapping(value = "/", produces = MediaType.TEXT_PLAIN_VALUE)
    public String index() {
        return String.join(System.lineSeparator(),
                "Travel Assistant backend is running.",
                "Frontend: http://127.0.0.1:5173",
                "Health check: /api/health",
                "API base: /api"
        );
    }
}
