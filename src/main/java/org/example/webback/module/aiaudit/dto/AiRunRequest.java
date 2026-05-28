package org.example.webback.module.aiaudit.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class AiRunRequest {
    @NotBlank(message = "targetType 不能为空")
    private String targetType;

    @Min(value = 1, message = "limit 最小 1")
    @Max(value = 50, message = "limit 最大 50")
    private Integer limit;

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }
}

