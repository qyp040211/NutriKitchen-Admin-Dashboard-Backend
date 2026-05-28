package org.example.webback.module.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Refresh;
import org.example.webback.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BlogEsSyncService {
    private final JdbcTemplate jdbcTemplate;
    private final ElasticsearchClient elasticsearchClient;
    private final String blogIndex;

    public BlogEsSyncService(JdbcTemplate jdbcTemplate,
                             ElasticsearchClient elasticsearchClient,
                             @Value("${app.elasticsearch.blog-index:blog}") String blogIndex) {
        this.jdbcTemplate = jdbcTemplate;
        this.elasticsearchClient = elasticsearchClient;
        this.blogIndex = blogIndex;
    }

    public void upsertApprovedBlog(long blogId) {
        BlogRow row = loadBlogRow(blogId);
        if (row.status != 1) {
            return;
        }
        try {
            Map<String, Object> doc = new LinkedHashMap<>();
            doc.put("id", row.id);
            doc.put("title", row.title);
            doc.put("content", row.content);
            doc.put("coverUrl", row.coverUrl);
            doc.put("authorId", row.authorId);
            doc.put("recipeId", row.recipeId);
            doc.put("categoryId", row.categoryId);
            doc.put("status", row.status);
            doc.put("likeCount", row.likeCount);
            doc.put("commentCount", row.commentCount);
            doc.put("favoriteCount", row.favoriteCount);
            doc.put("createdAt", row.createdAt == null ? null : row.createdAt.toString());

            elasticsearchClient.index(i -> i
                    .index(blogIndex)
                    .id(String.valueOf(blogId))
                    .document(doc)
                    .refresh(Refresh.WaitFor)
            );
        } catch (Exception e) {
            throw new BizException(50030, "ES 同步失败: " + safeMsg(e), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public void deleteBlog(long blogId) {
        try {
            elasticsearchClient.delete(d -> d.index(blogIndex).id(String.valueOf(blogId)).refresh(Refresh.WaitFor));
        } catch (Exception e) {
            throw new BizException(50030, "ES 同步失败: " + safeMsg(e), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private BlogRow loadBlogRow(long blogId) {
        List<BlogRow> rows = jdbcTemplate.query(
                "select b.id,b.title,b.content," +
                        "coalesce(" +
                        "json_unquote(json_extract(b.media_json,'$[0].url'))," +
                        "json_unquote(json_extract(b.media_json,'$[0]'))" +
                        ") as coverUrl," +
                        "b.author_id," +
                        "b.recipe_id," +
                        "b.category_id," +
                        "b.like_count,b.comment_count,b.favorite_count," +
                        "b.status,b.created_at " +
                        "from t_blog b " +
                        "where b.id=?",
                (rs, rowNum) -> {
                    BlogRow b = new BlogRow();
                    b.id = rs.getLong("id");
                    b.title = rs.getString("title");
                    b.content = rs.getString("content");
                    b.coverUrl = rs.getString("coverUrl");
                    b.authorId = rs.getLong("author_id");
                    b.recipeId = rs.getLong("recipe_id");
                    Number categoryId = (Number) rs.getObject("category_id");
                    b.categoryId = categoryId == null ? null : categoryId.intValue();
                    Number likeCount = (Number) rs.getObject("like_count");
                    b.likeCount = likeCount == null ? null : likeCount.intValue();
                    Number commentCount = (Number) rs.getObject("comment_count");
                    b.commentCount = commentCount == null ? null : commentCount.intValue();
                    Number favoriteCount = (Number) rs.getObject("favorite_count");
                    b.favoriteCount = favoriteCount == null ? null : favoriteCount.intValue();
                    b.status = rs.getInt("status");
                    Timestamp ts = rs.getTimestamp("created_at");
                    b.createdAt = ts == null ? null : ts.toLocalDateTime();
                    return b;
                },
                blogId
        );
        if (rows.isEmpty()) {
            throw new BizException(40401, "Blog 不存在", HttpStatus.NOT_FOUND);
        }
        return rows.get(0);
    }

    private String safeMsg(Exception e) {
        if (e.getMessage() == null) {
            return "";
        }
        String v = e.getMessage().trim();
        return v.length() > 200 ? v.substring(0, 200) : v;
    }

    private static final class BlogRow {
        long id;
        String title;
        String content;
        String coverUrl;
        long authorId;
        long recipeId;
        Integer categoryId;
        int status;
        Integer likeCount;
        Integer commentCount;
        Integer favoriteCount;
        java.time.LocalDateTime createdAt;
    }
}
