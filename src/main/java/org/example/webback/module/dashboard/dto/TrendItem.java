package org.example.webback.module.dashboard.dto;

import java.util.List;

public class TrendItem {
    private String key;
    private String title;
    private List<TrendPoint> data;

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<TrendPoint> getData() {
        return data;
    }

    public void setData(List<TrendPoint> data) {
        this.data = data;
    }
}

