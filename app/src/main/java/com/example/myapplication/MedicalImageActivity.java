package com.example.myapplication;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import androidx.appcompat.widget.Toolbar;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.Volley;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MedicalImageActivity extends AppCompatActivity {
    private static final String TAG = "MedicalImageActivity";
    private static final String SERVER_URL = ServerConfig.UPLOAD_URL;
    private static final int PICK_FILE_REQUEST = 1;

    private Toolbar toolbar;
    private TextView tvSelectedFile;
    private TextView tvDiagnosis;
    private MaterialButton btnSelectFile;
    private MaterialButton btnUpload;
    private CircularProgressIndicator progressBar;
    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private ImageSliceAdapter imageSliceAdapter;
    private Uri selectedFileUri;
    private File tempFile;

    // 诊断结果映射
    private static final Map<String, String> DIAGNOSIS_MAP = new HashMap<String, String>() {{
        put("认知正常", "认知正常\n无显著脑萎缩，海马体体积正常，脑室大小及脑沟形态正常");
        put("轻度认知障碍", "轻度认知障碍\n轻度海马体萎缩,内嗅皮层变薄，但尚未累及广泛皮质");
        put("早期轻度认知障碍", "早期轻度认知障碍\n海马体萎缩较MCI更明显，内嗅皮层和旁海马区显著变薄");
        put("晚期轻度认知障碍", "晚期轻度认知障碍\n海马体和内侧颞叶显著萎缩，顶叶和额叶皮层开始变薄，脑室扩大");
        put("阿尔茨海默病", "阿尔茨海默病\n广泛性脑萎缩，颞叶、顶叶及前额叶皮质显著变薄，脑室扩大及脑沟增宽");
    }};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medical_image);
        
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("医学影像诊断");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        // 初始化视图
        initViews();
        
        // 设置ViewPager和TabLayout
        setupViewPager();
        
        // 设置点击事件
        setupClickListeners();
    }

    private void initViews() {
        btnSelectFile = findViewById(R.id.btnSelectFile);
        btnUpload = findViewById(R.id.btnUpload);
        tvSelectedFile = findViewById(R.id.tvSelectedFile);
        tvDiagnosis = findViewById(R.id.tvDiagnosis);
        progressBar = findViewById(R.id.progressBar);
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);
    }

    private void setupViewPager() {
        imageSliceAdapter = new ImageSliceAdapter();
        viewPager.setAdapter(imageSliceAdapter);

        new TabLayoutMediator(tabLayout, viewPager,
            (tab, position) -> {
                switch (position) {
                    case 0:
                        tab.setText("矢状面");
                        break;
                    case 1:
                        tab.setText("冠状面");
                        break;
                    case 2:
                        tab.setText("横断面");
                        break;
                }
            }
        ).attach();
    }

    private void setupClickListeners() {
        btnSelectFile.setOnClickListener(v -> selectFile());
        btnUpload.setOnClickListener(v -> {
            if (selectedFileUri != null) {
                uploadFile(selectedFileUri);
            } else {
                Toast.makeText(this, "请先选择文件", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void selectFile() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        startActivityForResult(intent, PICK_FILE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE_REQUEST && resultCode == RESULT_OK) {
            selectedFileUri = data.getData();
            String fileName = getFileName(selectedFileUri);
            tvSelectedFile.setText("已选择: " + fileName);
            tvSelectedFile.setVisibility(View.VISIBLE);
            btnUpload.setEnabled(true);
        }
    }

    private String getFileName(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    result = cursor.getString(cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME));
                }
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result;
    }

    private void uploadFile(Uri fileUri) {
        try {
            // 创建临时文件
            tempFile = File.createTempFile("temp", ".nii", getCacheDir());
            
            // 从URI读取文件并写入临时文件
            try (InputStream inputStream = getContentResolver().openInputStream(fileUri);
                 OutputStream outputStream = new FileOutputStream(tempFile)) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
            }

            // 显示进度条
            progressBar.setVisibility(View.VISIBLE);
            btnUpload.setEnabled(false);
            btnSelectFile.setEnabled(false);

            // 创建MultipartRequest
            MultipartRequest request = new MultipartRequest(
                SERVER_URL,
                tempFile,
                response -> {
                    // 处理成功响应
                    progressBar.setVisibility(View.GONE);
                    btnUpload.setEnabled(true);
                    btnSelectFile.setEnabled(true);
                    try {
                        Log.d(TAG, "服务器响应: " + response);
                        JSONObject jsonResponse = new JSONObject(response);
                        
                        // 检查响应中是否包含诊断结果
                        if (jsonResponse.has("diagnosis")) {
                            String diagnosisResult = jsonResponse.getString("diagnosis");
                            // 清理诊断结果字符串
                            diagnosisResult = diagnosisResult.trim();
                            Log.d(TAG, "原始诊断结果: " + diagnosisResult);
                            
                            // 获取详细的诊断信息
                            String detailedDiagnosis = DIAGNOSIS_MAP.get(diagnosisResult);
                            if (detailedDiagnosis == null) {
                                detailedDiagnosis = "未知诊断结果";
                            }
                            Log.d(TAG, "详细诊断信息: " + detailedDiagnosis);
                            
                            // 如果找不到匹配的诊断结果，尝试模糊匹配
                            if (detailedDiagnosis.equals("未知诊断结果")) {
                                for (Map.Entry<String, String> entry : DIAGNOSIS_MAP.entrySet()) {
                                    if (diagnosisResult.contains(entry.getKey())) {
                                        detailedDiagnosis = entry.getValue();
                                        Log.d(TAG, "找到模糊匹配的诊断结果: " + entry.getKey());
                                        break;
                                    }
                                }
                            }
                            
                            // 如果仍然找不到匹配的诊断结果，记录所有可用的诊断类型
                            if (detailedDiagnosis.equals("未知诊断结果")) {
                                StringBuilder availableTypes = new StringBuilder();
                                for (String key : DIAGNOSIS_MAP.keySet()) {
                                    if (availableTypes.length() > 0) {
                                        availableTypes.append(", ");
                                    }
                                    availableTypes.append(key);
                                }
                                Log.d(TAG, "可用的诊断类型: " + availableTypes.toString());
                                Log.d(TAG, "无法匹配的诊断结果: " + diagnosisResult);
                            }
                            
                            tvDiagnosis.setText(detailedDiagnosis);
                            
                            // 如果有切片图像数据，更新图像显示
                            if (jsonResponse.has("slices")) {
                                JSONObject slices = jsonResponse.getJSONObject("slices");
                                List<String> sliceImages = new ArrayList<>();
                                if (slices.has("x")) sliceImages.add(slices.getString("x"));
                                if (slices.has("y")) sliceImages.add(slices.getString("y"));
                                if (slices.has("z")) sliceImages.add(slices.getString("z"));
                                imageSliceAdapter.setSliceImages(sliceImages);
                            } else {
                                Log.d(TAG, "服务器响应中没有切片图像数据");
                            }
                        } else {
                            Log.e(TAG, "服务器响应中没有诊断结果字段");
                            Toast.makeText(this, "服务器响应格式不正确", Toast.LENGTH_SHORT).show();
                        }
                    } catch (JSONException e) {
                        Log.e(TAG, "解析响应失败: " + e.getMessage());
                        Toast.makeText(this, "解析响应失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    // 处理错误
                    progressBar.setVisibility(View.GONE);
                    btnUpload.setEnabled(true);
                    btnSelectFile.setEnabled(true);
                    Log.e(TAG, "上传失败: " + error.getMessage());
                    Toast.makeText(this, "上传失败: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            );

            // 添加到请求队列
            RequestQueue queue = Volley.newRequestQueue(this);
            queue.add(request);

        } catch (IOException e) {
            Log.e(TAG, "文件处理失败: " + e.getMessage());
            Toast.makeText(this, "文件处理失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 清理临时文件
        if (tempFile != null && tempFile.exists()) {
            tempFile.delete();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
} 