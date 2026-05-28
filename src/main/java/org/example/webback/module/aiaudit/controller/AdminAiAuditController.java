package org.example.webback.module.aiaudit.controller;

import jakarta.validation.Valid;
import org.example.webback.common.ApiResponse;
import org.example.webback.module.aiaudit.dto.AdminAiAuditListResponse;
import org.example.webback.module.aiaudit.dto.AiRunRequest;
import org.example.webback.module.aiaudit.dto.AiRunResponse;
import org.example.webback.module.aiaudit.dto.AiSyncResponse;
import org.example.webback.module.aiaudit.dto.BatchSyncRequest;
import org.example.webback.module.aiaudit.dto.UpdateFinalRequest;
import org.example.webback.module.aiaudit.service.AiAuditService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/ai-audit")
public class AdminAiAuditController {
    private final AiAuditService aiAuditService;

    public AdminAiAuditController(AiAuditService aiAuditService) {
        this.aiAuditService = aiAuditService;
    }

    @PostMapping("/run")
    public ApiResponse<AiRunResponse> run(@Valid @RequestBody AiRunRequest request) {
        int processed = aiAuditService.run(request.getTargetType(), request.getLimit());
        return ApiResponse.ok(new AiRunResponse(processed));
    }

    @GetMapping("/results")
    public ApiResponse<AdminAiAuditListResponse> results(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "targetType", required = false) String targetType
    ) {
        return ApiResponse.ok(aiAuditService.list(targetType, page, size));
    }

    @PutMapping("/{auditId}/final")
    public ApiResponse<Void> updateFinal(@PathVariable("auditId") long auditId, @Valid @RequestBody UpdateFinalRequest request) {
        aiAuditService.updateFinal(auditId, request.getFinalResult(), request.getFinalReason());
        return ApiResponse.ok();
    }

    @PostMapping("/sync")
    public ApiResponse<AiSyncResponse> sync(@RequestBody(required = false) BatchSyncRequest request) {
        AiSyncResponse resp = aiAuditService.sync(request == null ? null : request.getAuditIds());
        return ApiResponse.ok(resp);
    }
}

