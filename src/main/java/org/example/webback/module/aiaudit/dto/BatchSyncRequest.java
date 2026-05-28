package org.example.webback.module.aiaudit.dto;

import java.util.List;

public class BatchSyncRequest {
    private List<Long> auditIds;

    public List<Long> getAuditIds() {
        return auditIds;
    }

    public void setAuditIds(List<Long> auditIds) {
        this.auditIds = auditIds;
    }
}

