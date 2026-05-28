package org.example.webback.module.hotsearch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class MergeCandidateRequest {
    @NotBlank(message = "targetKeyword 不能为空")
    @Size(max = 64, message = "targetKeyword 过长")
    private String targetKeyword;

    public String getTargetKeyword() {
        return targetKeyword;
    }

    public void setTargetKeyword(String targetKeyword) {
        this.targetKeyword = targetKeyword;
    }
}

