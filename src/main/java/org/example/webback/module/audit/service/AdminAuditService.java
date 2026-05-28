package org.example.webback.module.audit.service;

import org.example.webback.common.BizException;
import org.example.webback.common.PageResponse;
import org.example.webback.module.audit.dto.AuditDetailResponse;
import org.example.webback.module.audit.dto.AuditListItem;
import org.example.webback.module.search.service.BlogEsSyncService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class AdminAuditService {
    private final JdbcTemplate jdbcTemplate;
    private final BlogEsSyncService blogEsSyncService;

    public AdminAuditService(JdbcTemplate jdbcTemplate, BlogEsSyncService blogEsSyncService) {
        this.jdbcTemplate = jdbcTemplate;
        this.blogEsSyncService = blogEsSyncService;
    }

    public PageResponse<AuditListItem> list(String type, String status, int page, int size, String title, String author) {
        AuditType auditType = AuditType.fromApi(type);
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        int offset = safePage * safeSize;

        StatusFilter statusFilter = StatusFilter.parse(status);
        String titleLike = likeValue(title);
        String authorLike = likeValue(author);

        if (auditType == AuditType.BLOG) {
            String where = buildWhere("b.status", statusFilter, "b.title", titleLike, "u.nickname", authorLike);
            Long total = jdbcTemplate.queryForObject(
                    "select count(*) from t_blog b join t_user u on u.id=b.author_id " +
                            "join t_blog_category c on c.id=b.category_id " + where,
                    Long.class,
                    buildArgs(statusFilter, titleLike, authorLike).toArray()
            );
            List<AuditListItem> records = jdbcTemplate.query(
                    "select b.id,b.title," +
                            "coalesce(" +
                            "json_unquote(json_extract(b.media_json,'$[0].url'))," +
                            "json_unquote(json_extract(b.media_json,'$[0]'))" +
                            ") as coverUrl," +
                            "b.status,b.status_reason,b.created_at,u.nickname as authorNickname,c.name as categoryName " +
                            "from t_blog b join t_user u on u.id=b.author_id " +
                            "join t_blog_category c on c.id=b.category_id " +
                            where +
                            " order by b.created_at desc limit ? offset ?",
                    (rs, rowNum) -> {
                        AuditListItem item = new AuditListItem();
                        item.setType("BLOG");
                        item.setId(String.valueOf(rs.getLong("id")));
                        item.setTitle(rs.getString("title"));
                        item.setCoverUrl(rs.getString("coverUrl"));
                        item.setAuthorNickname(rs.getString("authorNickname"));
                        item.setCategoryName(rs.getString("categoryName"));
                        item.setStatus(rs.getInt("status"));
                        item.setStatusReason(rs.getString("status_reason"));
                        item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                        return item;
                    },
                    concatArgs(buildArgs(statusFilter, titleLike, authorLike), safeSize, offset).toArray()
            );
            return new PageResponse<>(total == null ? 0 : total, safePage, safeSize, records);
        }

        String where = buildWhere("r.status", statusFilter, "r.name", titleLike, "u.nickname", authorLike);
        Long total = jdbcTemplate.queryForObject(
                "select count(*) from t_recipe r join t_user u on u.id=r.author_id " +
                        "join t_recipe_category c on c.id=r.category_id " + where,
                Long.class,
                buildArgs(statusFilter, titleLike, authorLike).toArray()
        );
        List<AuditListItem> records = jdbcTemplate.query(
                "select r.id,r.name as title,r.cover_url as coverUrl,r.status,r.status_reason,r.created_at,u.nickname as authorNickname,c.name as categoryName," +
                        "(select b.title from t_blog b where b.recipe_id=r.id order by b.created_at desc limit 1) as blogTitle " +
                        "from t_recipe r join t_user u on u.id=r.author_id " +
                        "join t_recipe_category c on c.id=r.category_id " +
                        where +
                        " order by r.created_at desc limit ? offset ?",
                (rs, rowNum) -> {
                    AuditListItem item = new AuditListItem();
                    item.setType("RECIPE");
                    item.setId(String.valueOf(rs.getLong("id")));
                    item.setTitle(rs.getString("title"));
                    item.setCoverUrl(rs.getString("coverUrl"));
                    item.setAuthorNickname(rs.getString("authorNickname"));
                    item.setCategoryName(rs.getString("categoryName"));
                    item.setBlogTitle(rs.getString("blogTitle"));
                    item.setStatus(rs.getInt("status"));
                    item.setStatusReason(rs.getString("status_reason"));
                    item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    return item;
                },
                concatArgs(buildArgs(statusFilter, titleLike, authorLike), safeSize, offset).toArray()
        );
        return new PageResponse<>(total == null ? 0 : total, safePage, safeSize, records);
    }

    public AuditDetailResponse detail(String type, long id) {
        AuditType auditType = AuditType.fromApi(type);
        if (auditType == AuditType.BLOG) {
            List<AuditDetailResponse> rows = jdbcTemplate.query(
                    "select b.id,b.title,b.content,b.media_json," +
                            "coalesce(" +
                            "json_unquote(json_extract(b.media_json,'$[0].url'))," +
                            "json_unquote(json_extract(b.media_json,'$[0]'))" +
                            ") as coverUrl," +
                            "b.category_id,c.name as categoryName," +
                            "b.author_id,u.nickname as authorNickname,u.avatar_url as authorAvatarUrl," +
                            "b.recipe_id,r.name as recipeTitle,r.cover_url as recipeCoverUrl," +
                            "b.like_count,b.comment_count,b.favorite_count," +
                            "b.status,b.status_reason,b.created_at,b.updated_at " +
                            "from t_blog b " +
                            "join t_user u on u.id=b.author_id " +
                            "join t_blog_category c on c.id=b.category_id " +
                            "join t_recipe r on r.id=b.recipe_id " +
                            "where b.id=?",
                    (rs, rowNum) -> {
                        AuditDetailResponse resp = new AuditDetailResponse();
                        resp.setType("BLOG");
                        resp.setId(String.valueOf(rs.getLong("id")));
                        resp.setTitle(rs.getString("title"));
                        resp.setContent(rs.getString("content"));
                        resp.setMediaJson(rs.getString("media_json"));
                        resp.setCoverUrl(rs.getString("coverUrl"));
                        resp.setCategoryId(rs.getLong("category_id"));
                        resp.setCategoryName(rs.getString("categoryName"));
                        resp.setAuthorId(rs.getLong("author_id"));
                        resp.setAuthorNickname(rs.getString("authorNickname"));
                        resp.setAuthorAvatarUrl(rs.getString("authorAvatarUrl"));
                        resp.setRecipeId(rs.getLong("recipe_id"));
                        resp.setRecipeTitle(rs.getString("recipeTitle"));
                        resp.setRecipeCoverUrl(rs.getString("recipeCoverUrl"));
                        resp.setLikeCount(rs.getLong("like_count"));
                        resp.setCommentCount(rs.getLong("comment_count"));
                        resp.setFavoriteCount(rs.getLong("favorite_count"));
                        resp.setStatus(rs.getInt("status"));
                        resp.setStatusReason(rs.getString("status_reason"));
                        resp.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                        if (rs.getTimestamp("updated_at") != null) {
                            resp.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                        }
                        return resp;
                    },
                    id
            );
            if (rows.isEmpty()) {
                throw new BizException(40401, "内容不存在", HttpStatus.NOT_FOUND);
            }
            AuditDetailResponse resp = rows.get(0);
            resp.setReports(loadReports("BLOG", id));
            resp.setBlog(queryOneAsMap("select * from t_blog where id=?", id));
            resp.setRecipe(queryOneAsMap("select * from t_recipe where id=(select recipe_id from t_blog where id=?)", id));
            resp.setAuthor(queryOneAsMap("select * from t_user where id=(select author_id from t_blog where id=?)", id));
            resp.setCategory(queryOneAsMap("select * from t_blog_category where id=(select category_id from t_blog where id=?)", id));
            return resp;
        }

        List<AuditDetailResponse> rows = jdbcTemplate.query(
                "select r.id,r.name as title,r.summary,r.cover_url,r.cook_time,r.calories,r.nutrition_json," +
                        "r.ingredients_json,r.steps_json,r.tags_json,r.favorite_count," +
                        "r.category_id,c.name as categoryName,r.author_id,u.nickname as authorNickname,u.avatar_url as authorAvatarUrl," +
                        "r.status,r.status_reason,r.created_at,r.updated_at " +
                        "from t_recipe r " +
                        "join t_user u on u.id=r.author_id " +
                        "join t_recipe_category c on c.id=r.category_id " +
                        "where r.id=?",
                (rs, rowNum) -> {
                    AuditDetailResponse resp = new AuditDetailResponse();
                    resp.setType("RECIPE");
                    resp.setId(String.valueOf(rs.getLong("id")));
                    resp.setTitle(rs.getString("title"));
                    resp.setContent(rs.getString("summary"));
                    resp.setMediaJson(rs.getString("cover_url"));
                    resp.setCoverUrl(rs.getString("cover_url"));
                    resp.setSummary(rs.getString("summary"));
                    Number cookTime = (Number) rs.getObject("cook_time");
                    resp.setCookTime(cookTime == null ? null : cookTime.intValue());
                    Number calories = (Number) rs.getObject("calories");
                    resp.setCalories(calories == null ? null : calories.longValue());
                    resp.setNutritionJson(rs.getString("nutrition_json"));
                    resp.setIngredientsJson(rs.getString("ingredients_json"));
                    resp.setStepsJson(rs.getString("steps_json"));
                    resp.setTagsJson(rs.getString("tags_json"));
                    resp.setFavoriteCount(rs.getLong("favorite_count"));
                    resp.setCategoryId(rs.getLong("category_id"));
                    resp.setCategoryName(rs.getString("categoryName"));
                    resp.setAuthorId(rs.getLong("author_id"));
                    resp.setAuthorNickname(rs.getString("authorNickname"));
                    resp.setAuthorAvatarUrl(rs.getString("authorAvatarUrl"));
                    resp.setStatus(rs.getInt("status"));
                    resp.setStatusReason(rs.getString("status_reason"));
                    resp.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    if (rs.getTimestamp("updated_at") != null) {
                        resp.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    }
                    return resp;
                },
                id
        );
        if (rows.isEmpty()) {
            throw new BizException(40401, "内容不存在", HttpStatus.NOT_FOUND);
        }
        AuditDetailResponse resp = rows.get(0);
        resp.setReports(loadReports("RECIPE", id));
        resp.setRecipe(queryOneAsMap("select * from t_recipe where id=?", id));
        resp.setAuthor(queryOneAsMap("select * from t_user where id=(select author_id from t_recipe where id=?)", id));
        resp.setCategory(queryOneAsMap("select * from t_recipe_category where id=(select category_id from t_recipe where id=?)", id));
        resp.setRelatedBlogs(queryListAsMap("select * from t_blog where recipe_id=? order by created_at desc", id));
        return resp;
    }

    @Transactional
    public void approve(String type, long id) {
        AuditType auditType = AuditType.fromApi(type);
        int updated = updateStatus(auditType.dbTable(), auditType.dbIdColumn(), id, 0, 1, null);
        if (updated == 0) {
            throw new BizException(40010, "操作失败，内容可能已被处理", HttpStatus.BAD_REQUEST);
        }
        if (auditType == AuditType.BLOG) {
            blogEsSyncService.upsertApprovedBlog(id);
        }
        insertAuditLog(auditType.name(), id, "APPROVE", null);
    }

    @Transactional
    public void reject(String type, long id, String note) {
        if (note == null || note.isBlank()) {
            throw new BizException(40003, "note 不能为空", HttpStatus.BAD_REQUEST);
        }
        AuditType auditType = AuditType.fromApi(type);
        int updated = updateStatus(auditType.dbTable(), auditType.dbIdColumn(), id, 0, 2, note.trim());
        if (updated == 0) {
            throw new BizException(40010, "操作失败，内容可能已被处理", HttpStatus.BAD_REQUEST);
        }
        insertAuditLog(auditType.name(), id, "REJECT", note.trim());
    }

    @Transactional
    public void hide(String type, long id, String note) {
        if (note == null || note.isBlank()) {
            throw new BizException(40003, "note 不能为空", HttpStatus.BAD_REQUEST);
        }
        AuditType auditType = AuditType.fromApi(type);
        int updated = updateStatus(auditType.dbTable(), auditType.dbIdColumn(), id, 1, 3, note.trim());
        if (updated == 0) {
            throw new BizException(40010, "操作失败，内容可能已被处理", HttpStatus.BAD_REQUEST);
        }
        if (auditType == AuditType.BLOG) {
            blogEsSyncService.deleteBlog(id);
        }
        insertAuditLog(auditType.name(), id, "HIDE", note.trim());
    }

    @Transactional
    public void delete(String type, long id) {
        AuditType auditType = AuditType.fromApi(type);
        if (auditType == AuditType.RECIPE) {
            Long cnt = jdbcTemplate.queryForObject("select count(*) from t_blog where recipe_id=?", Long.class, id);
            if (cnt != null && cnt > 0) {
                throw new BizException(40020, "该食谱已关联 " + cnt + " 个 Blog，请先解除关联", HttpStatus.BAD_REQUEST);
            }
        }
        int deleted = jdbcTemplate.update("delete from " + auditType.dbTable() + " where " + auditType.dbIdColumn() + "=?", id);
        if (deleted == 0) {
            throw new BizException(40401, "内容不存在", HttpStatus.NOT_FOUND);
        }
        if (auditType == AuditType.BLOG) {
            blogEsSyncService.deleteBlog(id);
        }
        insertAuditLog(auditType.name(), id, "DELETE", null);
    }

    private List<AuditDetailResponse.ReportItem> loadReports(String targetType, long targetId) {
        return jdbcTemplate.query(
                "select id,reason_type,description,status,created_at from t_report where target_type=? and target_id=? order by created_at desc",
                (rs, rowNum) -> {
                    AuditDetailResponse.ReportItem item = new AuditDetailResponse.ReportItem();
                    item.setId(String.valueOf(rs.getLong("id")));
                    item.setReasonType(rs.getString("reason_type"));
                    item.setDescription(rs.getString("description"));
                    item.setStatus(rs.getInt("status"));
                    item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    return item;
                },
                targetType,
                targetId
        );
    }

    private int updateStatus(String table, String idColumn, long id, int expectedStatus, int newStatus, String reason) {
        return jdbcTemplate.update(
                "update " + table + " set status=?, status_reason=?, updated_at=now(3) where " + idColumn + "=? and status=?",
                newStatus,
                reason,
                id,
                expectedStatus
        );
    }

    private void insertAuditLog(String targetType, long targetId, String action, String note) {
        jdbcTemplate.update(
                "insert into t_audit_log(target_type,target_id,action,operator_id,note,created_at) values(?,?,?,?,?,now(3))",
                targetType,
                targetId,
                action,
                0,
                note
        );
    }

    private Map<String, Object> queryOneAsMap(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbcTemplate.query(sql, this::rowToMap, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private List<Map<String, Object>> queryListAsMap(String sql, Object... args) {
        return jdbcTemplate.query(sql, this::rowToMap, args);
    }

    private Map<String, Object> rowToMap(ResultSet rs, int rowNum) throws java.sql.SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int cols = md.getColumnCount();
        Map<String, Object> m = new LinkedHashMap<>(cols);
        for (int i = 1; i <= cols; i++) {
            String key = md.getColumnLabel(i);
            Object v = rs.getObject(i);
            if (v instanceof Timestamp ts) {
                v = ts.toLocalDateTime();
            }
            m.put(key, v);
        }
        return m;
    }

    private static String likeValue(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        if (v.isBlank()) {
            return null;
        }
        return "%" + v + "%";
    }

    private static String buildWhere(String statusColumn, StatusFilter statusFilter, String titleColumn, String titleLike, String authorColumn, String authorLike) {
        List<String> parts = new ArrayList<>();
        if (statusFilter != null) {
            if (statusFilter.offline) {
                parts.add(statusColumn + " in (2,3)");
            } else {
                parts.add(statusColumn + " = ?");
            }
        }
        if (titleLike != null) {
            parts.add(titleColumn + " like ?");
        }
        if (authorLike != null) {
            parts.add(authorColumn + " like ?");
        }
        if (parts.isEmpty()) {
            return "";
        }
        return " where " + String.join(" and ", parts) + " ";
    }

    private static List<Object> buildArgs(StatusFilter statusFilter, String titleLike, String authorLike) {
        List<Object> args = new ArrayList<>();
        if (statusFilter != null && !statusFilter.offline) {
            args.add(statusFilter.eqValue);
        }
        if (titleLike != null) {
            args.add(titleLike);
        }
        if (authorLike != null) {
            args.add(authorLike);
        }
        return args;
    }

    private static List<Object> concatArgs(List<Object> base, Object... tail) {
        List<Object> args = new ArrayList<>(base.size() + tail.length);
        args.addAll(base);
        for (Object o : tail) {
            args.add(o);
        }
        return args;
    }

    private static final class StatusFilter {
        private final boolean offline;
        private final Integer eqValue;

        private StatusFilter(boolean offline, Integer eqValue) {
            this.offline = offline;
            this.eqValue = eqValue;
        }

        static StatusFilter parse(String status) {
            if (status == null || status.isBlank()) {
                return null;
            }
            String v = status.trim();
            if (Objects.equals(v, "2") || Objects.equals(v, "3")) {
                return new StatusFilter(true, null);
            }
            try {
                return new StatusFilter(false, Integer.parseInt(v));
            } catch (NumberFormatException e) {
                throw new BizException(40003, "status 无效", HttpStatus.BAD_REQUEST);
            }
        }
    }

    private enum AuditType {
        BLOG("t_blog", "id"),
        RECIPE("t_recipe", "id"),
        INGREDIENT("t_recipe", "id");

        private final String dbTable;
        private final String dbIdColumn;

        AuditType(String dbTable, String dbIdColumn) {
            this.dbTable = dbTable;
            this.dbIdColumn = dbIdColumn;
        }

        String dbTable() {
            return dbTable;
        }

        String dbIdColumn() {
            return dbIdColumn;
        }

        static AuditType fromApi(String type) {
            if (type == null || type.isBlank()) {
                throw new BizException(40003, "type 不能为空", HttpStatus.BAD_REQUEST);
            }
            String v = type.trim().toUpperCase();
            return switch (v) {
                case "BLOG" -> BLOG;
                case "RECIPE" -> RECIPE;
                case "INGREDIENT" -> INGREDIENT;
                default -> throw new BizException(40003, "type 无效", HttpStatus.BAD_REQUEST);
            };
        }
    }
}
