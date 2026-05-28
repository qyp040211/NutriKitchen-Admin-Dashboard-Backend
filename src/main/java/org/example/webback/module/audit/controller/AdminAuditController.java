package org.example.webback.module.audit.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.common.PageResponse;
import org.example.webback.module.audit.dto.AuditDetailResponse;
import org.example.webback.module.audit.dto.AuditListItem;
import org.example.webback.module.audit.dto.NoteRequest;
import org.example.webback.module.audit.service.AdminAuditService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/audits")
public class AdminAuditController {
    private final AdminAuditService adminAuditService;

    public AdminAuditController(AdminAuditService adminAuditService) {
        this.adminAuditService = adminAuditService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AuditListItem>> list(
            @RequestParam(name = "type") String type,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "author", required = false) String author
    ) {
        return ApiResponse.ok(adminAuditService.list(type, status, page, size, title, author));
    }

    @GetMapping("/{type}/{id}")
    public ApiResponse<AuditDetailResponse> detail(@PathVariable("type") String type, @PathVariable("id") long id) {
        return ApiResponse.ok(adminAuditService.detail(type, id));
    }

    @PostMapping("/{type}/{id}/approve")
    public ApiResponse<Void> approve(@PathVariable("type") String type, @PathVariable("id") long id) {
        adminAuditService.approve(type, id);
        return ApiResponse.ok();
    }

    @PostMapping("/{type}/{id}/reject")
    public ApiResponse<Void> reject(@PathVariable("type") String type, @PathVariable("id") long id, @Valid @RequestBody NoteRequest request) {
        adminAuditService.reject(type, id, request.getNote());
        return ApiResponse.ok();
    }

    @PostMapping("/{type}/{id}/hide")
    public ApiResponse<Void> hide(@PathVariable("type") String type, @PathVariable("id") long id, @Valid @RequestBody NoteRequest request) {
        adminAuditService.hide(type, id, request.getNote());
        return ApiResponse.ok();
    }

    @DeleteMapping("/{type}/{id}")
    public ApiResponse<Void> delete(@PathVariable("type") String type, @PathVariable("id") long id) {
        adminAuditService.delete(type, id);
        return ApiResponse.ok();
    }
}

