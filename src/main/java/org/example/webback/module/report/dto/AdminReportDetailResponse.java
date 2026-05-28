package org.example.webback.module.report.dto;

import java.time.LocalDateTime;

public class AdminReportDetailResponse {
    private String id;
    private String blogId;
    private String blogTitle;
    private String blogContent;
    private String blogMediaJson;
    private String blogCoverUrl;
    private BlogAuthor blogAuthor;
    private Integer blogStatus;
    private String blogStatusReason;
    private String reasonType;
    private String description;
    private String evidenceJson;
    private Integer status;
    private String handleNote;
    private LocalDateTime createdAt;
    private LocalDateTime handledAt;
    private Reporter reporter;

    public static class BlogAuthor {
        private String id;
        private String nickname;
        private String avatarUrl;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getNickname() {
            return nickname;
        }

        public void setNickname(String nickname) {
            this.nickname = nickname;
        }

        public String getAvatarUrl() {
            return avatarUrl;
        }

        public void setAvatarUrl(String avatarUrl) {
            this.avatarUrl = avatarUrl;
        }
    }

    public static class Reporter {
        private String id;
        private String nickname;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getNickname() {
            return nickname;
        }

        public void setNickname(String nickname) {
            this.nickname = nickname;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBlogId() {
        return blogId;
    }

    public void setBlogId(String blogId) {
        this.blogId = blogId;
    }

    public String getBlogTitle() {
        return blogTitle;
    }

    public void setBlogTitle(String blogTitle) {
        this.blogTitle = blogTitle;
    }

    public String getBlogContent() {
        return blogContent;
    }

    public void setBlogContent(String blogContent) {
        this.blogContent = blogContent;
    }

    public String getBlogMediaJson() {
        return blogMediaJson;
    }

    public void setBlogMediaJson(String blogMediaJson) {
        this.blogMediaJson = blogMediaJson;
    }

    public String getBlogCoverUrl() {
        return blogCoverUrl;
    }

    public void setBlogCoverUrl(String blogCoverUrl) {
        this.blogCoverUrl = blogCoverUrl;
    }

    public BlogAuthor getBlogAuthor() {
        return blogAuthor;
    }

    public void setBlogAuthor(BlogAuthor blogAuthor) {
        this.blogAuthor = blogAuthor;
    }

    public Integer getBlogStatus() {
        return blogStatus;
    }

    public void setBlogStatus(Integer blogStatus) {
        this.blogStatus = blogStatus;
    }

    public String getBlogStatusReason() {
        return blogStatusReason;
    }

    public void setBlogStatusReason(String blogStatusReason) {
        this.blogStatusReason = blogStatusReason;
    }

    public String getReasonType() {
        return reasonType;
    }

    public void setReasonType(String reasonType) {
        this.reasonType = reasonType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEvidenceJson() {
        return evidenceJson;
    }

    public void setEvidenceJson(String evidenceJson) {
        this.evidenceJson = evidenceJson;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getHandleNote() {
        return handleNote;
    }

    public void setHandleNote(String handleNote) {
        this.handleNote = handleNote;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getHandledAt() {
        return handledAt;
    }

    public void setHandledAt(LocalDateTime handledAt) {
        this.handledAt = handledAt;
    }

    public Reporter getReporter() {
        return reporter;
    }

    public void setReporter(Reporter reporter) {
        this.reporter = reporter;
    }
}
