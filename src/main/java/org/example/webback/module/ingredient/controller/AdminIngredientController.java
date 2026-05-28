package org.example.webback.module.ingredient.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.module.ingredient.dto.*;
import org.example.webback.module.ingredient.service.AdminIngredientService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/ingredients")
public class AdminIngredientController {
    private final AdminIngredientService adminIngredientService;

    public AdminIngredientController(AdminIngredientService adminIngredientService) {
        this.adminIngredientService = adminIngredientService;
    }

    @GetMapping
    public ApiResponse<AdminIngredientListResponse> list(
            @RequestParam(name = "page", defaultValue = "0") Integer page,
            @RequestParam(name = "size", defaultValue = "10") Integer size,
            @RequestParam(name = "categoryId", required = false) Long categoryId,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "keyword", required = false) String keyword
    ) {
        return ApiResponse.ok(adminIngredientService.list(page, size, categoryId, status, keyword));
    }

    @PostMapping
    public ApiResponse<AdminIngredientListItem> create(@Valid @RequestBody CreateIngredientRequest request) {
        return ApiResponse.ok(adminIngredientService.create(request.getName(), request.getCategoryId()));
    }

    @PutMapping("/{id}")
    public ApiResponse<AdminIngredientListItem> update(@PathVariable("id") long id, @Valid @RequestBody UpdateIngredientRequest request) {
        return ApiResponse.ok(adminIngredientService.update(id, request.getName(), request.getCategoryId()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") long id) {
        adminIngredientService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/toggle")
    public ApiResponse<AdminIngredientListItem> toggle(@PathVariable("id") long id) {
        return ApiResponse.ok(adminIngredientService.toggle(id));
    }

    @GetMapping("/stats")
    public ApiResponse<IngredientStatsResponse> stats() {
        return ApiResponse.ok(adminIngredientService.stats());
    }
}

