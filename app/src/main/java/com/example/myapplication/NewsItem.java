package com.example.myapplication;

public class NewsItem {
    private String title;
    private String summary;
    private String source;
    private String date;
    private int iconTint;
    private String url;

    public NewsItem(String title, String summary, String source, String date, int iconTint, String url) {
        this.title = title;
        this.summary = summary;
        this.source = source;
        this.date = date;
        this.iconTint = iconTint;
        this.url = url;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getSource() {
        return source;
    }

    public String getDate() {
        return date;
    }

    public int getIconTint() {
        return iconTint;
    }

    public String getUrl() {
        return url;
    }
} 