package org.example.webback.module.hotsearch.dto;

import java.time.LocalDateTime;

public class AdminHotSearchCandidateItem {
    private Long id;
    private String keyword;
    private Long hitCount;
    private String suggestedTarget;
    private Integer similarity;
    private Integer status;
    private String mergedTo;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getHitCount() {
        return hitCount;
    }

    public void setHitCount(Long hitCount) {
        this.hitCount = hitCount;
    }

    public String getSuggestedTarget() {
        return suggestedTarget;
    }

    public void setSuggestedTarget(String suggestedTarget) {
        this.suggestedTarget = suggestedTarget;
    }

    public Integer getSimilarity() {
        return similarity;
    }

    public void setSimilarity(Integer similarity) {
        this.similarity = similarity;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getMergedTo() {
        return mergedTo;
    }

    public void setMergedTo(String mergedTo) {
        this.mergedTo = mergedTo;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

