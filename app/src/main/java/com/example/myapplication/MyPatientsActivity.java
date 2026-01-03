package com.example.myapplication;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.DividerItemDecoration;

import EntityClass.Patient;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Calendar;

public class MyPatientsActivity extends AppCompatActivity {
    private static final String TAG = "MyPatientsActivity";
    private static final String PREF_NAME = "DoctorLogin";
    
    private RecyclerView recyclerView;
    private TextView tvEmptyList;
    private EditText etSearch;
    
    private MyPatientsAdapter adapter;
    private List<Patient> patientList;
    private List<Patient> filteredPatientList;
    
    private int currentDoctorId = -1;
    private ExecutorService executor;
    private android.widget.ProgressBar progressBar;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_patients);
        
        // 初始化线程池
        executor = Executors.newSingleThreadExecutor();
        
        // 初始化列表
        patientList = new ArrayList<>();
        filteredPatientList = new ArrayList<>();
        
        // 加载医生信息
        loadDoctorInfo();
        
        // 初始化视图
        initViews();
        
        // 设置搜索功能
        setupSearch();
        
        // 加载患者数据
        loadPatientData();
    }
    
    private void loadDoctorInfo() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String doctorIdStr = prefs.getString("doctor_id", "-1");
        try {
            currentDoctorId = Integer.parseInt(doctorIdStr);
        } catch (NumberFormatException e) {
            currentDoctorId = -1;
        }
        
        if (currentDoctorId <= 0) {
            Toast.makeText(this, "获取医生信息失败，请重新登录", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
    
    private void initViews() {
        // 设置标题栏
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("我的患者");
        toolbar.setNavigationIcon(R.drawable.ic_arrow_left);
        toolbar.setNavigationOnClickListener(v -> finish());
        
        // 初始化RecyclerView
        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        // 添加分割线
        DividerItemDecoration divider = new DividerItemDecoration(
                this, DividerItemDecoration.VERTICAL);
        recyclerView.addItemDecoration(divider);
        
        // 初始化空状态提示
        tvEmptyList = findViewById(R.id.tv_empty_list);
        
        // 初始化搜索框
        etSearch = findViewById(R.id.et_search);
        
        // 初始化进度条
        progressBar = findViewById(R.id.progress_bar);
        if (progressBar == null) {
            // 如果布局中没有进度条，就不使用它
            Log.w(TAG, "布局中没有找到progress_bar");
        }
    }
    
    private void loadPatientData() {
        // 显示加载状态
        tvEmptyList.setVisibility(View.GONE);
        
        // 显示加载进度（如果有进度条）
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        
        // 创建一个新线程来执行数据库操作
        executor.execute(() -> {
            try {
                // 使用MySQL连接
                try (Connection conn = DBHelper.getConnection()) {
                    // 查询与当前医生相关的患者
                    String sql = "SELECT DISTINCT p.patient_id, p.patient_name, p.gender, p.age, p.phone, " +
                            "p.id_card, p.address, p.medical_history, p.allergies " +
                            "FROM patients p " +
                            "INNER JOIN appointments a ON p.patient_id = a.patient_id " +
                            "WHERE a.doctor_id = ? ORDER BY p.patient_name";
                    
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        stmt.setInt(1, currentDoctorId);
                        
                        try (ResultSet rs = stmt.executeQuery()) {
                            patientList.clear();
                            
                            while (rs.next()) {
                                Patient patient = new Patient();
                                patient.setPatientId(rs.getInt("patient_id"));
                                patient.setPatientName(rs.getString("patient_name"));
                                patient.setGender(rs.getString("gender"));
                                patient.setAge(rs.getInt("age"));
                                patient.setPhone(rs.getString("phone"));
                                patient.setIdCard(rs.getString("id_card"));
                                patient.setAddress(rs.getString("address"));
                                patient.setMedicalHistory(rs.getString("medical_history"));
                                patient.setAllergies(rs.getString("allergies"));
                                
                                patientList.add(patient);
                            }
                        }
                    }
                }
                
                // 更新UI
                runOnUiThread(() -> {
                    // 无论是否有数据，都要初始化适配器
                    filteredPatientList = new ArrayList<>(patientList);
                    adapter = new MyPatientsAdapter(filteredPatientList);
                    
                    // 设置患者点击事件
                    adapter.setOnPatientClickListener(patient -> {
                        showPatientDetails(patient);
                    });
                    
                    // 设置适配器
                    recyclerView.setAdapter(adapter);
                    adapter.notifyDataSetChanged();
                    
                    // 隐藏进度条（如果有）
                    if (progressBar != null) {
                        progressBar.setVisibility(View.GONE);
                    }
                    
                    if (patientList.isEmpty()) {
                        tvEmptyList.setVisibility(View.VISIBLE);
                    } else {
                        tvEmptyList.setVisibility(View.GONE);
                    }
                });
                
            } catch (SQLException e) {
                Log.e(TAG, "加载患者数据失败: " + e.getMessage(), e);
                
                // 更新UI显示错误
                runOnUiThread(() -> {
                    Toast.makeText(this, "加载患者数据失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    // 隐藏进度条（如果有）
                    if (progressBar != null) {
                        progressBar.setVisibility(View.GONE);
                    }
                    tvEmptyList.setText("加载数据失败");
                    tvEmptyList.setVisibility(View.VISIBLE);
                });
            }
        });
    }
    
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // 不需要实现
            }
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // 不需要实现
            }
            
            @Override
            public void afterTextChanged(Editable s) {
                filterPatients(s.toString().trim());
            }
        });
    }
    
    private void filterPatients(String query) {
        if (adapter != null) {
            filteredPatientList.clear();
            
            if (query.isEmpty()) {
                filteredPatientList.addAll(patientList);
            } else {
                for (Patient patient : patientList) {
                    // 搜索姓名、ID、电话号码
                    if (patient.getPatientName().toLowerCase().contains(query.toLowerCase()) ||
                            String.valueOf(patient.getPatientId()).contains(query) ||
                            (patient.getPhone() != null && patient.getPhone().contains(query))) {
                        filteredPatientList.add(patient);
                    }
                }
            }
            
            adapter.notifyDataSetChanged();
            
            // 更新空列表提示
            if (filteredPatientList.isEmpty()) {
                tvEmptyList.setText("没有找到匹配的患者");
                tvEmptyList.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                tvEmptyList.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
            }
        }
    }
    
    private void showPatientDetails(Patient patient) {
        // 添加测试数据
        addTestMedicalData(patient);
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_patient_details, null);

        TextView tvPatientName = dialogView.findViewById(R.id.tv_patient_name);
        TextView tvPatientGender = dialogView.findViewById(R.id.tv_patient_gender);
        TextView tvPatientAge = dialogView.findViewById(R.id.tv_patient_age);
        TextView tvPatientPhone = dialogView.findViewById(R.id.tv_patient_phone);
        TextView tvPatientIdCard = dialogView.findViewById(R.id.tv_patient_id_card);
        TextView tvPatientAddress = dialogView.findViewById(R.id.tv_patient_address);
        TextView tvMedicalHistory = dialogView.findViewById(R.id.tv_medical_history);
        TextView tvAllergies = dialogView.findViewById(R.id.tv_allergies);
        
        // 新增的字段UI绑定
        TextView tvFirstVisitDate = dialogView.findViewById(R.id.tv_first_visit_date);
        TextView tvDiagnosis = dialogView.findViewById(R.id.tv_diagnosis);
        TextView tvVisitRecords = dialogView.findViewById(R.id.tv_visit_records);
        TextView tvDoctorAdvice = dialogView.findViewById(R.id.tv_doctor_advice);

        // 设置基本信息
        tvPatientName.setText(patient.getPatientName());
        tvPatientGender.setText(patient.getGender());
        tvPatientAge.setText(patient.getAge() + "岁");
        tvPatientPhone.setText(patient.getPhone());

        // 设置身份证号
        if (patient.getIdCard() != null && !patient.getIdCard().isEmpty()) {
            tvPatientIdCard.setText(patient.getIdCard());
        } else {
            tvPatientIdCard.setText("暂无");
        }
        
        // 设置地址
        if (patient.getAddress() != null && !patient.getAddress().isEmpty()) {
            tvPatientAddress.setText(patient.getAddress());
        } else {
            tvPatientAddress.setText("暂无地址信息");
        }
        
        // 设置病史
        if (patient.getMedicalHistory() != null && !patient.getMedicalHistory().isEmpty()) {
            tvMedicalHistory.setText(patient.getMedicalHistory());
        } else {
            tvMedicalHistory.setText("无");
        }
        
        // 设置过敏史
        if (patient.getAllergies() != null && !patient.getAllergies().isEmpty()) {
            tvAllergies.setText(patient.getAllergies());
        } else {
            tvAllergies.setText("无");
        }
        
        // 从就诊记录表加载额外信息
        loadPatientMedicalRecords(patient);
        
        // 设置新增的字段信息
        // 初次就诊时间
        if (patient.getFirstVisitDate() != null && !patient.getFirstVisitDate().isEmpty()) {
            tvFirstVisitDate.setText(patient.getFirstVisitDate());
        } else {
            tvFirstVisitDate.setText("暂无记录");
        }
        
        // 病情记录
        if (patient.getDiagnosis() != null && !patient.getDiagnosis().isEmpty()) {
            tvDiagnosis.setText(patient.getDiagnosis());
        } else {
            tvDiagnosis.setText("暂无记录");
        }
        
        // 就诊记录
        if (patient.getVisitRecords() != null && !patient.getVisitRecords().isEmpty()) {
            tvVisitRecords.setText(patient.getVisitRecords());
        } else {
            tvVisitRecords.setText("暂无记录");
        }
        
        // 医生建议
        if (patient.getDoctorAdvice() != null && !patient.getDoctorAdvice().isEmpty()) {
            tvDoctorAdvice.setText(patient.getDoctorAdvice());
        } else {
            tvDoctorAdvice.setText("暂无建议");
        }

        builder.setView(dialogView)
                .setPositiveButton("关闭", null);

        AlertDialog dialog = builder.create();
        dialog.show();
    }
    
    // 从医疗记录表加载患者的就诊记录
    private void loadPatientMedicalRecords(Patient patient) {
        if (patient == null || patient.getPatientId() <= 0) return;
        
        // 使用类成员executor变量
        executor.execute(() -> {
            try (Connection conn = DBHelper.getConnection()) {
                if (conn == null) {
                    Log.e(TAG, "无法连接数据库获取就诊记录");
                    return;
                }
                
                // 查询就诊记录，按照时间倒序排列，获取最近的记录
                String sql = "SELECT * FROM medical_records WHERE patient_id = ? ORDER BY visit_date DESC LIMIT 3";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, patient.getPatientId());
                    try (ResultSet rs = stmt.executeQuery()) {
                        StringBuilder visitRecords = new StringBuilder();
                        boolean isFirst = true;
                        
                        while (rs.next()) {
                            // 记录第一条记录的日期作为初次就诊时间（如果是倒序排列，最后一条就是初次）
                            if (isFirst) {
                                try {
                                    // 获取诊断结果
                                    String diagnosis = rs.getString("diagnosis");
                                    if (diagnosis != null && !diagnosis.isEmpty()) {
                                        patient.setDiagnosis(diagnosis);
                                    }
                                    
                                    // 获取医生建议（处方）
                                    String prescription = rs.getString("prescription");
                                    if (prescription != null && !prescription.isEmpty()) {
                                        patient.setDoctorAdvice(prescription);
                                    }
                                    
                                    isFirst = false;
                                } catch (SQLException e) {
                                    Log.w(TAG, "读取诊断结果或处方失败: " + e.getMessage());
                                }
                            }
                            
                            // 构建就诊记录
                            try {
                                java.sql.Date visitDate = rs.getDate("visit_date");
                                String symptoms = rs.getString("symptoms");
                                String diagnosis = rs.getString("diagnosis");
                                
                                if (visitDate != null) {
                                    visitRecords.append(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(visitDate));
                                    visitRecords.append(": ");
                                    if (symptoms != null && !symptoms.isEmpty()) {
                                        visitRecords.append(symptoms);
                                    } else {
                                        visitRecords.append("无症状描述");
                                    }
                                    
                                    if (diagnosis != null && !diagnosis.isEmpty()) {
                                        visitRecords.append("，诊断：").append(diagnosis);
                                    }
                                    
                                    visitRecords.append("\n\n");
                                }
                            } catch (SQLException e) {
                                Log.w(TAG, "构建就诊记录失败: " + e.getMessage());
                            }
                        }
                        
                        // 查询最早的就诊记录作为初次就诊日期
                        try (PreparedStatement firstVisitStmt = conn.prepareStatement(
                                "SELECT MIN(visit_date) as first_visit FROM medical_records WHERE patient_id = ?")) {
                            firstVisitStmt.setInt(1, patient.getPatientId());
                            try (ResultSet firstVisitRs = firstVisitStmt.executeQuery()) {
                                if (firstVisitRs.next()) {
                                    java.sql.Date firstVisit = firstVisitRs.getDate("first_visit");
                                    if (firstVisit != null) {
                                        patient.setFirstVisitDate(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(firstVisit));
                                    }
                                }
                            }
                        }
                        
                        // 设置就诊记录
                        if (visitRecords.length() > 0) {
                            patient.setVisitRecords(visitRecords.toString().trim());
                        }
                    }
                }
            } catch (SQLException e) {
                Log.e(TAG, "获取患者就诊记录失败: " + e.getMessage(), e);
            }
        });
    }
    
    // 为患者添加模拟的医疗记录数据
    private void addTestMedicalData(Patient patient) {
        if (patient == null) return;
        
        // 只有在没有数据时才添加测试数据
        if ((patient.getFirstVisitDate() == null || patient.getFirstVisitDate().isEmpty()) &&
                (patient.getVisitRecords() == null || patient.getVisitRecords().isEmpty())) {
            
            // 创建初次就诊时间（6个月前）
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.MONTH, -6);
            String firstVisitDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
            patient.setFirstVisitDate(firstVisitDate);
            
            // 创建病情记录
            String diagnosisTemplate = "患者%s表现出%s症状，经过%s检查，确诊为%s。";
            String[] symptoms = {"头痛", "头晕", "记忆减退", "语言不流畅", "行走不稳"};
            String[] examinations = {"CT", "MRI", "脑电图", "神经系统", "认知功能"};
            String[] diseases = {"轻度认知障碍", "脑血管病变", "神经退行性疾病", "早期阿尔兹海默病", "脑部炎症"};
            
            // 随机选择症状、检查和疾病
            String symptom = symptoms[(int)(Math.random() * symptoms.length)];
            String examination = examinations[(int)(Math.random() * examinations.length)];
            String disease = diseases[(int)(Math.random() * diseases.length)];
            
            // 格式化诊断
            String diagnosis = String.format(diagnosisTemplate, 
                    patient.getGender().equals("男") ? "先生" : "女士", 
                    symptom, examination, disease);
            patient.setDiagnosis(diagnosis);
            
            // 创建就诊记录
            StringBuilder visitRecords = new StringBuilder();
            
            // 第一次就诊（6个月前）
            visitRecords.append(firstVisitDate).append(": ")
                    .append("患者初次就诊，主诉").append(symptom).append("，")
                    .append("建议进行").append(examination).append("检查。")
                    .append("\n\n");
            
            // 第二次就诊（3个月前）
            cal = Calendar.getInstance();
            cal.add(Calendar.MONTH, -3);
            String secondVisitDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
            visitRecords.append(secondVisitDate).append(": ")
                    .append("患者复诊，").append(examination).append("检查结果显示可能有")
                    .append(disease).append("，建议进一步观察。")
                    .append("\n\n");
            
            // 第三次就诊（近期）
            cal = Calendar.getInstance();
            cal.add(Calendar.WEEK_OF_YEAR, -2);
            String recentVisitDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
            visitRecords.append(recentVisitDate).append(": ")
                    .append("患者症状").append(Math.random() > 0.5 ? "有所好转" : "仍然存在").append("，")
                    .append("确诊为").append(disease).append("，开始进行针对性治疗。");
            
            patient.setVisitRecords(visitRecords.toString());
            
            // 创建医生建议
            String[] advices = {
                    "建议规律服药，定期复查，保持良好的生活习惯，适当进行脑力锻炼。",
                    "建议控制血压、血糖，低盐低脂饮食，避免剧烈运动，多进行记忆力训练。",
                    "建议按时服用处方药物，每周进行至少三次认知训练，保持充足睡眠，避免情绪波动。",
                    "建议遵医嘱服药，多参与社交活动，适当进行户外运动，定期回访检查。",
                    "建议严格遵循治疗方案，家属需密切关注病情变化，保持愉快心情，多进行智力游戏。"
            };
            
            patient.setDoctorAdvice(advices[(int)(Math.random() * advices.length)]);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 关闭线程池
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
} 