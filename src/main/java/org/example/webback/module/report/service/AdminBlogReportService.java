package org.example.webback.module.report.service;

import org.example.webback.common.BizException;
import org.example.webback.common.PageResponse;
import org.example.webback.module.report.dto.AdminReportDetailResponse;
import org.example.webback.module.report.dto.AdminReportListItem;
import org.example.webback.module.search.service.BlogEsSyncService;
import org.example.webback.security.AdminContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminBlogReportService {
    private final JdbcTemplate jdbcTemplate;
    private final BlogEsSyncService blogEsSyncService;

    public AdminBlogReportService(JdbcTemplate jdbcTemplate, BlogEsSyncService blogEsSyncService) {
        this.jdbcTemplate = jdbcTemplate;
        this.blogEsSyncService = blogEsSyncService;
    }

    public PageResponse<AdminReportListItem> list(Integer status, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        int offset = safePage * safeSize;

        String where = " where r.target_type='BLOG' ";
        Object[] argsForCount;
        if (status != null) {
            where += " and r.status=? ";
            argsForCount = new Object[]{status};
        } else {
            argsForCount = new Object[]{};
        }

        Long total = jdbcTemplate.queryForObject(
                "select count(*) from t_report r " + where,
                Long.class,
                argsForCount
        );

        Object[] argsForList;
        if (status != null) {
            argsForList = new Object[]{status, safeSize, offset};
        } else {
            argsForList = new Object[]{safeSize, offset};
        }

        List<AdminReportListItem> records = jdbcTemplate.query(
                "select r.id,r.target_id as blogId,b.title as blogTitle,r.reason_type,r.description,r.status,r.created_at," +
                        "r.reporter_id,u.nickname as reporterNickname " +
                        "from t_report r " +
                        "join t_blog b on b.id=r.target_id " +
                        "join t_user u on u.id=r.reporter_id " +
                        where +
                        " order by r.created_at desc limit ? offset ?",
                (rs, rowNum) -> {
                    AdminReportListItem item = new AdminReportListItem();
                    item.setId(String.valueOf(rs.getLong("id")));
                    item.setBlogId(String.valueOf(rs.getLong("blogId")));
                    item.setBlogTitle(rs.getString("blogTitle"));
                    item.setReasonType(rs.getString("reason_type"));
                    item.setDescription(rs.getString("description"));
                    item.setStatus(rs.getInt("status"));
                    item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    AdminReportListItem.Reporter reporter = new AdminReportListItem.Reporter();
                    reporter.setId(String.valueOf(rs.getLong("reporter_id")));
                    reporter.setNickname(rs.getString("reporterNickname"));
                    item.setReporter(reporter);
                    return item;
                },
                argsForList
        );

        return new PageResponse<>(total == null ? 0 : total, safePage, safeSize, records);
    }

    public AdminReportDetailResponse detail(long id) {
        List<AdminReportDetailResponse> rows = jdbcTemplate.query(
                "select r.id,r.target_type,r.target_id as blogId," +
                        "b.title as blogTitle,b.content as blogContent,b.media_json as blogMediaJson," +
                        "coalesce(" +
                        "json_unquote(json_extract(b.media_json,'$[0].url'))," +
                        "json_unquote(json_extract(b.media_json,'$[0]'))" +
                        ") as blogCoverUrl," +
                        "b.author_id as blogAuthorId,au.nickname as blogAuthorNickname,au.avatar_url as blogAuthorAvatarUrl," +
                        "b.status as blogStatus,b.status_reason as blogStatusReason," +
                        "r.reason_type,r.description,r.evidence_json,r.status,r.handle_note,r.created_at,r.handled_at," +
                        "r.reporter_id,u.nickname as reporterNickname " +
                        "from t_report r " +
                        "join t_blog b on b.id=r.target_id " +
                        "join t_user u on u.id=r.reporter_id " +
                        "join t_user au on au.id=b.author_id " +
                        "where r.id=? and r.target_type='BLOG'",
                (rs, rowNum) -> {
                    AdminReportDetailResponse resp = new AdminReportDetailResponse();
                    resp.setId(String.valueOf(rs.getLong("id")));
                    resp.setBlogId(String.valueOf(rs.getLong("blogId")));
                    resp.setBlogTitle(rs.getString("blogTitle"));
                    resp.setBlogContent(rs.getString("blogContent"));
                    resp.setBlogMediaJson(rs.getString("blogMediaJson"));
                    resp.setBlogCoverUrl(rs.getString("blogCoverUrl"));
                    AdminReportDetailResponse.BlogAuthor blogAuthor = new AdminReportDetailResponse.BlogAuthor();
                    blogAuthor.setId(String.valueOf(rs.getLong("blogAuthorId")));
                    blogAuthor.setNickname(rs.getString("blogAuthorNickname"));
                    blogAuthor.setAvatarUrl(rs.getString("blogAuthorAvatarUrl"));
                    resp.setBlogAuthor(blogAuthor);
                    resp.setBlogStatus(rs.getInt("blogStatus"));
                    resp.setBlogStatusReason(rs.getString("blogStatusReason"));
                    resp.setReasonType(rs.getString("reason_type"));
                    resp.setDescription(rs.getString("description"));
                    resp.setEvidenceJson(rs.getString("evidence_json"));
                    resp.setStatus(rs.getInt("status"));
                    resp.setHandleNote(rs.getString("handle_note"));
                    resp.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    if (rs.getTimestamp("handled_at") != null) {
                        resp.setHandledAt(rs.getTimestamp("handled_at").toLocalDateTime());
                    }
                    AdminReportDetailResponse.Reporter reporter = new AdminReportDetailResponse.Reporter();
                    reporter.setId(String.valueOf(rs.getLong("reporter_id")));
                    reporter.setNickname(rs.getString("reporterNickname"));
                    resp.setReporter(reporter);
                    return resp;
                },
                id
        );
        if (rows.isEmpty()) {
            throw new BizException(40401, "举报不存在", HttpStatus.NOT_FOUND);
        }
        return rows.get(0);
    }

    @Transactional
    public void handle(long reportId, int newStatus, String note) {
        if (newStatus != 1 && newStatus != 2) {
            throw new BizException(40003, "status 无效", HttpStatus.BAD_REQUEST);
        }

        Long blogId = jdbcTemplate.queryForObject(
                "select target_id from t_report where id=? and target_type='BLOG'",
                Long.class,
                reportId
        );
        if (blogId == null) {
            throw new BizException(40401, "举报不存在", HttpStatus.NOT_FOUND);
        }

        Long operatorId = AdminContext.getAdminId();
        if (operatorId == null) {
            operatorId = 0L;
        }

        int updated = jdbcTemplate.update(
                "update t_report set status=?, handled_by=?, handled_at=now(3), handle_note=? where id=? and status=0 and target_type='BLOG'",
                newStatus,
                operatorId,
                (note == null || note.isBlank()) ? null : note.trim(),
                reportId
        );
        if (updated == 0) {
            throw new BizException(40010, "操作失败，举报可能已被处理", HttpStatus.BAD_REQUEST);
        }

        if (newStatus == 1) {
            jdbcTemplate.update(
                    "update t_blog set status=3, status_reason='经举报核实违规', updated_at=now(3) where id=?",
                    blogId
            );
            blogEsSyncService.deleteBlog(blogId);
            insertAuditLog(operatorId, "BLOG", blogId, "REPORT_VALID", "经举报核实违规");
            insertAuditLog(operatorId, "REPORT", reportId, "CONFIRM", null);
        } else {
            insertAuditLog(operatorId, "REPORT", reportId, "REJECT", null);
        }
    }

    private void insertAuditLog(long operatorId, String targetType, long targetId, String action, String note) {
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
