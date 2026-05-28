package org.example.webback.module.aiaudit.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateFinalRequest {
    @NotNull(message = "finalResult 不能为空")
    @Min(value = 1, message = "finalResult 只能为 1 或 2")
    @Max(value = 2, message = "finalResult 只能为 1 或 2")
    private Integer finalResult;

    @Size(max = 255, message = "finalReason 过长")
    private String finalReason;

    public Integer getFinalResult() {
        return finalResult;
    }

    public void setFinalResult(Integer finalResult) {
        this.finalResult = finalResult;
    }

    public String getFinalReason() {
        return finalReason;
    }

    public void setFinalReason(String finalReason) {
        this.finalReason = finalReason;
    }
}

