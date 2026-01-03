package com.example.myapplication;

public class WelcomeItem {
    private int imageRes;
    private String title;
    private String description;

    public WelcomeItem(int imageRes, String title, String description) {
        this.imageRes = imageRes;
        this.title = title;
        this.description = description;
    }

    // Getter方法
    public int getImageRes() { return imageRes; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
}
