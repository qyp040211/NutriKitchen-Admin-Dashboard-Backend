package org.example.webback.module.ingredientinput.dto;

import java.util.List;

public class BatchIgnoreIngredientInputRequest {
    private List<Long> ids;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }
}

