package org.example.webback.module.admin.service;

import org.example.webback.common.BizException;
import org.example.webback.module.admin.dto.AdminLoginRequest;
import org.example.webback.module.admin.dto.AdminLoginResponse;
import org.example.webback.module.admin.dto.AdminRegisterRequest;
import org.example.webback.security.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Service
public class AdminAuthService {
    private final JdbcTemplate jdbcTemplate;
    private final TokenService tokenService;
    private final long expiresIn;

    public AdminAuthService(
            JdbcTemplate jdbcTemplate,
            TokenService tokenService,
            @Value("${admin.auth.token-ttl-seconds:86400}") long expiresIn
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.tokenService = tokenService;
        this.expiresIn = expiresIn;
    }

    @Transactional
    public void register(AdminRegisterRequest request) {
        String username = request.getUsername().trim();
        List<Long> exist = jdbcTemplate.query(
                "select id from t_admin where username=? limit 1",
                (rs, rowNum) -> rs.getLong("id"),
                username
        );
        if (!exist.isEmpty()) {
            throw new BizException(40011, "账号已存在", HttpStatus.BAD_REQUEST);
        }

        String password = request.getPassword().trim();
        String nickname = request.getNickname() == null || request.getNickname().isBlank()
                ? null
                : request.getNickname().trim();

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "insert into t_admin(username,password,nickname,status) values(?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, nickname);
            ps.setInt(4, 1);
            return ps;
        }, keyHolder);
    }

    public AdminLoginResponse login(AdminLoginRequest request) {
        String username = request.getUsername().trim();
        List<AdminRow> rows = jdbcTemplate.query(
                "select id,username,password,nickname,status from t_admin where username=? limit 1",
                (rs, rowNum) -> {
                    AdminRow r = new AdminRow();
                    r.id = rs.getLong("id");
                    r.username = rs.getString("username");
                    r.password = rs.getString("password");
                    r.nickname = rs.getString("nickname");
                    r.status = rs.getInt("status");
                    return r;
                },
                username
        );
        if (rows.isEmpty()) {
            throw new BizException(40101, "账号或密码错误", HttpStatus.UNAUTHORIZED);
        }
        AdminRow admin = rows.get(0);
        if (admin.status == 0) {
            throw new BizException(40301, "账号已禁用", HttpStatus.FORBIDDEN);
        }
        if (admin.password == null || !admin.password.equals(request.getPassword())) {
            throw new BizException(40101, "账号或密码错误", HttpStatus.UNAUTHORIZED);
        }
        String token = tokenService.issueToken(admin.id);
        AdminLoginResponse resp = new AdminLoginResponse();
        resp.setToken(token);
        resp.setTokenType("Bearer");
        resp.setExpiresIn(expiresIn);
        resp.setAdminId(String.valueOf(admin.id));
        resp.setUsername(admin.username);
        resp.setNickname(admin.nickname);
        return resp;
    }

    private static final class AdminRow {
        private long id;
        private String username;
        private String password;
        private String nickname;
        private int status;
    }
}
