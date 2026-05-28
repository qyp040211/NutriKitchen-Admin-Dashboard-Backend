package org.example.webback.module.ingredient.dto;

import java.util.List;

public class AdminIngredientListResponse {
    private List<AdminIngredientListItem> items;
    private Long total;

    public AdminIngredientListResponse() {
    }

    public AdminIngredientListResponse(List<AdminIngredientListItem> items, Long total) {
        this.items = items;
        this.total = total;
    }

    public List<AdminIngredientListItem> getItems() {
        return items;
    }

    public void setItems(List<AdminIngredientListItem> items) {
        this.items = items;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}

