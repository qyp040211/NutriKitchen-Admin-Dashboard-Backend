package org.example.webback.module.hotsearch.controller;

import org.example.webback.common.ApiResponse;
import org.example.webback.module.hotsearch.dto.HotSearchPublishedItem;
import org.example.webback.module.hotsearch.service.HotSearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/hot-search")
public class HotSearchController {
    private final HotSearchService hotSearchService;

    public HotSearchController(HotSearchService hotSearchService) {
        this.hotSearchService = hotSearchService;
    }

    @GetMapping
    public ApiResponse<List<HotSearchPublishedItem>> list() {
        return ApiResponse.ok(hotSearchService.publishedForUser());
    }
}

