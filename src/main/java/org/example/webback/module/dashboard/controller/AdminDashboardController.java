package org.example.webback.module.dashboard.controller;

import org.example.webback.common.ApiResponse;
import org.example.webback.module.dashboard.dto.CardItem;
import org.example.webback.module.dashboard.dto.TrendItem;
import org.example.webback.module.dashboard.service.AdminDashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {
    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/cards")
    public ApiResponse<List<CardItem>> cards() {
        return new ApiResponse<>(20000, "ok", adminDashboardService.cards());
    }

    @GetMapping("/trends")
    public ApiResponse<List<TrendItem>> trends(@RequestParam(name = "days", defaultValue = "7") Integer days) {
        return new ApiResponse<>(20000, "ok", adminDashboardService.trends(days));
    }
}

