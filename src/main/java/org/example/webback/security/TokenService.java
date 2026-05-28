package org.example.webback.security;

public interface TokenService {
    String issueToken(long adminId);

    Long resolveAdminId(String token);

    void revoke(String token);
}

