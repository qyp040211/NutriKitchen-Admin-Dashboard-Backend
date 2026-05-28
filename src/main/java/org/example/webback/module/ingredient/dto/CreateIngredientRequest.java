package org.example.webback.module.ingredient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateIngredientRequest {
    @NotBlank(message = "name 不能为空")
    @Size(max = 32, message = "name 过长")
    private String name;

    @NotNull(message = "categoryId 不能为空")
    private Long categoryId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }
}

