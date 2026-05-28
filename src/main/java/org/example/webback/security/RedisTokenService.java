package org.example.webback.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class RedisTokenService implements TokenService {
    private final StringRedisTemplate redisTemplate;
    private final Duration ttl;

    public RedisTokenService(
            StringRedisTemplate redisTemplate,
            @Value("${admin.auth.token-ttl-seconds:86400}") long ttlSeconds
    ) {
        this.redisTemplate = redisTemplate;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    @Override
    public String issueToken(long adminId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(key(token), String.valueOf(adminId), ttl);
        return token;
    }

    @Override
    public Long resolveAdminId(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String value = redisTemplate.opsForValue().get(key(token));
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public void revoke(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        redisTemplate.delete(key(token));
    }

    private static String key(String token) {
        return "admin:token:" + token;
    }
}

