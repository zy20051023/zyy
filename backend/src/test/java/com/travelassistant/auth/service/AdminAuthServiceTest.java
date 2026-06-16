package com.travelassistant.auth.service;

import com.travelassistant.auth.config.AdminAuthProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class AdminAuthServiceTest {
    @Test
    void rejectsBlankPasswordAndTokenConfiguration() {
        AdminAuthProperties properties = new AdminAuthProperties();
        properties.setUsername("admin");
        properties.setPassword("");
        properties.setToken("");
        AdminAuthService service = new AdminAuthService(properties);

        assertFalse(service.canLogin("admin", ""));
        assertFalse(service.isAuthorized("Bearer "));
    }
}
