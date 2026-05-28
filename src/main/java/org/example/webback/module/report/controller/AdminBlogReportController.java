package org.example.webback.module.report.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.common.PageResponse;
import org.example.webback.module.report.dto.AdminReportDetailResponse;
import org.example.webback.module.report.dto.AdminReportListItem;
import org.example.webback.module.report.dto.HandleBlogReportRequest;
import org.example.webback.module.report.service.AdminBlogReportService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminBlogReportController {
    private final AdminBlogReportService adminBlogReportService;

    public AdminBlogReportController(AdminBlogReportService adminBlogReportService) {
        this.adminBlogReportService = adminBlogReportService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminReportListItem>> list(
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        return ApiResponse.ok(adminBlogReportService.list(status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminReportDetailResponse> detail(@PathVariable("id") long id) {
        return ApiResponse.ok(adminBlogReportService.detail(id));
    }

    @PutMapping("/{id}/handle")
    public ApiResponse<Void> handle(@PathVariable("id") long id, @Valid @RequestBody HandleBlogReportRequest request) {
        adminBlogReportService.handle(id, request.getStatus(), request.getNote());
        return ApiResponse.ok();
    }
}
