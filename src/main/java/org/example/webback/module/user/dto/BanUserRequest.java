package org.example.webback.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class BanUserRequest {
    @NotBlank(message = "reason 不能为空")
    @Size(max = 255, message = "reason 过长")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

