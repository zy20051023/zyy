package com.travelassistant.auth.service;

import com.travelassistant.auth.config.AdminAuthProperties;
import com.travelassistant.auth.dto.LoginResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AdminAuthService {
    private final AdminAuthProperties properties;

    public AdminAuthService(AdminAuthProperties properties) {
        this.properties = properties;
    }

    public boolean canLogin(String username, String password) {
        if (!StringUtils.hasText(properties.getUsername()) || !StringUtils.hasText(properties.getPassword())) {
            return false;
        }
        return properties.getUsername().equals(username) && properties.getPassword().equals(password);
    }

    public LoginResponseDto buildLoginResponse() {
        return new LoginResponseDto(properties.getToken(), "ADMIN", properties.getDisplayName());
    }

    public boolean isAuthorized(String authorizationHeader) {
        if (!StringUtils.hasText(properties.getToken())) {
            return false;
        }
        if (!StringUtils.hasText(authorizationHeader)) {
            return false;
        }
        String token = authorizationHeader.startsWith("Bearer ")
                ? authorizationHeader.substring("Bearer ".length())
                : authorizationHeader;
        return properties.getToken().equals(token.trim());
    }
}
