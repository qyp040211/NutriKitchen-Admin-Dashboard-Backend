package org.example.webback.module.hotsearch.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.module.hotsearch.dto.AdminHotSearchItem;
import org.example.webback.module.hotsearch.dto.AdminHotSearchCandidateListResponse;
import org.example.webback.module.hotsearch.dto.CreateHotSearchRequest;
import org.example.webback.module.hotsearch.dto.HotSearchPublishedItem;
import org.example.webback.module.hotsearch.dto.HotSearchRecentItem;
import org.example.webback.module.hotsearch.dto.MergeCandidateRequest;
import org.example.webback.module.hotsearch.dto.SyncHotSearchResponse;
import org.example.webback.module.hotsearch.service.HotSearchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/hot-search")
public class AdminHotSearchController {
    private final HotSearchService hotSearchService;

    public AdminHotSearchController(HotSearchService hotSearchService) {
        this.hotSearchService = hotSearchService;
    }

    @GetMapping("/recent")
    public ApiResponse<List<HotSearchRecentItem>> recent(
            @RequestParam(name = "days", required = false) Integer days,
            @RequestParam(name = "size", required = false) Integer size
    ) {
        return ApiResponse.ok(hotSearchService.recent(days, size));
    }

    @GetMapping("/published")
    public ApiResponse<List<AdminHotSearchItem>> published() {
        return ApiResponse.ok(hotSearchService.publishedAdmin());
    }

    @PostMapping
    public ApiResponse<AdminHotSearchItem> create(@Valid @RequestBody CreateHotSearchRequest request) {
        return ApiResponse.ok(hotSearchService.create(request.getKeyword()));
    }

    @PostMapping("/add")
    public ApiResponse<AdminHotSearchItem> add(@Valid @RequestBody CreateHotSearchRequest request) {
        return ApiResponse.ok(hotSearchService.create(request.getKeyword()));
    }

    @PostMapping("/{id}/add")
    public ApiResponse<AdminHotSearchItem> addCompat(@PathVariable("id") long id, @Valid @RequestBody CreateHotSearchRequest request) {
        return ApiResponse.ok(hotSearchService.create(request.getKeyword()));
    }

    @PutMapping("/{id}/sort")
    public ApiResponse<Void> sort(
            @PathVariable("id") long id,
            @RequestParam(name = "direction") String direction
    ) {
        hotSearchService.sort(id, direction);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/toggle")
    public ApiResponse<Void> toggle(@PathVariable("id") long id) {
        hotSearchService.toggle(id);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") long id) {
        hotSearchService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/publish")
    public ApiResponse<List<HotSearchPublishedItem>> publish() {
        return ApiResponse.ok(hotSearchService.publish());
    }

    @PostMapping("/sync")
    public ApiResponse<SyncHotSearchResponse> sync() {
        return ApiResponse.ok(hotSearchService.syncTodayToMysql());
    }

    @GetMapping("/candidates")
    public ApiResponse<AdminHotSearchCandidateListResponse> candidates(
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        return ApiResponse.ok(hotSearchService.listCandidates(status, page, size));
    }

    @PostMapping("/candidates/{id}/adopt")
    public ApiResponse<Void> adopt(@PathVariable("id") long id) {
        hotSearchService.adoptCandidate(id);
        return ApiResponse.ok();
    }

    @PostMapping("/candidates/{id}/merge")
    public ApiResponse<Void> merge(@PathVariable("id") long id, @Valid @RequestBody MergeCandidateRequest request) {
        hotSearchService.mergeCandidate(id, request.getTargetKeyword());
        return ApiResponse.ok();
    }

    @DeleteMapping("/candidates/{id}")
    public ApiResponse<Void> ignore(@PathVariable("id") long id) {
        hotSearchService.ignoreCandidate(id);
        return ApiResponse.ok();
    }
}
