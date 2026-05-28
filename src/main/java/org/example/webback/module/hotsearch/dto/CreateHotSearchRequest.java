package org.example.webback.module.hotsearch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateHotSearchRequest {
    @NotBlank(message = "keyword 不能为空")
    @Size(max = 64, message = "keyword 过长")
    private String keyword;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }
}

