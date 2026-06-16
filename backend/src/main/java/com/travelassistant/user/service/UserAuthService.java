package com.travelassistant.user.service;

import com.travelassistant.user.dto.UserLoginRequestDto;
import com.travelassistant.user.dto.UserLoginResponseDto;
import com.travelassistant.user.dto.UserRegisterRequestDto;
import com.travelassistant.user.model.AppUser;
import com.travelassistant.user.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class UserAuthService {
    private final AppUserRepository appUserRepository;

    public UserAuthService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    public UserLoginResponseDto register(UserRegisterRequestDto request) {
        String username = normalize(request.getUsername());
        String password = request.getPassword() == null ? "" : request.getPassword().trim();
        if (!StringUtils.hasText(username) || password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名不能为空，密码至少 6 位");
        }
        if (appUserRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        String displayName = StringUtils.hasText(request.getDisplayName()) ? request.getDisplayName().trim() : username;
        AppUser user = appUserRepository.save(new AppUser(username, password, displayName, newToken()));
        return toResponse(user);
    }

    public UserLoginResponseDto login(UserLoginRequestDto request) {
        String username = normalize(request.getUsername());
        String password = request.getPassword() == null ? "" : request.getPassword().trim();
        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号或密码错误"));
        if (!user.getPassword().equals(password)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号或密码错误");
        }
        return toResponse(user);
    }

    public AppUser requireUser(String authorizationHeader) {
        String token = extractToken(authorizationHeader);
        if (!StringUtils.hasText(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录用户账号");
        }
        return appUserRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录"));
    }

    private UserLoginResponseDto toResponse(AppUser user) {
        return new UserLoginResponseDto(user.getToken(), "USER", user.getUsername(), user.getDisplayName());
    }

    private String extractToken(String authorizationHeader) {
        if (!StringUtils.hasText(authorizationHeader)) {
            return "";
        }
        String token = authorizationHeader.startsWith("Bearer ")
                ? authorizationHeader.substring("Bearer ".length())
                : authorizationHeader;
        return token.trim();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String newToken() {
        return "user-" + UUID.randomUUID();
    }
}
