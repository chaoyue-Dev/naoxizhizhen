package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class DoctorProfileActivity extends AppCompatActivity {

    private static final String TAG = "DoctorProfileActivity";
    private static final String PREF_NAME = "DoctorLogin"; // 与LoginActivity一致的SharedPreferences名称
    
    // 视图组件
    private TextView tvDoctorId;
    private TextView tvDoctorNameDisplay;
    private TextView tvDoctorTitle;
    private TextInputEditText etDoctorName;
    private TextInputEditText etDoctorDepartment;
    private TextInputEditText etDoctorPosition;
    private TextInputEditText etDoctorPhone;
    private TextInputEditText etDoctorEmail;
    private TextInputEditText etDoctorBio;
    private MaterialButton btnSaveProfile;
    private MaterialButton btnChangePassword;
    private MaterialButton btnLogout;
    private ImageButton btnBack;
    
    // 当前登录医生信息
    private String currentDoctorId;
    private String currentDoctorName;
    private String currentDoctorDepartment;
    private String currentDoctorPosition;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_profile);
        
        // 从SharedPreferences获取医生ID和基本信息，使用与LoginActivity一致的键名
        SharedPreferences sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        currentDoctorId = sharedPreferences.getString("doctor_id", "未知");
        currentDoctorName = sharedPreferences.getString("name", "未知");
        currentDoctorDepartment = sharedPreferences.getString("department", "未知");
        currentDoctorPosition = sharedPreferences.getString("position", "未知");
        
        // 输出日志以便调试
        Log.d(TAG, "从SharedPreferences加载的医生信息: ID=" + currentDoctorId + 
              ", 姓名=" + currentDoctorName + 
              ", 科室=" + currentDoctorDepartment + 
              ", 职位=" + currentDoctorPosition);
        
        // 初始化视图
        initViews();
        
        // 设置点击事件
        setupClickListeners();
        
        // 加载医生信息
        loadDoctorInfo();
    }
    
    private void initViews() {
        // 设置标题栏
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // 隐藏默认标题
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        
        // 获取视图引用
        btnBack = findViewById(R.id.btnBack);
        tvDoctorId = findViewById(R.id.tv_doctor_id);
        tvDoctorNameDisplay = findViewById(R.id.tv_doctor_name_display);
        tvDoctorTitle = findViewById(R.id.tv_doctor_title);
        etDoctorName = findViewById(R.id.et_doctor_name);
        etDoctorDepartment = findViewById(R.id.et_doctor_department);
        etDoctorPosition = findViewById(R.id.et_doctor_position);
        etDoctorPhone = findViewById(R.id.et_doctor_phone);
        etDoctorEmail = findViewById(R.id.et_doctor_email);
        etDoctorBio = findViewById(R.id.et_doctor_bio);
        btnSaveProfile = findViewById(R.id.btn_save_profile);
        btnChangePassword = findViewById(R.id.btn_change_password);
        btnLogout = findViewById(R.id.btn_logout);
    }
    
    private void setupClickListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            startActivity(intent);
            finish();
        });
        
        // 保存信息按钮
        btnSaveProfile.setOnClickListener(v -> saveProfileInfo());
        
        // 修改密码按钮
        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());
        
        // 退出登录按钮
        btnLogout.setOnClickListener(v -> logout());
    }
    
    private void loadDoctorInfo() {
        // 设置顶部显示的医生姓名、职称和ID
        tvDoctorNameDisplay.setText(currentDoctorName);
        tvDoctorTitle.setText(currentDoctorDepartment + " · " + currentDoctorPosition);
        tvDoctorId.setText("ID：" + currentDoctorId);
        
        // 设置表单字段
        etDoctorName.setText(currentDoctorName);
        etDoctorDepartment.setText(currentDoctorDepartment);
        etDoctorPosition.setText(currentDoctorPosition);
        
        // 从数据库加载更多信息
        // 这里暂时使用模拟数据
        etDoctorPhone.setText("13800138000");
        etDoctorEmail.setText("doctor" + currentDoctorId + "@hospital.com");
        etDoctorBio.setText("这是一段医生个人简介和专业特长描述。点击编辑按钮可以修改个人信息。");
    }
    
    private void saveProfileInfo() {
        // 获取输入的信息
        String name = etDoctorName.getText().toString().trim();
        String department = etDoctorDepartment.getText().toString().trim();
        String position = etDoctorPosition.getText().toString().trim();
        String phone = etDoctorPhone.getText().toString().trim();
        String email = etDoctorEmail.getText().toString().trim();
        String bio = etDoctorBio.getText().toString().trim();
        
        // 验证输入的有效性
        if (name.isEmpty() || department.isEmpty() || position.isEmpty()) {
            Toast.makeText(this, "姓名、科室和职位不能为空", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 保存到SharedPreferences，使用与LoginActivity一致的SharedPreferences名称和键名
        SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
        editor.putString("name", name);
        editor.putString("department", department);
        editor.putString("position", position);
        editor.apply();
        
        // 更新当前变量
        currentDoctorName = name;
        currentDoctorDepartment = department;
        currentDoctorPosition = position;
        
        // 更新显示
        tvDoctorNameDisplay.setText(name);
        tvDoctorTitle.setText(department + " · " + position);
        
        // 保存到数据库（这里模拟）
        Toast.makeText(this, "信息保存成功", Toast.LENGTH_SHORT).show();
        
        // 可以在这里添加实际的数据库保存逻辑
        saveToDatabase(name, department, position, phone, email, bio);
    }
    
    private void saveToDatabase(String name, String department, String position, String phone, String email, String bio) {
        // 创建一个后台线程执行数据库操作
        new Thread(() -> {
            Connection conn = null;
            PreparedStatement stmt = null;
            
            try {
                conn = MySQLConnection.getConnection();
                if (conn == null) {
                    // 移除无法连接到数据库的Toast广播
                    // runOnUiThread(() -> 
                    //     Toast.makeText(this, "无法连接到数据库", Toast.LENGTH_SHORT).show());
                    return;
                }
                
                String sql = "UPDATE doctors SET name = ?, department = ?, position = ?, phone = ?, email = ?, bio = ? WHERE id = ?";
                stmt = conn.prepareStatement(sql);
                stmt.setString(1, name);
                stmt.setString(2, department);
                stmt.setString(3, position);
                stmt.setString(4, phone);
                stmt.setString(5, email);
                stmt.setString(6, bio);
                stmt.setString(7, currentDoctorId);
                
                int rowsAffected = stmt.executeUpdate();
                
                if (rowsAffected > 0) {
                    // 移除数据库更新成功的Toast广播
                    // runOnUiThread(() -> 
                    //     Toast.makeText(this, "数据库更新成功", Toast.LENGTH_SHORT).show());
                } else {
                    // 移除数据库更新失败的Toast广播
                    // runOnUiThread(() -> 
                    //     Toast.makeText(this, "数据库更新失败", Toast.LENGTH_SHORT).show());
                }
                
            } catch (SQLException e) {
                Log.e(TAG, "数据库操作失败", e);
                // 移除数据库错误的Toast广播
                // final String errorMsg = e.getMessage();
                // runOnUiThread(() -> 
                //     Toast.makeText(this, "数据库错误: " + errorMsg, Toast.LENGTH_SHORT).show());
            } finally {
                try {
                    if (stmt != null) stmt.close();
                    if (conn != null) conn.close();
                } catch (SQLException e) {
                    Log.e(TAG, "关闭数据库连接失败", e);
                }
            }
        }).start();
    }
    
    private void showChangePasswordDialog() {
        // 这里只模拟显示修改密码对话框，实际功能需要另外实现
        new MaterialAlertDialogBuilder(this)
            .setTitle("修改密码")
            .setMessage("密码修改功能暂未实现，请联系管理员")
            .setPositiveButton("确定", null)
            .show();
    }
    
    private void logout() {
        // 清除用户会话
        SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
        editor.clear();
        editor.apply();
        
        // 返回登录页面
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
} 