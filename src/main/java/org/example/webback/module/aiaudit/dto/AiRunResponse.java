package org.example.webback.module.aiaudit.dto;

public class AiRunResponse {
    private Integer processed;

    public AiRunResponse() {
    }

    public AiRunResponse(Integer processed) {
        this.processed = processed;
    }

    public Integer getProcessed() {
        return processed;
    }

    public void setProcessed(Integer processed) {
        this.processed = processed;
    }
}

