package org.example.webback.module.hotsearch.dto;

public class SyncHotSearchResponse {
    private String redisKey;
    private Long totalKeywords;
    private Long updatedRows;
    private Long candidateNew;

    public String getRedisKey() {
        return redisKey;
    }

    public void setRedisKey(String redisKey) {
        this.redisKey = redisKey;
    }

    public Long getTotalKeywords() {
        return totalKeywords;
    }

    public void setTotalKeywords(Long totalKeywords) {
        this.totalKeywords = totalKeywords;
    }

    public Long getUpdatedRows() {
        return updatedRows;
    }

    public void setUpdatedRows(Long updatedRows) {
        this.updatedRows = updatedRows;
    }

    public Long getCandidateNew() {
        return candidateNew;
    }

    public void setCandidateNew(Long candidateNew) {
        this.candidateNew = candidateNew;
    }
}
