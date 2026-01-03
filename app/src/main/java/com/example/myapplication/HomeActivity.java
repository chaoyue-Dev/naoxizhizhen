package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.youth.banner.Banner;
import com.youth.banner.adapter.BannerImageAdapter;
import com.youth.banner.holder.BannerImageHolder;
import com.youth.banner.indicator.CircleIndicator;
import com.youth.banner.listener.OnBannerListener;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private static final String TAG = "HomeActivity";
    private static final String PREF_NAME = "DoctorLogin";

    private CardView cardDataAnalysis;
    private CardView cardPatientInfo;
    private CardView cardScheduleInfo;
    private CardView cardImageDiagnosis;
    private LinearLayout btnHome, btnAI, btnProfile;
    private RecyclerView rvNews;
    private TextView tvViewAllNews;
    private NewsAdapter newsAdapter;

    private int currentDoctorId = -1;
    private String currentDoctorName = "";

    private Banner mBanner;
    private List<BannerDataInfo> mBannerDataInfoList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // 检查登录状态
        checkLoginStatus();

        // 初始化视图
        initViews();

        // 设置点击事件
        setupClickListeners();

        // 初始化新闻列表
        setupNewsList();

        // 获取 Toolbar 并设置为 ActionBar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // 隐藏默认标题（关键代码）
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // 轮播图初始化
        mBanner = findViewById(R.id.banner);
        // 添加banner数据
        mBannerDataInfoList.add(new BannerDataInfo(R.mipmap.tuc, "图片4"));
        mBannerDataInfoList.add(new BannerDataInfo(R.mipmap.tua, "图片2"));
        mBannerDataInfoList.add(new BannerDataInfo(R.mipmap.tub, "图片3"));
        // 设置适配器
        mBanner.setAdapter(new BannerImageAdapter<BannerDataInfo>(mBannerDataInfoList) {
            @Override
            public void onBindView(BannerImageHolder holder, BannerDataInfo data, int position, int size) {
                holder.imageView.setImageResource(data.getImg());
            }
        });
        // 添加生命周期观察者
        mBanner.addBannerLifecycleObserver(this);
        // 设置指示器
        mBanner.setIndicator(new CircleIndicator(this));
        // banner点击事件
        mBanner.setOnBannerListener(new OnBannerListener<BannerDataInfo>() {
            @Override
            public void OnBannerClick(BannerDataInfo data, int position) {
                Toast.makeText(HomeActivity.this, data.toString(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void checkLoginStatus() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean("logged_in", false);

        if (!isLoggedIn) {
            // 如果未登录，跳转到登录页面
            Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // 获取当前登录的医生信息
        String doctorIdStr = prefs.getString("doctor_id", "-1");
        try {
            currentDoctorId = Integer.parseInt(doctorIdStr);
        } catch (NumberFormatException e) {
            currentDoctorId = -1;
        }
        currentDoctorName = prefs.getString("name", "");
    }

    // 添加登出方法
    private void logout() {
        // 弹出确认对话框
        new AlertDialog.Builder(this)
                .setTitle("登出")
                .setMessage("确定要退出登录吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    // 清除登录状态
                    SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
                    editor.putBoolean("logged_in", false);
                    editor.apply();

                    // 跳转到登录页面
                    Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
                    startActivity(intent);
                    finish();

                    Toast.makeText(HomeActivity.this, "已退出登录", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void initViews() {
        cardDataAnalysis = findViewById(R.id.cardDataAnalysis);
        cardPatientInfo = findViewById(R.id.cardPatientInfo);
        cardScheduleInfo = findViewById(R.id.cardScheduleInfo);
        cardImageDiagnosis = findViewById(R.id.cardImageDiagnosis);
        btnHome = findViewById(R.id.btnHome);
        btnAI = findViewById(R.id.btnAI);
        btnProfile = findViewById(R.id.btnProfile);
        rvNews = findViewById(R.id.rvNews);
        tvViewAllNews = findViewById(R.id.tvViewAllNews);
    }

    private void setupClickListeners() {
        // 图像诊断卡片点击事件
        cardImageDiagnosis.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, MedicalImageActivity.class);
                startActivity(intent);
            }
        });

        // 数据分析卡片点击事件
        cardDataAnalysis.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, MainActivity.class);
                startActivity(intent);
            }
        });

        // 患者信息卡片点击事件
        cardPatientInfo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, MyPatientsActivity.class);
                startActivity(intent);
            }
        });

        // 排班信息卡片点击事件
        cardScheduleInfo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, ScheduleActivity.class);
                startActivity(intent);
            }
        });

        // 查看全部新闻点击事件
        tvViewAllNews.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(HomeActivity.this, "查看全部医疗资讯", Toast.LENGTH_SHORT).show();
            }
        });

        // 底部导航栏点击事件
        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 已经在首页，不需要处理
            }
        });

        btnAI.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, AIChatActivity.class);
                startActivity(intent);
            }
        });

        btnProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this, DoctorProfileActivity.class);
                startActivity(intent);
            }
        });

        // 长按登出
        btnProfile.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                logout();
                return true;
            }
        });
    }

    private void setupNewsList() {
        // 设置RecyclerView布局管理器
        LinearLayoutManager layoutManager = new LinearLayoutManager(this) {
            @Override
            public boolean canScrollVertically() {
                // 禁用RecyclerView自身的滚动，让外部ScrollView处理滚动
                return false;
            }
        };
        rvNews.setLayoutManager(layoutManager);

        // 创建模拟新闻数据
        List<NewsItem> newsList = createDummyNewsData();

        // 初始化并设置适配器
        newsAdapter = new NewsAdapter(newsList);
        rvNews.setAdapter(newsAdapter);

        // 设置点击事件
        newsAdapter.setOnNewsItemClickListener(new NewsAdapter.OnNewsItemClickListener() {
            @Override
            public void onNewsItemClick(NewsItem newsItem, int position) {
                Toast.makeText(HomeActivity.this, newsItem.getTitle() + "\n" + newsItem.getSummary(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // 创建模拟新闻数据
    private List<NewsItem> createDummyNewsData() {
        List<NewsItem> newsList = new ArrayList<>();
        newsList.add(new NewsItem(
            "阿尔茨海默病新研究突破",
            "研究人员发现了一种新的治疗方法，可能有助于延缓阿尔茨海默病的进展。",
            "健康报",
            "2024-04-10",
            R.color.medical_blue,
            "http://www.jkb.com.cn/"
        ));
        newsList.add(new NewsItem(
            "人工智能在医疗诊断中的应用",
            "AI技术在医学影像分析中取得重大进展，准确率显著提升。",
            "健康报",
            "2024-04-09",
            R.color.medical_blue,
            "http://www.jkb.com.cn/kyjd/"
        ));
        newsList.add(new NewsItem(
            "新型脑部扫描技术发布",
            "新技术可以更早期发现神经系统疾病的征兆。",
            "健康报",
            "2024-04-08",
            R.color.medical_blue,
            "http://www.jkb.com.cn/xwfb/"
        ));
        return newsList;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 再次检查登录状态，确保用户已登录
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean("logged_in", false);

        if (!isLoggedIn) {
            // 如果未登录，跳转到登录页面
            Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        }
    }
}