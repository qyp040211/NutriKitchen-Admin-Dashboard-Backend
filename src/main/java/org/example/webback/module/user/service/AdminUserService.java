package org.example.webback.module.user.service;

import org.example.webback.common.BizException;
import org.example.webback.module.user.dto.AdminUserListItem;
import org.example.webback.module.user.dto.AdminUserListResponse;
import org.example.webback.module.user.dto.AdminUserStatusResponse;
import org.example.webback.security.AdminContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminUserService {
    private final JdbcTemplate jdbcTemplate;

    public AdminUserService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminUserListResponse list(String keyword, Integer status, int page, int size) {
        if (status != null && status != 0 && status != 1) {
            throw new BizException(40003, "status 无效", HttpStatus.BAD_REQUEST);
        }

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        int offset = safePage * safeSize;

        StringBuilder where = new StringBuilder(" where 1=1 ");
        List<Object> args = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            where.append(" and u.nickname like ? ");
            args.add("%" + keyword.trim() + "%");
        }
        if (status != null) {
            where.append(" and u.status=? ");
            args.add(status);
        }

        Long total = jdbcTemplate.queryForObject(
                "select count(*) from t_user u " + where,
                Long.class,
                args.toArray()
        );

        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add(offset);

        List<AdminUserListItem> items = jdbcTemplate.query(
                "select u.id,u.nickname,u.avatar_url as avatarUrl,u.role,u.status,u.ban_reason as banReason," +
                        "u.follower_count,u.following_count," +
                        "(select count(*) from t_recipe r where r.author_id=u.id) as myRecipeCount," +
                        "(select count(*) from t_blog b where b.author_id=u.id) as myBlogCount," +
                        "date_format(u.created_at, '%Y-%m-%d %H:%i:%s') as createdAt " +
                        "from t_user u " +
                        where +
                        " order by u.created_at desc limit ? offset ?",
                (rs, rowNum) -> {
                    AdminUserListItem item = new AdminUserListItem();
                    item.setId(rs.getLong("id"));
                    item.setNickname(rs.getString("nickname"));
                    item.setAvatarUrl(rs.getString("avatarUrl"));
                    item.setRole(rs.getInt("role"));
                    item.setStatus(rs.getInt("status"));
                    item.setBanReason(rs.getString("banReason"));
                    item.setFollowerCount(rs.getInt("follower_count"));
                    item.setFollowingCount(rs.getInt("following_count"));
                    item.setMyRecipeCount(rs.getLong("myRecipeCount"));
                    item.setMyBlogCount(rs.getLong("myBlogCount"));
                    item.setCreatedAt(rs.getString("createdAt"));
                    return item;
                },
                listArgs.toArray()
        );

        return new AdminUserListResponse(items, total == null ? 0 : total);
    }

    @Transactional
    public AdminUserStatusResponse ban(long userId, String reason) {
        String safeReason = reason == null ? null : reason.trim();
        if (safeReason == null || safeReason.isBlank()) {
            throw new BizException(40001, "reason 不能为空", HttpStatus.BAD_REQUEST);
        }

        Integer currentStatus = findUserStatus(userId);
        if (currentStatus == null) {
            throw new BizException(40402, "用户不存在", HttpStatus.NOT_FOUND);
        }
        if (currentStatus != 1) {
            throw new BizException(40020, "用户当前不是正常状态", HttpStatus.BAD_REQUEST);
        }

        int updated = jdbcTemplate.update(
                "update t_user set status=0, ban_reason=?, updated_at=now(3) where id=? and status=1",
                safeReason,
                userId
        );
        if (updated == 0) {
            throw new BizException(40010, "操作失败，用户状态可能已变化", HttpStatus.BAD_REQUEST);
        }

        insertAuditLog("USER", userId, "BAN", safeReason);
        return new AdminUserStatusResponse(userId, 0, safeReason);
    }

    @Transactional
    public AdminUserStatusResponse unban(long userId) {
        Integer currentStatus = findUserStatus(userId);
        if (currentStatus == null) {
            throw new BizException(40402, "用户不存在", HttpStatus.NOT_FOUND);
        }
        if (currentStatus != 0) {
            throw new BizException(40021, "用户当前不是封禁状态", HttpStatus.BAD_REQUEST);
        }

        int updated = jdbcTemplate.update(
                "update t_user set status=1, ban_reason=null, updated_at=now(3) where id=? and status=0",
                userId
        );
        if (updated == 0) {
            throw new BizException(40010, "操作失败，用户状态可能已变化", HttpStatus.BAD_REQUEST);
        }

        insertAuditLog("USER", userId, "UNBAN", null);
        return new AdminUserStatusResponse(userId, 1, null);
    }

    private Integer findUserStatus(long userId) {
        List<Integer> rows = jdbcTemplate.query(
                "select status from t_user where id=?",
                (rs, rowNum) -> rs.getInt("status"),
                userId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void insertAuditLog(String targetType, long targetId, String action, String note) {
        Long operatorId = AdminContext.getAdminId();
        if (operatorId == null) {
            operatorId = 0L;
        }
        jdbcTemplate.update(
                "insert into t_audit_log(target_type,target_id,action,operator_id,note,created_at) values(?,?,?,?,?,now(3))",
                targetType,
                targetId,
                action,
                operatorId,
                note
        );
    }
}

