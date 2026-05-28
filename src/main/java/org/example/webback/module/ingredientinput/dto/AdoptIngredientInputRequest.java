package org.example.webback.module.ingredientinput.dto;

import jakarta.validation.constraints.Size;

public class AdoptIngredientInputRequest {
    private Long ingredientId;

    private Boolean createIngredient;

    @Size(max = 32, message = "name 过长")
    private String name;

    private Long categoryId;

    public Long getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Long ingredientId) {
        this.ingredientId = ingredientId;
    }

    public Boolean getCreateIngredient() {
        return createIngredient;
    }

    public void setCreateIngredient(Boolean createIngredient) {
        this.createIngredient = createIngredient;
    }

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
