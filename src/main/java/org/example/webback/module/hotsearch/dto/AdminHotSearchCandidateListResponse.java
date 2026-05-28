package org.example.webback.module.hotsearch.dto;

import java.util.List;

public class AdminHotSearchCandidateListResponse {
    private List<AdminHotSearchCandidateItem> items;
    private Long total;

    public AdminHotSearchCandidateListResponse() {
    }

    public AdminHotSearchCandidateListResponse(List<AdminHotSearchCandidateItem> items, Long total) {
        this.items = items;
        this.total = total;
    }

    public List<AdminHotSearchCandidateItem> getItems() {
        return items;
    }

    public void setItems(List<AdminHotSearchCandidateItem> items) {
        this.items = items;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}

