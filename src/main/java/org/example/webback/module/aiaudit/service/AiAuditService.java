package org.example.webback.module.aiaudit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.webback.common.BizException;
import org.example.webback.module.aiaudit.dto.AdminAiAuditListItem;
import org.example.webback.module.aiaudit.dto.AdminAiAuditListResponse;
import org.example.webback.module.aiaudit.dto.AiResult;
import org.example.webback.module.aiaudit.dto.AiSyncResponse;
import org.example.webback.module.search.service.BlogEsSyncService;
import org.example.webback.security.AdminContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AiAuditService {
    private final JdbcTemplate jdbcTemplate;
    private final DeepSeekAuditService deepSeekAuditService;
    private final BlogEsSyncService blogEsSyncService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ai.audit.auto-pass-score:70}")
    private int autoPassScore;

    @Value("${ai.audit.batch-limit:20}")
    private int batchLimit;

    @Value("${ai.audit.high-risk-labels:色情,暴力,政治敏感,违法,广告}")
    private String highRiskLabels;

    public AiAuditService(JdbcTemplate jdbcTemplate,
                          DeepSeekAuditService deepSeekAuditService,
                          BlogEsSyncService blogEsSyncService) {
        this.jdbcTemplate = jdbcTemplate;
        this.deepSeekAuditService = deepSeekAuditService;
        this.blogEsSyncService = blogEsSyncService;
    }

    @Transactional
    public int run(String targetType, Integer limit) {
        String type = targetType == null ? null : targetType.trim().toUpperCase();
        if (type == null || type.isBlank()) {
            throw new BizException(40003, "targetType 不能为空", HttpStatus.BAD_REQUEST);
        }
        if (!type.equals("RECIPE") && !type.equals("BLOG") && !type.equals("ALL")) {
            throw new BizException(40003, "targetType 无效", HttpStatus.BAD_REQUEST);
        }

        int safeLimit = limit == null ? batchLimit : Math.max(1, Math.min(limit, 50));
        safeLimit = Math.min(safeLimit, Math.max(1, batchLimit));

        int count = 0;
        if (type.equals("RECIPE") || type.equals("ALL")) {
            count += runRecipe(safeLimit);
        }
        if (type.equals("BLOG") || type.equals("ALL")) {
            count += runBlog(safeLimit);
        }
        return count;
    }

    public AdminAiAuditListResponse list(String targetType, int page, int size) {
        String type = targetType == null ? null : targetType.trim().toUpperCase();
        if (type != null && !type.isBlank() && !type.equals("RECIPE") && !type.equals("BLOG")) {
            throw new BizException(40003, "targetType 无效", HttpStatus.BAD_REQUEST);
        }

        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        int offset = safePage * safeSize;

        String where = " where a.synced=0 ";
        List<Object> args = new ArrayList<>();
        if (type != null && !type.isBlank()) {
            where += " and a.target_type=? ";
            args.add(type);
        }

        Long total = jdbcTemplate.queryForObject("select count(*) from t_ai_audit a " + where, Long.class, args.toArray());

        String sql = "select a.id,a.target_type,a.target_id,a.title_snapshot,a.ai_result,a.ai_score,a.ai_labels,a.ai_reason,a.ai_suggestion," +
                "a.final_result,a.final_reason,a.reviewer_id,a.synced,a.created_at," +
                "case when a.target_type='RECIPE' then (select u.nickname from t_recipe r join t_user u on u.id=r.author_id where r.id=a.target_id limit 1) " +
                "when a.target_type='BLOG' then (select u.nickname from t_blog b join t_user u on u.id=b.author_id where b.id=a.target_id limit 1) " +
                "else null end as author_nickname " +
                "from t_ai_audit a " + where + " order by a.created_at desc limit ? offset ?";

        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add(offset);

        List<AdminAiAuditListItem> items = jdbcTemplate.query(sql, (rs, rowNum) -> {
            AdminAiAuditListItem item = new AdminAiAuditListItem();
            item.setId(rs.getLong("id"));
            item.setTargetType(rs.getString("target_type"));
            item.setTargetId(rs.getLong("target_id"));
            item.setTitle(rs.getString("title_snapshot"));
            item.setAiResult(rs.getInt("ai_result"));
            Object s = rs.getObject("ai_score");
            item.setAiScore(s == null ? null : ((Number) s).intValue());
            item.setAiLabels(rs.getString("ai_labels"));
            item.setAiReason(rs.getString("ai_reason"));
            item.setAiSuggestion(rs.getString("ai_suggestion"));
            Object fr = rs.getObject("final_result");
            item.setFinalResult(fr == null ? null : ((Number) fr).intValue());
            item.setFinalReason(rs.getString("final_reason"));
            Object rid = rs.getObject("reviewer_id");
            item.setReviewerId(rid == null ? null : ((Number) rid).longValue());
            item.setSynced(rs.getInt("synced"));
            item.setAuthorNickname(rs.getString("author_nickname"));
            Timestamp createdAt = rs.getTimestamp("created_at");
            item.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
            return item;
        }, listArgs.toArray());

        return new AdminAiAuditListResponse(items, total == null ? 0 : total);
    }

    @Transactional
    public void updateFinal(long auditId, int finalResult, String finalReason) {
        Long adminId = AdminContext.getAdminId();
        if (adminId == null) {
            throw new BizException(40100, "未登录", HttpStatus.UNAUTHORIZED);
        }
        String reason = finalReason == null ? null : truncate(finalReason.trim(), 255);
        int updated = jdbcTemplate.update(
                "update t_ai_audit set final_result=?, final_reason=?, reviewer_id=?, updated_at=now(3) where id=? and synced=0",
                finalResult,
                reason,
                adminId,
                auditId
        );
        if (updated == 0) {
            Long cnt = jdbcTemplate.queryForObject("select count(*) from t_ai_audit where id=?", Long.class, auditId);
            if (cnt == null || cnt == 0) {
                throw new BizException(40401, "记录不存在", HttpStatus.NOT_FOUND);
            }
            throw new BizException(40010, "记录已同步或不可修改", HttpStatus.BAD_REQUEST);
        }
    }

    @Transactional
    public AiSyncResponse sync(List<Long> auditIds) {
        List<Object> args = new ArrayList<>();
        String where = " where synced=0 and final_result is not null ";
        if (auditIds != null && !auditIds.isEmpty()) {
            where += " and id in (" + placeholders(auditIds.size()) + ") ";
            args.addAll(auditIds);
        }

        List<SyncRow> rows = jdbcTemplate.query(
                "select id,target_type,target_id,final_result,final_reason from t_ai_audit " + where + " order by created_at asc",
                (rs, rowNum) -> {
                    SyncRow r = new SyncRow();
                    r.id = rs.getLong("id");
                    r.targetType = rs.getString("target_type");
                    r.targetId = rs.getLong("target_id");
                    r.finalResult = rs.getInt("final_result");
                    r.finalReason = rs.getString("final_reason");
                    return r;
                },
                args.toArray()
        );

        int total = rows.size();
        int updated = 0;
        int skipped = 0;

        for (SyncRow r : rows) {
            int affect = 0;
            if ("RECIPE".equalsIgnoreCase(r.targetType)) {
                affect = jdbcTemplate.update(
                        "update t_recipe set status=?, status_reason=?, updated_at=now(3) where id=? and status=0",
                        r.finalResult,
                        r.finalReason,
                        r.targetId
                );
            } else if ("BLOG".equalsIgnoreCase(r.targetType)) {
                affect = jdbcTemplate.update(
                        "update t_blog set status=?, status_reason=?, updated_at=now(3) where id=? and status=0",
                        r.finalResult,
                        r.finalReason,
                        r.targetId
                );
            }
            if (affect > 0) {
                updated++;
                if ("BLOG".equalsIgnoreCase(r.targetType) && r.finalResult == 1) {
                    blogEsSyncService.upsertApprovedBlog(r.targetId);
                }
            } else {
                skipped++;
            }
            jdbcTemplate.update("update t_ai_audit set synced=1, updated_at=now(3) where id=? and synced=0", r.id);
        }

        return new AiSyncResponse(total, updated, skipped);
    }

    private int runRecipe(int limit) {
        List<RecipeRow> list = jdbcTemplate.query(
                "select id,author_id,name,summary,ingredients_json,steps_json,tags_json from t_recipe where status=0 order by created_at asc limit ?",
                (rs, rowNum) -> {
                    RecipeRow r = new RecipeRow();
                    r.id = rs.getLong("id");
                    r.authorId = rs.getLong("author_id");
                    r.name = rs.getString("name");
                    r.summary = rs.getString("summary");
                    r.ingredientsJson = rs.getString("ingredients_json");
                    r.stepsJson = rs.getString("steps_json");
                    r.tagsJson = rs.getString("tags_json");
                    return r;
                },
                limit
        );

        int count = 0;
        for (RecipeRow r : list) {
            doAudit("RECIPE", r.id, r.name, buildRecipePrompt(r));
            count++;
        }
        return count;
    }

    private int runBlog(int limit) {
        List<BlogRow> list = jdbcTemplate.query(
                "select id,author_id,title,content from t_blog where status=0 order by created_at asc limit ?",
                (rs, rowNum) -> {
                    BlogRow b = new BlogRow();
                    b.id = rs.getLong("id");
                    b.authorId = rs.getLong("author_id");
                    b.title = rs.getString("title");
                    b.content = rs.getString("content");
                    return b;
                },
                limit
        );

        int count = 0;
        for (BlogRow b : list) {
            doAudit("BLOG", b.id, b.title, buildBlogPrompt(b));
            count++;
        }
        return count;
    }

    private void doAudit(String targetType, long targetId, String title, String prompt) {
        jdbcTemplate.update("delete from t_ai_audit where target_type=? and target_id=? and synced=0", targetType, targetId);
        try {
            DeepSeekAuditService.AuditCallResult call = deepSeekAuditService.audit(prompt);
            AiResult result = call.getResult();

            boolean passed = Boolean.TRUE.equals(result.getPass())
                    && result.getScore() != null
                    && result.getScore() >= autoPassScore
                    && !hasHighRisk(result.getLabels());

            Integer aiScore = result.getScore();
            String aiLabels = result.getLabels() == null ? null : objectMapper.writeValueAsString(result.getLabels());
            String aiReason = truncate(result.getReason(), 500);
            String aiSuggestion = truncate(result.getSuggestion(), 500);
            String raw = truncate(call.getRawResponse(), 5000);

            jdbcTemplate.update(
                    "insert into t_ai_audit(target_type,target_id,title_snapshot,ai_result,ai_score,ai_labels,ai_reason,ai_suggestion,raw_response,synced) " +
                            "values(?,?,?,?,?,?,?,?,?,0)",
                    targetType,
                    targetId,
                    truncate(title, 128),
                    passed ? 1 : 2,
                    aiScore,
                    aiLabels,
                    aiReason,
                    aiSuggestion,
                    raw
            );
        } catch (Exception e) {
            String reason = "AI 调用异常: " + (e.getMessage() == null ? "" : e.getMessage());
            jdbcTemplate.update(
                    "insert into t_ai_audit(target_type,target_id,title_snapshot,ai_result,ai_reason,synced) values(?,?,?,?,?,0)",
                    targetType,
                    targetId,
                    truncate(title, 128),
                    2,
                    truncate(reason, 500)
            );
        }
    }

    private boolean hasHighRisk(List<String> labels) {
        if (labels == null || labels.isEmpty()) {
            return false;
        }
        Set<String> risk = parseHighRiskLabels();
        for (String label : labels) {
            if (label == null) {
                continue;
            }
            String v = label.trim();
            if (!v.isBlank() && risk.contains(v)) {
                return true;
            }
        }
        return false;
    }

    private Set<String> parseHighRiskLabels() {
        Set<String> set = new HashSet<>();
        if (highRiskLabels == null) {
            return set;
        }
        String[] parts = highRiskLabels.split(",");
        for (String p : parts) {
            if (p == null) {
                continue;
            }
            String v = p.trim();
            if (!v.isBlank()) {
                set.add(v);
            }
        }
        return set;
    }

    private String buildRecipePrompt(RecipeRow r) {
        return String.format("""
                    你是一名内容审核专家，请对用户提交的食谱进行审核，直接判定"通过"或"驳回"。

                    【审核内容】
                    标题：%s
                    简介：%s
                    食材：%s
                    步骤：%s
                    标签：%s

                    【驳回标准】（满足任一即驳回）
                    1. 违法违规、色情暴力、政治敏感
                    2. 广告导流、联系方式、站外引流
                    3. 食材与步骤严重矛盾
                    4. 内容过于简单/灌水（步骤少于2步或每步少于5字）

                    【输出格式】
                    严格按以下JSON输出：
                    注意：labels 字段只填写发现的风险标签（如"广告"、"色情"、"暴力"、"低质"等），
                    没有发现风险时必须填 []，绝对不能把用户的内容标签填进去。
                    {"pass":true/false,"score":0-100,"labels":["标签1"],"reason":"具体原因","suggestion":"修改建议"}
                    """,
                safe(r.name),
                safe(r.summary),
                safe(r.ingredientsJson),
                safe(r.stepsJson),
                safe(r.tagsJson));
    }

    private String buildBlogPrompt(BlogRow b) {
        return String.format("""
                你是一名内容审核专家，请对用户提交的博客进行审核，直接判定"通过"或"驳回"。

                【审核内容】
                标题：%s
                正文：%s

                【驳回标准】（满足任一即驳回）
                1. 违法违规、色情暴力、政治敏感
                2. 广告导流、虚假营销
                3. 标题党、正文与标题严重不符
                4. 低质灌水（正文少于30字且无实质意义）
                5. 恶意攻击、引战、歧视

                【输出格式】
                严格按以下JSON输出：
                {"pass":true/false,"score":0-100,"labels":["标签1"],"reason":"具体原因","suggestion":"修改建议"}
                """,
                safe(b.title),
                safe(b.content)
        );
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    private String truncate(String v, int maxLen) {
        if (v == null) {
            return null;
        }
        if (v.length() <= maxLen) {
            return v;
        }
        return v.substring(0, maxLen);
    }

    private String placeholders(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("?");
        }
        return sb.toString();
    }

    private static class RecipeRow {
        private long id;
        private long authorId;
        private String name;
        private String summary;
        private String ingredientsJson;
        private String stepsJson;
        private String tagsJson;
    }

    private static class BlogRow {
        private long id;
        private long authorId;
        private String title;
        private String content;
    }

    private static class SyncRow {
        private long id;
        private String targetType;
        private long targetId;
        private int finalResult;
        private String finalReason;
    }
}
