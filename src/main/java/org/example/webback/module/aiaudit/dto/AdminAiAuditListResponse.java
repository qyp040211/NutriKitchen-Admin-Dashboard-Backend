package org.example.webback.module.aiaudit.dto;

import java.util.List;

public class AdminAiAuditListResponse {
    private List<AdminAiAuditListItem> items;
    private Long total;

    public AdminAiAuditListResponse() {
    }

    public AdminAiAuditListResponse(List<AdminAiAuditListItem> items, Long total) {
        this.items = items;
        this.total = total;
    }

    public List<AdminAiAuditListItem> getItems() {
        return items;
    }

    public void setItems(List<AdminAiAuditListItem> items) {
        this.items = items;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}

