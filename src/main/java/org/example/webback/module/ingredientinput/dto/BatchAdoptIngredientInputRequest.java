package org.example.webback.module.ingredientinput.dto;

import jakarta.validation.Valid;

import java.util.List;

public class BatchAdoptIngredientInputRequest {
    @Valid
    private List<BatchAdoptIngredientInputItem> items;

    public List<BatchAdoptIngredientInputItem> getItems() {
        return items;
    }

    public void setItems(List<BatchAdoptIngredientInputItem> items) {
        this.items = items;
    }
}
