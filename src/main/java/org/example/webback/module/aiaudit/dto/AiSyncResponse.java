package org.example.webback.module.aiaudit.dto;

public class AiSyncResponse {
    private Integer total;
    private Integer updated;
    private Integer skipped;

    public AiSyncResponse() {
    }

    public AiSyncResponse(Integer total, Integer updated, Integer skipped) {
        this.total = total;
        this.updated = updated;
        this.skipped = skipped;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public Integer getUpdated() {
        return updated;
    }

    public void setUpdated(Integer updated) {
        this.updated = updated;
    }

    public Integer getSkipped() {
        return skipped;
    }

    public void setSkipped(Integer skipped) {
        this.skipped = skipped;
    }
}

