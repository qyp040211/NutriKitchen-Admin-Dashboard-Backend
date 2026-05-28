package org.example.webback.module.user.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.module.user.dto.AdminUserListResponse;
import org.example.webback.module.user.dto.AdminUserStatusResponse;
import org.example.webback.module.user.dto.BanUserRequest;
import org.example.webback.module.user.service.AdminUserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ApiResponse<AdminUserListResponse> list(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        return ApiResponse.ok(adminUserService.list(keyword, status, page, size));
    }

    @PostMapping("/{id}/ban")
    public ApiResponse<AdminUserStatusResponse> ban(
            @PathVariable("id") long id,
            @Valid @RequestBody BanUserRequest request
    ) {
        AdminUserStatusResponse data = adminUserService.ban(id, request.getReason());
        return new ApiResponse<>(0, "封禁成功", data);
    }

    @PostMapping("/{id}/unban")
    public ApiResponse<AdminUserStatusResponse> unban(@PathVariable("id") long id) {
        AdminUserStatusResponse data = adminUserService.unban(id);
        return new ApiResponse<>(0, "解禁成功", data);
    }
}

