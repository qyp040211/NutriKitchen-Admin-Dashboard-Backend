package org.example.webback.module.audit.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AuditDetailResponse {
    private String type;
    private String id;
    private String title;
    private String content;
    private String mediaJson;
    private String coverUrl;
    private String summary;
    private Integer cookTime;
    private Long calories;
    private String nutritionJson;
    private String ingredientsJson;
    private String stepsJson;
    private String tagsJson;
    private Long categoryId;
    private String categoryName;
    private Long authorId;
    private String authorNickname;
    private String authorAvatarUrl;
    private Long recipeId;
    private String recipeTitle;
    private String recipeCoverUrl;
    private Integer status;
    private String statusReason;
    private Long likeCount;
    private Long commentCount;
    private Long favoriteCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Map<String, Object> blog;
    private Map<String, Object> recipe;
    private Map<String, Object> author;
    private Map<String, Object> category;
    private List<Map<String, Object>> relatedBlogs;
    private List<ReportItem> reports;

    public static class ReportItem {
        private String id;
        private String reasonType;
        private String description;
        private Integer status;
        private LocalDateTime createdAt;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getReasonType() {
            return reasonType;
        }

        public void setReasonType(String reasonType) {
            this.reasonType = reasonType;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public Integer getStatus() {
            return status;
        }

        public void setStatus(Integer status) {
            this.status = status;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
        }
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getMediaJson() {
        return mediaJson;
    }

    public void setMediaJson(String mediaJson) {
        this.mediaJson = mediaJson;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public Integer getCookTime() {
        return cookTime;
    }

    public void setCookTime(Integer cookTime) {
        this.cookTime = cookTime;
    }

    public Long getCalories() {
        return calories;
    }

    public void setCalories(Long calories) {
        this.calories = calories;
    }

    public String getNutritionJson() {
        return nutritionJson;
    }

    public void setNutritionJson(String nutritionJson) {
        this.nutritionJson = nutritionJson;
    }

    public String getIngredientsJson() {
        return ingredientsJson;
    }

    public void setIngredientsJson(String ingredientsJson) {
        this.ingredientsJson = ingredientsJson;
    }

    public String getStepsJson() {
        return stepsJson;
    }

    public void setStepsJson(String stepsJson) {
        this.stepsJson = stepsJson;
    }

    public String getTagsJson() {
        return tagsJson;
    }

    public void setTagsJson(String tagsJson) {
        this.tagsJson = tagsJson;
    }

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

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public String getAuthorNickname() {
        return authorNickname;
    }

    public void setAuthorNickname(String authorNickname) {
        this.authorNickname = authorNickname;
    }

    public String getAuthorAvatarUrl() {
        return authorAvatarUrl;
    }

    public void setAuthorAvatarUrl(String authorAvatarUrl) {
        this.authorAvatarUrl = authorAvatarUrl;
    }

    public Long getRecipeId() {
        return recipeId;
    }

    public void setRecipeId(Long recipeId) {
        this.recipeId = recipeId;
    }

    public String getRecipeTitle() {
        return recipeTitle;
    }

    public void setRecipeTitle(String recipeTitle) {
        this.recipeTitle = recipeTitle;
    }

    public String getRecipeCoverUrl() {
        return recipeCoverUrl;
    }

    public void setRecipeCoverUrl(String recipeCoverUrl) {
        this.recipeCoverUrl = recipeCoverUrl;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public void setStatusReason(String statusReason) {
        this.statusReason = statusReason;
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount;
    }

    public Long getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Long commentCount) {
        this.commentCount = commentCount;
    }

    public Long getFavoriteCount() {
        return favoriteCount;
    }

    public void setFavoriteCount(Long favoriteCount) {
        this.favoriteCount = favoriteCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Map<String, Object> getBlog() {
        return blog;
    }

    public void setBlog(Map<String, Object> blog) {
        this.blog = blog;
    }

    public Map<String, Object> getRecipe() {
        return recipe;
    }

    public void setRecipe(Map<String, Object> recipe) {
        this.recipe = recipe;
    }

    public Map<String, Object> getAuthor() {
        return author;
    }

    public void setAuthor(Map<String, Object> author) {
        this.author = author;
    }

    public Map<String, Object> getCategory() {
        return category;
    }

    public void setCategory(Map<String, Object> category) {
        this.category = category;
    }

    public List<Map<String, Object>> getRelatedBlogs() {
        return relatedBlogs;
    }

    public void setRelatedBlogs(List<Map<String, Object>> relatedBlogs) {
        this.relatedBlogs = relatedBlogs;
    }

    public List<ReportItem> getReports() {
        return reports;
    }

    public void setReports(List<ReportItem> reports) {
        this.reports = reports;
    }
}
