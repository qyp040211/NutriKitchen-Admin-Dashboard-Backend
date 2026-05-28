package org.example.webback.module.ingredient.dto;

import java.util.List;

public class IngredientStatsResponse {
    private Long total;
    private List<CategoryCount> categoryCounts;
    private List<TopItem> top10;

    public static class CategoryCount {
        private Long categoryId;
        private String categoryName;
        private Long count;

        public Long getCategoryId() {
            return categoryId;
        }

        public void setCategoryId(Long categoryId) {
            this.categoryId = categoryId;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public void setCategoryName(String categoryName) {
            this.categoryName = categoryName;
        }

        public Long getCount() {
            return count;
        }

        public void setCount(Long count) {
            this.count = count;
        }
    }

    public static class TopItem {
        private Long id;
        private String code;
        private String name;
        private Long hitCount;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Long getHitCount() {
            return hitCount;
        }

        public void setHitCount(Long hitCount) {
            this.hitCount = hitCount;
        }
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public List<CategoryCount> getCategoryCounts() {
        return categoryCounts;
    }

    public void setCategoryCounts(List<CategoryCount> categoryCounts) {
        this.categoryCounts = categoryCounts;
    }

    public List<TopItem> getTop10() {
        return top10;
    }

    public void setTop10(List<TopItem> top10) {
        this.top10 = top10;
    }
}

