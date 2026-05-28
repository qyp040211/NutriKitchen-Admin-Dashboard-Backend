package org.example.webback.module.user.dto;

public class AdminUserStatusResponse {
    private Long id;
    private Integer status;
    private String banReason;

    public AdminUserStatusResponse() {
    }

    public AdminUserStatusResponse(Long id, Integer status, String banReason) {
        this.id = id;
        this.status = status;
        this.banReason = banReason;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getBanReason() {
        return banReason;
    }

    public void setBanReason(String banReason) {
        this.banReason = banReason;
    }
}

