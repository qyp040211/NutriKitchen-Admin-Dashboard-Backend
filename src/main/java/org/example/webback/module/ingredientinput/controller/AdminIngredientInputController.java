package org.example.webback.module.ingredientinput.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.common.PageResponse;
import org.example.webback.module.ingredientinput.dto.AdminIngredientInputDetailResponse;
import org.example.webback.module.ingredientinput.dto.AdminIngredientInputListItem;
import org.example.webback.module.ingredientinput.dto.AdoptIngredientInputRequest;
import org.example.webback.module.ingredientinput.dto.BatchAdoptIngredientInputRequest;
import org.example.webback.module.ingredientinput.dto.BatchIgnoreIngredientInputRequest;
import org.example.webback.module.ingredientinput.service.AdminIngredientInputService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ingredient-inputs")
public class AdminIngredientInputController {
    private final AdminIngredientInputService adminIngredientInputService;

    public AdminIngredientInputController(AdminIngredientInputService adminIngredientInputService) {
        this.adminIngredientInputService = adminIngredientInputService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminIngredientInputListItem>> list(
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sort", required = false) String sort
    ) {
        return ApiResponse.ok(adminIngredientInputService.list(status, keyword, page, size, sort));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminIngredientInputDetailResponse> detail(@PathVariable("id") long id) {
        return ApiResponse.ok(adminIngredientInputService.detail(id));
    }

    @PostMapping("/{id}/ignore")
    public ApiResponse<Void> ignore(@PathVariable("id") long id) {
        adminIngredientInputService.ignore(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/adopt")
    public ApiResponse<Void> adopt(@PathVariable("id") long id, @Valid @RequestBody AdoptIngredientInputRequest request) {
        adminIngredientInputService.adopt(id, request);
        return ApiResponse.ok();
    }

    @PostMapping("/batch-adopt")
    public ApiResponse<Void> batchAdopt(@Valid @RequestBody BatchAdoptIngredientInputRequest request) {
        adminIngredientInputService.batchAdopt(request);
        return ApiResponse.ok();
    }

    @PostMapping("/batch-ignore")
    public ApiResponse<Void> batchIgnore(@RequestBody BatchIgnoreIngredientInputRequest request) {
        adminIngredientInputService.batchIgnore(request);
        return ApiResponse.ok();
    }
}

