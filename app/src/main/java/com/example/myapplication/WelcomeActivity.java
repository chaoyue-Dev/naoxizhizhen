package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.tbuonomo.viewpagerdotsindicator.DotsIndicator;

import java.util.ArrayList;
import java.util.List;

public class WelcomeActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private DotsIndicator dotsIndicator;
    private Button btnSkip, btnNext;
    private List<com.example.myapplication.WelcomeItem> welcomeItems;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
/*
        // 先检查是否第一次运行再加载布局
     if (!isFirstTime()) {
            redirectToMain();
            return;
        }
*/
        setContentView(R.layout.activity_welcome);

        initViews();
        initData();
        setupViewPager();
        setupButtonListeners();
    }

    private void initViews() {
        viewPager = findViewById(R.id.viewPager);
        dotsIndicator = findViewById(R.id.dots_indicator);
        btnSkip = findViewById(R.id.btnSkip);
        btnNext = findViewById(R.id.btnNext);
    }

    private void initData() {
        welcomeItems = new ArrayList<>();
        welcomeItems.add(new com.example.myapplication.WelcomeItem(R.drawable.tuq, "病症初现，你注意到了吗？", "记忆力减退、丢三落四、情绪改变…… 这些看似平常的现象，可能是阿尔兹海默症的早期信号。"));
        welcomeItems.add(new com.example.myapplication.WelcomeItem(R.drawable.tug, "认识阿尔兹海默症", "了解早期症状，及时识别疾病信号，借助科技力量，让我们一起为家人的大脑健康努力。"));
        welcomeItems.add(new com.example.myapplication.WelcomeItem(R.drawable.tuy, "走进困在时间里的人", "连接专业资源，获取全面支持，立即使用软件，开启对抗遗忘的征程。"));
    }

    private void setupViewPager() {
        viewPager.setAdapter(new com.example.myapplication.WelcomeAdapter(welcomeItems));
        dotsIndicator.setViewPager2(viewPager);

        // 优化：简化页面监听逻辑
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateButtonState(position);
            }
        });
    }

    private void updateButtonState(int position) {
        boolean isLastPage = position == welcomeItems.size() - 1;
        btnNext.setText(isLastPage ? "开始" : "下一步");
        btnSkip.setVisibility(isLastPage ? View.GONE : View.VISIBLE);
    }

    private void setupButtonListeners() {
        btnSkip.setOnClickListener(v -> redirectToMain());

        btnNext.setOnClickListener(v -> {
            if (viewPager.getCurrentItem() < welcomeItems.size() - 1) {
                viewPager.setCurrentItem(viewPager.getCurrentItem() + 1, true); // 添加平滑滚动
            } else {
                redirectToMain();
            }
        });
    }

    private boolean isFirstTime() {
        return getSharedPreferences("app_prefs", MODE_PRIVATE)
                .getBoolean("is_first_time", true);
    }

    private void setNotFirstTime() {
        getSharedPreferences("app_prefs", MODE_PRIVATE)
                .edit()
                .putBoolean("is_first_time", false)
                .apply();
    }

    // 优化：提取跳转逻辑，添加转场动画
    private void redirectToMain() {
        setNotFirstTime();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}