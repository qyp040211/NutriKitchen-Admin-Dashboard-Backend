package org.example.webback.security;

public class AdminSession {
    private final Long adminId;
    private final String token;

    public AdminSession(Long adminId, String token) {
        this.adminId = adminId;
        this.token = token;
    }

    public Long getAdminId() {
        return adminId;
    }

    public String getToken() {
        return token;
    }
}

