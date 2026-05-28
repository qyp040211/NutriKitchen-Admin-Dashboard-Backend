package org.example.webback.module.hotsearch.dto;

public class HotSearchRecentItem {
    private String keyword;
    private Long count;
    private Long count7d;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }

    public Long getCount7d() {
        return count7d;
    }

    public void setCount7d(Long count7d) {
        this.count7d = count7d;
    }
}
