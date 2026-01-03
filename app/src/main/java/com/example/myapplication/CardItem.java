package com.example.myapplication;

public class CardItem {
    private int id;
    private String title;
    private String content;
    private int imageResId;  // 改为资源ID
    private int likeCount;
    private int commentCount;
    private String publishTime;
    private  String targetUrl;

    public CardItem(int id, String title, String content, int imageResId,
                    int likeCount, int commentCount, String publishTime, String targetUrl) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.imageResId = imageResId;
        this.likeCount = likeCount;
        this.commentCount = commentCount;
        this.publishTime = publishTime;
        this.targetUrl = targetUrl;
    }

    // Getter方法
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public int getImageResId() { return imageResId; }
    public int getLikeCount() { return likeCount; }
    public int getCommentCount() { return commentCount; }
    public String getPublishTime() { return publishTime; }
    public String getTargetUrl() { return targetUrl; }


}