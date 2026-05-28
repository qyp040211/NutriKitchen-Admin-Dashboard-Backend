package org.example.webback.module.report.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class HandleBlogReportRequest {
    @NotNull(message = "status 不能为空")
    @Min(value = 1, message = "status 无效")
    @Max(value = 2, message = "status 无效")
    private Integer status;
    private String note;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}

