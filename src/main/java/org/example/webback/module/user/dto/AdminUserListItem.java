package org.example.webback.module.user.dto;

public class AdminUserListItem {
    private Long id;
    private String nickname;
    private String avatarUrl;
    private Integer role;
    private Integer status;
    private String banReason;
    private Integer followerCount;
    private Integer followingCount;
    private Long myRecipeCount;
    private Long myBlogCount;
    private String createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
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

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getBanReason() {
        return banReason;
    }

    public void setBanReason(String banReason) {
        this.banReason = banReason;
    }

    public Integer getFollowerCount() {
        return followerCount;
    }

    public void setFollowerCount(Integer followerCount) {
        this.followerCount = followerCount;
    }

    public Integer getFollowingCount() {
        return followingCount;
    }

    public void setFollowingCount(Integer followingCount) {
        this.followingCount = followingCount;
    }

    public Long getMyRecipeCount() {
        return myRecipeCount;
    }

    public void setMyRecipeCount(Long myRecipeCount) {
        this.myRecipeCount = myRecipeCount;
    }

    public Long getMyBlogCount() {
        return myBlogCount;
    }

    public void setMyBlogCount(Long myBlogCount) {
        this.myBlogCount = myBlogCount;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}

