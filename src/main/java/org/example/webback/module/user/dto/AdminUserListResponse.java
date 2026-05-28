package org.example.webback.module.user.dto;

import java.util.List;

public class AdminUserListResponse {
    private List<AdminUserListItem> items;
    private Long total;

    public AdminUserListResponse() {
    }

    public AdminUserListResponse(List<AdminUserListItem> items, Long total) {
        this.items = items;
        this.total = total;
    }

    public List<AdminUserListItem> getItems() {
        return items;
    }

    public void setItems(List<AdminUserListItem> items) {
        this.items = items;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}

