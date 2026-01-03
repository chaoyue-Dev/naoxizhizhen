package com.example.myapplication;

public class BannerDataInfo {
    private int img;        // 图片资源ID
    private String title;   // 图片标题

    // 构造函数
    public BannerDataInfo(int img, String title) {
        this.img = img;
        this.title = title;
    }

    // Getter方法
    public int getImg() {
        return img;
    }

    public String getTitle() {
        return title;
    }

    // 调试
    @Override
    public String toString() {
        return "BannerDataInfo{" +
                "img=" + img +
                ", title='" + title + '\'' +
                '}';
    }
}
