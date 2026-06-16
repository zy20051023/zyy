package com.travelassistant.user.controller;

import com.travelassistant.user.dto.AdminUserDto;
import com.travelassistant.user.dto.AdminUserStatusRequestDto;
import com.travelassistant.user.dto.SavedTravelPlanDto;
import com.travelassistant.user.service.UserAdminService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class UserAdminController {
    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public List<AdminUserDto> listUsers() {
        return userAdminService.listUsers();
    }

    @GetMapping("/{id}")
    public AdminUserDto getUser(@PathVariable Long id) {
        return userAdminService.getUser(id);
    }

    @GetMapping("/{id}/travel-plans")
    public List<SavedTravelPlanDto> listTravelPlans(@PathVariable Long id) {
        return userAdminService.listTravelPlans(id);
    }

    @PatchMapping("/{id}/status")
    public AdminUserDto updateStatus(@PathVariable Long id, @RequestBody AdminUserStatusRequestDto request) {
        return userAdminService.updateStatus(id, request.isEnabled());
    }
}
