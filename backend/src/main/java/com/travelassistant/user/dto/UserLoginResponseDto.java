package com.travelassistant.user.dto;

public class UserLoginResponseDto {
    private String token;
    private String role;
    private String username;
    private String displayName;

    public UserLoginResponseDto() {
    }

    public UserLoginResponseDto(String token, String role, String username, String displayName) {
        this.token = token;
        this.role = role;
        this.username = username;
        this.displayName = displayName;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }
}
