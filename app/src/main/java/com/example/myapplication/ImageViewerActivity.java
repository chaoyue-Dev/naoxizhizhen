package com.example.myapplication;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.github.chrisbanes.photoview.PhotoView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.ByteArrayInputStream;

public class ImageViewerActivity extends AppCompatActivity {
    private static final String TAG = "ImageViewerActivity";
    public static final String EXTRA_IMAGE_BASE64 = "com.example.myapplication.EXTRA_IMAGE_BASE64";

    private PhotoView photoView;
    private FloatingActionButton btnClose;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_viewer);

        // 初始化视图
        photoView = findViewById(R.id.photoView);
        btnClose = findViewById(R.id.btnClose);
        
        // 获取传递的图像数据
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(EXTRA_IMAGE_BASE64)) {
            String base64Image = intent.getStringExtra(EXTRA_IMAGE_BASE64);
            displayImage(base64Image);
        } else {
            Log.e(TAG, "没有接收到图像数据");
            finish();
        }
        
        // 设置关闭按钮点击事件
        btnClose.setOnClickListener(v -> finish());
    }
    
    /**
     * 显示Base64编码的图像
     * @param base64Image Base64编码的图像字符串
     */
    private void displayImage(String base64Image) {
        if (base64Image != null && !base64Image.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(base64Image, Base64.DEFAULT);
                ByteArrayInputStream inputStream = new ByteArrayInputStream(decodedString);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                photoView.setImageBitmap(bitmap);
                inputStream.close();
            } catch (Exception e) {
                Log.e(TAG, "图像解码失败", e);
            }
        }
    }
} 