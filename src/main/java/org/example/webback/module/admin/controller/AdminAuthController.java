package org.example.webback.module.admin.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.module.admin.dto.AdminLoginRequest;
import org.example.webback.module.admin.dto.AdminLoginResponse;
import org.example.webback.module.admin.dto.AdminRegisterRequest;
import org.example.webback.module.admin.service.AdminAuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/v1/auth")
public class AdminAuthController {
    private final AdminAuthService adminAuthService;

    public AdminAuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody AdminRegisterRequest request) {
        adminAuthService.register(request);
        return ApiResponse.ok();
    }

    @PostMapping("/login")
    public ApiResponse<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request) {
        return ApiResponse.ok(adminAuthService.login(request));
    }
}

