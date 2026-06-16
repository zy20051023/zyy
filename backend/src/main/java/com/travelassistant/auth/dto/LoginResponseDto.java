package com.travelassistant.auth.dto;

public class LoginResponseDto {
    private final String token;
    private final String role;
    private final String displayName;

    public LoginResponseDto(String token, String role, String displayName) {
        this.token = token;
        this.role = role;
        this.displayName = displayName;
    }

    public String getToken() {
        return token;
    }

    public String getRole() {
        return role;
    }

    public String getDisplayName() {
        return displayName;
    }
}
