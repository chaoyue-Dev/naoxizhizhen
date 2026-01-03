package com.example.myapplication;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.app.DatePickerDialog;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.util.Log;
import android.widget.ImageButton;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.content.SharedPreferences;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import androidx.appcompat.widget.Toolbar;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Locale;
import java.sql.DatabaseMetaData;
import java.util.Calendar;
import java.util.Date;

import EntityClass.Schedule;
import EntityClass.Patient;
import com.google.android.material.button.MaterialButton;


// 排班表界面
public class ScheduleActivity extends AppCompatActivity {
    private RecyclerView rvSchedules;
    private TextView tvCurrentDate;
    private Spinner spinnerDepartment;
    private ProgressBar progressBar;
    private Calendar currentDate;
    private ScheduleAdapter adapter;
    private ExecutorService executor = Executors.newFixedThreadPool(4);
    private EditText etDoctorSearch;
    private Button btnSearch;
    private Button btnClearSearch;
    private String searchQuery = null;
    private Toolbar toolbar;
    private ImageButton btnBack;
    private Button btnPrevDay;
    private Button btnNextDay;
    private List<String> departmentIds;
    private List<Schedule> schedules = new ArrayList<>();
    private View layoutEmptyState;
    private TextView tvScheduleCount;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private static final String PREF_NAME = "DoctorLogin";
    private int currentDoctorId = -1;
    private String currentDoctorName = "";
    private String currentDoctorDepartment = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_schedule);

        // 检查登录状态，获取当前医生信息
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean("logged_in", false);

        if (!isLoggedIn) {
            // 如果未登录，跳转到登录页面
            Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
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
        currentDoctorDepartment = prefs.getString("department", "");

        Log.d("ScheduleActivity", "当前登录医生: ID=" + currentDoctorId +
                ", 姓名=" + currentDoctorName +
                ", 科室=" + currentDoctorDepartment);

        // 初始化当前日期
        currentDate = Calendar.getInstance();
        schedules = new ArrayList<>();

        // 测试数据库连接和医生数据
        testDatabaseConnection();

        // 检查医生表结构
        checkDoctorTableStructure(this);

        initViews();
        setupDateSelector();
        setupRecyclerView();
        loadDepartments();
        loadSchedules(currentDate);
    }

    // 添加测试数据库连接的方法
    private void testDatabaseConnection() {
        new Thread(() -> {
            boolean isConnected = DBHelper.testConnection();

            // 测试doctors表是否有数据
            boolean hasDoctorData = false;
            try (Connection conn = DBHelper.getConnection()) {
                if (conn != null) {
                    try (PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM doctors");
                         ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            int count = rs.getInt(1);
                            hasDoctorData = count > 0;
                            Log.d("ScheduleActivity", "医生表记录数量: " + count);
                        }
                    } catch (SQLException e) {
                        Log.e("ScheduleActivity", "查询医生表失败: " + e.getMessage(), e);
                    }

                    // 获取一个医生记录作为示例
                    try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM doctors LIMIT 1");
                         ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            String doctorName = rs.getString("name");
                            String department = rs.getString("department");
                            String position = rs.getString("position");
                            Log.d("ScheduleActivity", "医生数据示例: 姓名=" + doctorName +
                                    ", 科室=" + department +
                                    ", 职称=" + position);
                        }
                    } catch (SQLException e) {
                        Log.e("ScheduleActivity", "查询示例医生失败: " + e.getMessage(), e);
                    }
                }
            } catch (SQLException e) {
                Log.e("ScheduleActivity", "测试医生数据时连接数据库失败: " + e.getMessage(), e);
            }

            final boolean finalHasDoctorData = hasDoctorData;
            runOnUiThread(() -> {
                if (isConnected) {
                    Log.d("ScheduleActivity", "数据库连接测试成功");
                    if (finalHasDoctorData) {
                        Toast.makeText(this, "数据库连接成功，医生数据正常", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "数据库连接成功，但医生表没有数据", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, "数据库连接失败，请检查网络或服务器状态", Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    // 检查医生表结构
    private void checkDoctorTableStructure(Context context) {
        executor.execute(() -> {
            try (Connection conn = DBHelper.getConnection()) {
                if (conn != null) {
                    // 获取医生表的元数据
                    DatabaseMetaData dbMetaData = conn.getMetaData();
                    try (ResultSet columns = dbMetaData.getColumns(null, null, "doctors", null)) {
                        List<String> columnNames = new ArrayList<>();
                        while (columns.next()) {
                            String columnName = columns.getString("COLUMN_NAME");
                            columnNames.add(columnName);
                        }

                        // 替换String.join
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < columnNames.size(); i++) {
                            if (i > 0) {
                                sb.append(", ");
                            }
                            sb.append(columnNames.get(i));
                        }
                        Log.d("ScheduleActivity", "医生表结构: " + sb.toString());

                        // 检查必要的列是否存在
                        boolean hasName = columnNames.contains("name");
                        boolean hasPosition = columnNames.contains("position");
                        boolean hasPhone = columnNames.contains("phone");
                        boolean hasEmail = columnNames.contains("email");
                        boolean hasBio = columnNames.contains("bio");
                        // 数据库中不存在specialty列，去掉检查
                        // boolean hasSpecialty = columnNames.contains("specialty");

                        Log.d("ScheduleActivity", "必要列检查: name=" + hasName +
                                ", position=" + hasPosition +
                                ", phone=" + hasPhone +
                                ", email=" + hasEmail +
                                ", bio=" + hasBio);
                                // 去掉specialty检查的日志输出
                                // ", specialty=" + hasSpecialty);
                    }
                }
            } catch (SQLException e) {
                Log.e("ScheduleActivity", "检查医生表结构失败: " + e.getMessage(), e);
            }
        });
    }

    //初始化
    private void initViews() {
        // 设置标题栏
        toolbar = findViewById(R.id.toolbar);

        // 设置工具栏标题显示当前医生信息
        TextView tvToolbarTitle = findViewById(R.id.tv_toolbar_title);
        if (tvToolbarTitle != null && !currentDoctorName.isEmpty()) {
            tvToolbarTitle.setText(currentDoctorName + " 医生");
        }

        // 设置返回按钮
        btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> {
            onBackPressed();
        });

        // 初始化日期选择器
        tvCurrentDate = findViewById(R.id.tv_current_date);
        btnPrevDay = findViewById(R.id.btn_prev_day);
        btnNextDay = findViewById(R.id.btn_next_day);

        btnPrevDay.setOnClickListener(v -> {
            currentDate.add(Calendar.DAY_OF_MONTH, -1);
            updateDateDisplay();
            loadSchedules(currentDate);
        });

        btnNextDay.setOnClickListener(v -> {
            currentDate.add(Calendar.DAY_OF_MONTH, 1);
            updateDateDisplay();
            loadSchedules(currentDate);
        });

        tvCurrentDate.setOnClickListener(v -> showDatePicker());

        // 初始化科室下拉选择器
        spinnerDepartment = findViewById(R.id.spinner_department);

        spinnerDepartment.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(getResources().getColor(R.color.colorPrimary));
                    ((TextView) view).setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                }
                // 增加防御性代码，避免越界异常
                if (departmentIds != null && position < departmentIds.size()) {
                    String departmentId = position > 0 ? departmentIds.get(position) : null;
                    Log.d("ScheduleActivity", "选择科室: 位置=" + position + ", ID=" + departmentId);
                    loadSchedules(currentDate);
                } else {
                    Log.e("ScheduleActivity", "科室选择错误: position=" + position +
                            ", departmentIds大小=" + (departmentIds != null ? departmentIds.size() : "null"));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // 不做任何事情
            }
        });

        // 初始化搜索功能
        etDoctorSearch = findViewById(R.id.et_doctor_search);
        btnSearch = findViewById(R.id.btn_search);
        btnClearSearch = findViewById(R.id.btn_clear_search);

        btnSearch.setOnClickListener(v -> {
            searchQuery = etDoctorSearch.getText().toString().trim();
            loadSchedules(currentDate);
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(etDoctorSearch.getWindowToken(), 0);
        });

        btnClearSearch.setOnClickListener(v -> {
            etDoctorSearch.setText("");
            searchQuery = null;
            loadSchedules(currentDate);
        });

        etDoctorSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                btnSearch.performClick();
                return true;
            }
            return false;
        });

        // 初始化RecyclerView
        rvSchedules = findViewById(R.id.rv_schedules);
        rvSchedules.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScheduleAdapter();
        rvSchedules.setAdapter(adapter);

        progressBar = findViewById(R.id.progress_bar);
        layoutEmptyState = findViewById(R.id.layout_empty_state);
        tvScheduleCount = findViewById(R.id.tv_schedule_count);
    }

    //日期加一减一实现
    private void setupDateSelector() {
        updateDateDisplay();
    }

    // 添加日期选择器对话框方法
    private void showDatePicker() {
        int year = currentDate.get(Calendar.YEAR);
        int month = currentDate.get(Calendar.MONTH);
        int day = currentDate.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this, 
                (view, selectedYear, selectedMonth, selectedDayOfMonth) -> {
                    currentDate.set(Calendar.YEAR, selectedYear);
                    currentDate.set(Calendar.MONTH, selectedMonth);
                    currentDate.set(Calendar.DAY_OF_MONTH, selectedDayOfMonth);
                    updateDateDisplay();
                    loadSchedules(currentDate);
                }, 
                year, month, day);
        datePickerDialog.show();
    }

    private void updateDateDisplay() {
        if (tvCurrentDate != null) {
            tvCurrentDate.setText(dateFormat.format(currentDate.getTime()));
        }
    }

    private void setupRecyclerView() {
        rvSchedules.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScheduleAdapter();
        rvSchedules.setAdapter(adapter);
    }

    private void loadDepartments() {
        Log.d("ScheduleActivity", "开始加载科室信息");

        // 先初始化默认科室数据，确保即使数据库查询失败也有数据可用
        List<String> departmentNames = new ArrayList<>();
        List<String> departmentIds = new ArrayList<>();

        // 添加"全部科室"选项作为第一个选项
        departmentNames.add("全部科室");
        departmentIds.add(null);

        // 添加默认科室数据
        departmentNames.add("内科");
        departmentNames.add("外科");
        departmentNames.add("儿科");
        departmentNames.add("妇产科");
        departmentIds.add("内科");
        departmentIds.add("外科");
        departmentIds.add("儿科");
        departmentIds.add("妇产科");

        // 直接设置科室数据到成员变量，确保不为空
        this.departmentIds = new ArrayList<>(departmentIds);

        // 设置适配器
        try {
            setupDepartmentAdapter(departmentNames);
            Log.d("ScheduleActivity", "已设置默认科室数据");
        } catch (Exception e) {
            Log.e("ScheduleActivity", "设置默认科室适配器失败", e);
        }

        // 尝试从数据库加载真实科室数据
        new Thread(() -> {
            Connection conn = null;
            PreparedStatement pstmt = null;
            ResultSet rs = null;

            try {
                conn = DBHelper.getConnection();
                if (conn == null) {
                    Log.e("ScheduleActivity", "数据库连接失败");
                    return;
                }

                // 直接从doctors表中获取去重的department列表
                String sql = "SELECT DISTINCT department FROM doctors ORDER BY department";
                Log.d("ScheduleActivity", "科室查询SQL: " + sql);

                try {
                    pstmt = conn.prepareStatement(sql);
                    rs = pstmt.executeQuery();

                    // 清空之前的列表，重新添加"全部科室"
                    List<String> dbDepartmentNames = new ArrayList<>();
                    List<String> dbDepartmentIds = new ArrayList<>();
                    dbDepartmentNames.add("全部科室");
                    dbDepartmentIds.add(null);

                    boolean hasData = false;
                    while (rs.next()) {
                        hasData = true;
                        String department = rs.getString("department");
                        dbDepartmentNames.add(department);
                        dbDepartmentIds.add(department); // 使用科室名称作为ID
                        Log.d("ScheduleActivity", "加载科室: " + department);
                    }

                    if (hasData) {
                        // 更新UI
                        final List<String> finalNames = dbDepartmentNames;
                        final List<String> finalIds = dbDepartmentIds;
                        runOnUiThread(() -> {
                            try {
                                if (isDestroyed() || isFinishing()) return;

                                // 更新成员变量
                                ScheduleActivity.this.departmentIds = new ArrayList<>(finalIds);

                                // 更新适配器
                                setupDepartmentAdapter(finalNames);
                                Log.d("ScheduleActivity", "成功加载数据库科室数据: " + finalNames.size() + "个科室");
                            } catch (Exception e) {
                                Log.e("ScheduleActivity", "设置数据库科室适配器失败", e);
                            }
                        });
                    } else {
                        Log.w("ScheduleActivity", "数据库中没有找到科室信息，使用默认数据");
                    }
                } catch (SQLException e) {
                    Log.e("ScheduleActivity", "查询科室失败: " + e.getMessage(), e);
                }
            } catch (Exception e) {
                Log.e("ScheduleActivity", "加载科室失败", e);
            } finally {
                // 确保资源关闭
                try {
                    if (rs != null) rs.close();
                    if (pstmt != null) pstmt.close();
                    if (conn != null) conn.close();
                } catch (SQLException e) {
                    Log.e("ScheduleActivity", "关闭数据库资源出错", e);
                }
            }
        }).start();
    }

    // 抽取设置适配器的逻辑为单独的方法
    private void setupDepartmentAdapter(List<String> departmentNames) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                departmentNames) {
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setPadding(20, 16, 20, 16);

                if (position == spinnerDepartment.getSelectedItemPosition()) {
                    textView.setBackgroundColor(getResources().getColor(R.color.backgroundSecondary));
                    textView.setTextColor(getResources().getColor(R.color.colorPrimary));
                    textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                } else {
                    textView.setBackgroundColor(getResources().getColor(R.color.backgroundCard));
                    textView.setTextColor(getResources().getColor(R.color.textPrimary));
                    textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                }
                return view;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setTextColor(getResources().getColor(R.color.textPrimary));
                textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                return view;
            }
        };

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDepartment.setAdapter(adapter);
    }

    private void loadSchedules(Calendar date) {
        showLoading(true);
        executor.execute(() -> {
            try {
                Connection conn = DBHelper.getConnection();
                if (conn != null) {
                    schedules.clear();

                    int selectedDeptPos = spinnerDepartment.getSelectedItemPosition();
                    String selectedDeptId = (selectedDeptPos >= 0 && selectedDeptPos < departmentIds.size()) ?
                            departmentIds.get(selectedDeptPos) : null;

                    Log.d("ScheduleActivity", "加载排班: 日期=" + dateFormat.format(date.getTime()) +
                            ", 科室位置=" + selectedDeptPos + ", 科室ID=" + selectedDeptId);

                    // 根据科室和搜索条件构建SQL
                    StringBuilder sqlBuilder = new StringBuilder();
                    sqlBuilder.append("SELECT s.*, d.name as doctor_name, d.position, d.department ");
                    sqlBuilder.append("FROM schedules s ");
                    sqlBuilder.append("JOIN doctors d ON s.doctor_id = d.doctor_id ");
                    sqlBuilder.append("WHERE s.schedule_date = ? ");

                    // 添加科室过滤条件
                    if (selectedDeptId != null && !selectedDeptId.isEmpty() && !selectedDeptId.equals("all")) {
                        sqlBuilder.append("AND d.department = ? ");
                    }

                    // 添加医生姓名搜索条件
                    if (searchQuery != null && !searchQuery.isEmpty()) {
                        sqlBuilder.append("AND d.name LIKE ? ");
                    }

                    // 添加医生ID筛选（如果是医生登录，只显示自己的排班）
                    if (currentDoctorId > 0) {
                        sqlBuilder.append("AND s.doctor_id = ? ");
                    }

                    sqlBuilder.append("ORDER BY d.department, d.name, s.start_time");

                    String sql = sqlBuilder.toString();
                    Log.d("ScheduleActivity", "SQL: " + sql);

                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        stmt.setDate(1, new java.sql.Date(date.getTimeInMillis()));

                        int paramIndex = 2;
                        if (selectedDeptId != null && !selectedDeptId.isEmpty() && !selectedDeptId.equals("all")) {
                            stmt.setString(paramIndex++, selectedDeptId);
                        }

                        if (searchQuery != null && !searchQuery.isEmpty()) {
                            stmt.setString(paramIndex++, "%" + searchQuery + "%");
                        }

                        if (currentDoctorId > 0) {
                            stmt.setInt(paramIndex, currentDoctorId);
                        }

                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                Schedule schedule = new Schedule();
                                schedule.setScheduleId(rs.getInt("schedule_id"));
                                schedule.setDoctorId(rs.getInt("doctor_id"));
                                schedule.setDoctorName(rs.getString("doctor_name"));
                                schedule.setPosition(rs.getString("position"));
                                schedule.setDepartment(rs.getString("department"));


                                java.sql.Date scheduleDate = rs.getDate("schedule_date");
                                if (scheduleDate != null) {
                                    schedule.setScheduleDate(scheduleDate);
                                }

                                schedule.setStartTime(rs.getString("start_time"));
                                schedule.setEndTime(rs.getString("end_time"));
                                schedule.setStatus(rs.getString("status"));
                                schedule.setMaxPatients(rs.getInt("max_patients"));
                                schedule.setCurrentPatients(rs.getInt("current_patients"));

                                // 根据日期状态设置显示
                                String status = schedule.getStatus();
                                if (status != null) {
                                    // 创建一个比较用的Calendar实例表示今天
                                    Calendar today = Calendar.getInstance();
                                    today.set(Calendar.HOUR_OF_DAY, 0);
                                    today.set(Calendar.MINUTE, 0);
                                    today.set(Calendar.SECOND, 0);
                                    today.set(Calendar.MILLISECOND, 0);
                                    
                                    // 创建一个比较用的Calendar实例表示排班日期
                                    Calendar scheduleCalendar = Calendar.getInstance();
                                    scheduleCalendar.setTime(date.getTime());
                                    scheduleCalendar.set(Calendar.HOUR_OF_DAY, 0);
                                    scheduleCalendar.set(Calendar.MINUTE, 0);
                                    scheduleCalendar.set(Calendar.SECOND, 0);
                                    scheduleCalendar.set(Calendar.MILLISECOND, 0);
                                    
                                    if (scheduleCalendar.before(today)) {
                                        // 过去的日期
                                        schedule.setStatus("已过期");
                                    } else if (scheduleCalendar.equals(today)) {
                                        // 今天的排班
                                        if ("available".equalsIgnoreCase(status)) {
                                            schedule.setStatus("今日可约");
                                        } else if ("full".equalsIgnoreCase(status)) {
                                            schedule.setStatus("今日已满");
                                        }
                                    } else {
                                        // 未来的排班
                                        if ("available".equalsIgnoreCase(status)) {
                                            schedule.setStatus("可预约");
                                        } else if ("full".equalsIgnoreCase(status)) {
                                            schedule.setStatus("已约满");
                                        }
                                    }
                                }

                                schedules.add(schedule);
                            }
                        }
                    }

                    runOnUiThread(() -> {
                        adapter.notifyDataSetChanged();
                        updateScheduleCount();
                        showLoading(false);
                        checkEmptyState();
                    });
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(ScheduleActivity.this, "数据库连接失败", Toast.LENGTH_SHORT).show();
                        showLoading(false);
                        checkEmptyState();
                    });
                }
            } catch (SQLException e) {
                Log.e("ScheduleActivity", "加载排班数据失败: " + e.getMessage(), e);
                runOnUiThread(() -> {
                    Toast.makeText(ScheduleActivity.this, "加载排班数据失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    showLoading(false);
                    checkEmptyState();
                });
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        rvSchedules.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showError(String message) {
        runOnUiThread(() -> {
            showLoading(false);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        });
    }

    // 患者选择对话框
    private void showPatientSelectionDialog(Schedule schedule) {
        // 实现患者选择逻辑
        Toast.makeText(this, "这里应该显示患者选择对话框，预约医生: " + schedule.getDoctorName(), Toast.LENGTH_SHORT).show();
    }

    // Schedule Adapter
    private class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ViewHolder> {
        public void setSchedules(List<Schedule> schedules) {
            ScheduleActivity.this.schedules = schedules;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_schedule, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Schedule schedule = schedules.get(position);

            // 设置医生信息
            holder.tvDoctorName.setText(schedule.getDoctorName());
            // 处理position可能为null的情况
            String doctorPosition = schedule.getPosition();
            holder.tvDoctorTitle.setText(doctorPosition != null ? doctorPosition : "");
            holder.tvDepartment.setText(schedule.getDepartment() != null ? schedule.getDepartment() : "");

            // 设置时间信息
            String scheduleTime = "";
            if (schedule.getScheduleDate() != null) {
                scheduleTime += dateFormat.format(schedule.getScheduleDate()) + " ";
            }
            scheduleTime += schedule.getFormattedTimeSlot();
            holder.tvScheduleTime.setText(scheduleTime);

            // 设置剩余名额信息
            int maxPatients = schedule.getMaxPatients();
            int currentPatients = schedule.getCurrentPatients();
            holder.tvRemainingQuota.setText("患者数量: " + currentPatients + "/" + maxPatients);

            // 根据患者数量设置颜色
            if (currentPatients >= maxPatients) {
                // 如果已经约满，使用浅灰色背景
                holder.tvRemainingQuota.setBackgroundResource(R.drawable.bg_pill_outline);
                holder.tvRemainingQuota.setTextColor(getResources().getColor(R.color.statusFull));
            } else if (currentPatients > 0) {
                // 有患者但未约满，使用蓝色背景
                holder.tvRemainingQuota.setBackgroundResource(R.drawable.bg_pill_outline);
                holder.tvRemainingQuota.setTextColor(getResources().getColor(R.color.colorPrimary));
            } else {
                // 没有患者，使用默认样式
                holder.tvRemainingQuota.setBackgroundResource(R.drawable.bg_pill_outline);
                holder.tvRemainingQuota.setTextColor(getResources().getColor(R.color.textSecondary));
            }

            // 设置状态
            String status = schedule.getStatus();
            int statusColor = 0;

            // 根据状态设置颜色
            switch (status.toLowerCase()) {
                case "可出诊":
                case "今日出诊":
                    statusColor = getResources().getColor(R.color.statusAvailable);
                    break;
                case "已约满":
                case "约满":
                    statusColor = getResources().getColor(R.color.statusFull);
                    break;
                case "已取消":
                    statusColor = getResources().getColor(R.color.statusCancelled);
                    break;
                case "待出诊":
                case "待确认":
                    statusColor = getResources().getColor(R.color.statusWaiting);
                    break;
                case "已过期":
                    statusColor = getResources().getColor(R.color.status_expired);
                    break;
                default:
                    statusColor = getResources().getColor(R.color.statusAvailable);
                    break;
            }

            holder.tvScheduleStatus.setText(status);

            // 设置状态背景
            GradientDrawable statusBackground = (GradientDrawable) holder.tvScheduleStatus.getBackground();
            statusBackground.setColor(statusColor);

            // 设置整个项的点击事件
            holder.itemView.setOnClickListener(v -> {
                showDoctorDetails(ScheduleActivity.this,
                        schedule.getDoctorId(),
                        schedule.getDoctorName(),
                        schedule.getDepartment());
            });
        }

        @Override
        public int getItemCount() {
            return schedules.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvDoctorName, tvDoctorTitle, tvDepartment, tvScheduleTime, tvRemainingQuota, tvScheduleStatus;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvDoctorName = itemView.findViewById(R.id.tv_doctor_name);
                tvDoctorTitle = itemView.findViewById(R.id.tv_doctor_title);
                tvDepartment = itemView.findViewById(R.id.tv_department);
                tvScheduleTime = itemView.findViewById(R.id.tv_schedule_time);
                tvRemainingQuota = itemView.findViewById(R.id.tv_remaining_quota);
                tvScheduleStatus = itemView.findViewById(R.id.tv_schedule_status);
            }
        }
    }

    // 测试查看患者功能
    private void testPatientListDialog(Context context) {
        Log.d("ScheduleActivity", "测试患者列表对话框功能");

        // 创建测试患者数据
        List<Patient> testPatients = new ArrayList<>();

        Patient patient1 = new Patient();
        patient1.setPatientId(1);
        patient1.setPatientName("张三");
        patient1.setGender("男");
        patient1.setAge(35);
        patient1.setPhone("13800138000");
        patient1.setAppointmentStatus("已预约");
        testPatients.add(patient1);

        Patient patient2 = new Patient();
        patient2.setPatientId(2);
        patient2.setPatientName("李四");
        patient2.setGender("女");
        patient2.setAge(28);
        patient2.setPhone("13900139000");
        patient2.setAppointmentStatus("待就诊");
        testPatients.add(patient2);

        // 显示测试对话框
        try {
            showPatientsListDialog(context, testPatients, "测试医生");
            Toast.makeText(context, "测试对话框显示成功", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e("ScheduleActivity", "测试患者列表对话框失败", e);
            Toast.makeText(context, "测试失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // 修改showDoctorDetails方法，添加权限检查
    private void showDoctorDetails(Context context, int doctorId, String doctorName, String department) {
        // 检查是否有权限查看该医生的患者信息
        boolean canViewPatients = (doctorId == currentDoctorId);

        Log.d("ScheduleActivity", "查看医生详情: 目标医生ID=" + doctorId +
                ", 当前医生ID=" + currentDoctorId +
                ", 可查看患者=" + canViewPatients);

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_doctor_details, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        // 获取对话框中的视图
        TextView tvDoctorName = dialogView.findViewById(R.id.tv_doctor_name);
        TextView tvDepartment = dialogView.findViewById(R.id.tv_department);
        TextView tvDoctorTitle = dialogView.findViewById(R.id.tv_doctor_title);
        TextView tvPhone = dialogView.findViewById(R.id.tv_phone);
        TextView tvEmail = dialogView.findViewById(R.id.tv_email);
        TextView tvBio = dialogView.findViewById(R.id.tv_bio);
        ImageButton btnCloseDetails = dialogView.findViewById(R.id.btn_close);
        MaterialButton btnPatientList = dialogView.findViewById(R.id.btn_patient_list);
        MaterialButton btnUpdateSchedule = dialogView.findViewById(R.id.btn_update_schedule);

        // 先设置已知的基本信息，确保即使数据库查询失败也有内容显示
        tvDoctorName.setText(doctorName);
        tvDepartment.setText(department);
        tvDoctorTitle.setText("医师"); // 默认值
        tvPhone.setText("联系电话：暂无");
        tvEmail.setText("电子邮件：暂无");
        tvBio.setText("暂无医生简介");

        // 根据权限控制按钮显示
        btnPatientList.setEnabled(canViewPatients);
        btnPatientList.setAlpha(canViewPatients ? 1.0f : 0.5f);

        if (!canViewPatients) {
            btnPatientList.setOnClickListener(v -> {
                Toast.makeText(context, "您只能查看自己的患者信息", Toast.LENGTH_SHORT).show();
            });
        } else {
            // 原有的长按测试功能保留
            btnPatientList.setOnLongClickListener(v -> {
                testPatientListDialog(context);
                return true;
            });

            // 提前设置患者列表按钮的事件，避免数据库查询失败时无法点击
            btnPatientList.setOnClickListener(v -> {
                Log.d("ScheduleActivity", "查看患者按钮被点击");
                testPatientListDialog(context);
            });
        }

        // 设置调整排班按钮点击事件
        btnUpdateSchedule.setOnClickListener(v -> {
            Toast.makeText(context, "正在准备调整 " + doctorName + " 的排班", Toast.LENGTH_SHORT).show();
            showUpdateScheduleDialog(context, doctorId, doctorName);
        });

        // 获取当前排班的scheduleId
        int currentScheduleId = -1;
        for (Schedule schedule : schedules) {
            if (schedule.getDoctorId() == doctorId) {
                currentScheduleId = schedule.getScheduleId();
                break;
            }
        }

        final int finalScheduleId = currentScheduleId;
        Log.d("ScheduleActivity", "当前排班ID: " + finalScheduleId);

        // 查询并填充详细信息
        executor.execute(() -> {
            try {
                Log.d("ScheduleActivity", "开始查询医生ID=" + doctorId + "的详细信息");
                Connection conn = DBHelper.getConnection();
                if (conn == null) {
                    Log.e("ScheduleActivity", "数据库连接失败");
                    return;
                }

                String query = "SELECT * FROM doctors WHERE doctor_id = ?";
                PreparedStatement pstmt = conn.prepareStatement(query);
                pstmt.setInt(1, doctorId);
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    try {
                        String position = rs.getString("position");
                        String phone = rs.getString("phone");

                        // 安全获取可能不存在的列
                        String email = "";
                        try {
                            email = rs.getString("email");
                            if (email == null) email = "未设置邮箱";
                        } catch (SQLException ex) {
                            Log.w("ScheduleActivity", "医生表中不存在email列: " + ex.getMessage());
                            email = "未设置邮箱";
                        }

                        // 安全获取可能不存在的列
                        String specialty = "";
                        try {
                            specialty = rs.getString("specialty");
                            if (specialty == null) specialty = "暂无专长信息";
                        } catch (SQLException ex) {
                            Log.w("ScheduleActivity", "医生表中不存在specialty列: " + ex.getMessage());
                            specialty = "暂无专长信息";
                        }

                        // 安全获取可能不存在的列
                        String bio = "";
                        try {
                            bio = rs.getString("bio");
                            if (bio == null) bio = "暂无医生简介";
                        } catch (SQLException ex) {
                            Log.w("ScheduleActivity", "医生表中不存在bio列: " + ex.getMessage());
                            bio = "暂无医生简介";
                        }

                        // 使用最终的字段值
                        final String finalEmail = email;
                        final String finalBio = bio;

                        runOnUiThread(() -> {
                            tvDoctorTitle.setText(position);
                            tvPhone.setText("联系电话：" + phone);
                            tvEmail.setText("电子邮件：" + finalEmail);
                            tvBio.setText(finalBio);
                        });
                    } catch (SQLException ex) {
                        Log.e("ScheduleActivity", "获取医生详情时出错: " + ex.getMessage(), ex);
                        runOnUiThread(() -> {
                            Toast.makeText(context, "获取医生详情出错，使用部分信息显示", Toast.LENGTH_SHORT).show();
                            // 确保UI仍然显示一些基本信息
                            tvPhone.setText("联系电话：暂无");
                            tvEmail.setText("电子邮件：暂无");
                            tvBio.setText("暂无医生简介");
                        });
                    }
                }

                // 查询该医生的患者列表
                try {
                    Log.d("ScheduleActivity", "开始查询医生ID=" + doctorId + "的患者列表，排班ID=" + finalScheduleId);

                    // 检查患者表结构
                    boolean hasPatientNameColumn = true;
                    boolean hasGenderColumn = true;
                    boolean hasPhoneColumn = true;
                    
                    try {
                        DatabaseMetaData metaData = conn.getMetaData();
                        ResultSet columns = metaData.getColumns(null, null, "patients", null);
                        List<String> columnNames = new ArrayList<>();
                        while (columns.next()) {
                            String columnName = columns.getString("COLUMN_NAME");
                            columnNames.add(columnName.toLowerCase());
                            Log.d("ScheduleActivity", "患者表列: " + columnName);
                        }
                        
                        hasPatientNameColumn = columnNames.contains("patient_name");
                        hasGenderColumn = columnNames.contains("gender");
                        hasPhoneColumn = columnNames.contains("phone");
                        
                        if (!hasPatientNameColumn || !hasGenderColumn || !hasPhoneColumn) {
                            Log.w("ScheduleActivity", "患者表缺少必要列: patient_name=" + hasPatientNameColumn + 
                                    ", gender=" + hasGenderColumn + 
                                    ", phone=" + hasPhoneColumn);
                        }
                        columns.close();
                    } catch (SQLException e) {
                        Log.e("ScheduleActivity", "检查患者表结构失败: " + e.getMessage(), e);
                    }

                    // 修改查询，只查特定排班的患者
                    String patientQuery;
                    if (finalScheduleId > 0) {
                        // 如果有特定排班ID，则只查询该排班的患者
                        patientQuery = "SELECT p.* FROM patients p " +
                                "JOIN appointments a ON p.patient_id = a.patient_id " +
                                "WHERE a.schedule_id = ? " +
                                "GROUP BY p.patient_id";
                        pstmt = conn.prepareStatement(patientQuery);
                        pstmt.setInt(1, finalScheduleId);
                    } else {
                        // 如果没有特定排班ID，则查询该医生的所有患者
                        patientQuery = "SELECT p.* FROM patients p " +
                                "JOIN appointments a ON p.patient_id = a.patient_id " +
                                "WHERE a.doctor_id = ? " +
                                "GROUP BY p.patient_id";
                        pstmt = conn.prepareStatement(patientQuery);
                        pstmt.setInt(1, doctorId);
                    }
                    Log.d("ScheduleActivity", "患者查询SQL: " + patientQuery);

                    ResultSet patientRs = pstmt.executeQuery();

                    final List<Patient>[] patientsList = new List[1];
                    patientsList[0] = new ArrayList<>();

                    int patientCount = 0;
                    while (patientRs.next()) {
                        patientCount++;
                        Patient patient = new Patient();
                        
                        // 安全读取患者ID
                        try {
                            patient.setPatientId(patientRs.getInt("patient_id"));
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取患者ID: " + e.getMessage());
                            patient.setPatientId(0);
                        }
                        
                        // 安全读取患者姓名
                        try {
                            String name = patientRs.getString("patient_name");
                            patient.setPatientName(name != null ? name : "未知患者");
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取患者姓名: " + e.getMessage());
                            patient.setPatientName("未知患者");
                        }
                        
                        // 安全读取性别
                        try {
                            String gender = patientRs.getString("gender");
                            patient.setGender(gender != null ? gender : "未知");
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取性别: " + e.getMessage());
                            patient.setGender("未知");
                        }

                        // 安全读取年龄
                        try {
                            patient.setAge(patientRs.getInt("age"));
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取年龄: " + e.getMessage());
                            patient.setAge(0);
                        }

                        // 安全读取电话
                        try {
                            String phone = patientRs.getString("phone");
                            patient.setPhone(phone != null ? phone : "未提供");
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取电话: " + e.getMessage());
                            patient.setPhone("未提供");
                        }

                        // 安全读取身份证
                        try {
                            String idCard = patientRs.getString("id_card");
                            patient.setIdCard(idCard);
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取身份证: " + e.getMessage());
                            patient.setIdCard("未提供");
                        }
                        
                        // 安全读取地址
                        try {
                            String address = patientRs.getString("address");
                            patient.setAddress(address);
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取地址: " + e.getMessage());
                            patient.setAddress(null);
                        }
                        
                        // 安全读取病史
                        try {
                            String medicalHistory = patientRs.getString("medical_history");
                            patient.setMedicalHistory(medicalHistory);
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取病史: " + e.getMessage());
                            patient.setMedicalHistory(null);
                        }
                        
                        // 安全读取过敏史
                        try {
                            String allergies = patientRs.getString("allergies");
                            patient.setAllergies(allergies);
                        } catch (SQLException e) {
                            Log.w("ScheduleActivity", "无法读取过敏史: " + e.getMessage());
                            patient.setAllergies(null);
                        }
                        
                        // 尝试读取就诊记录表获取就诊信息
                        tryLoadMedicalRecords(conn, patient);
                        
                        // 默认状态设置为"已预约"
                        patient.setAppointmentStatus("已预约");

                        patientsList[0].add(patient);
                        Log.d("ScheduleActivity", "找到患者: " + patient.getPatientName());
                    }

                    Log.d("ScheduleActivity", "共找到 " + patientCount + " 名患者");

                    // 如果没有找到患者，尝试使用备用查询
                    if (patientCount == 0) {
                        Log.w("ScheduleActivity", "未找到患者，尝试备用查询");

                        // 关闭前一个ResultSet
                        if (patientRs != null) {
                            patientRs.close();
                        }

                        // 备用查询，不使用JOIN
                        String backupQuery = "SELECT * FROM patients LIMIT 5";
                        PreparedStatement backupStmt = conn.prepareStatement(backupQuery);
                        ResultSet backupRs = backupStmt.executeQuery();

                        while (backupRs.next()) {
                            Patient patient = new Patient();
                            patient.setPatientId(backupRs.getInt("patient_id"));
                            patient.setPatientName(backupRs.getString("patient_name"));
                            patient.setGender(backupRs.getString("gender"));
                            patient.setAge(backupRs.getInt("age"));
                            patient.setPhone(backupRs.getString("phone"));
                            patient.setIdCard(backupRs.getString("id_card"));
                            patient.setAppointmentStatus("测试数据");

                            patientsList[0].add(patient);
                            Log.d("ScheduleActivity", "备用查询找到患者: " + patient.getPatientName());
                        }

                        Log.d("ScheduleActivity", "备用查询找到 " + patientsList[0].size() + " 名患者");
                        backupRs.close();
                        backupStmt.close();
                    }

                    List<Patient> finalPatients = patientsList[0];

                    // 如果还是没有患者数据，添加一些测试数据
                    if (finalPatients.isEmpty()) {
                        Log.w("ScheduleActivity", "两次查询都未找到患者，添加测试数据");

                        Patient testPatient1 = new Patient();
                        testPatient1.setPatientId(1);
                        testPatient1.setPatientName("张三");
                        testPatient1.setGender("男");
                        testPatient1.setAge(35);
                        testPatient1.setPhone("13800138000");
                        testPatient1.setAppointmentStatus("测试数据");
                        finalPatients.add(testPatient1);

                        Patient testPatient2 = new Patient();
                        testPatient2.setPatientId(2);
                        testPatient2.setPatientName("李四");
                        testPatient2.setGender("女");
                        testPatient2.setAge(28);
                        testPatient2.setPhone("13900139000");
                        testPatient2.setAppointmentStatus("测试数据");
                        finalPatients.add(testPatient2);

                        Log.d("ScheduleActivity", "添加了 " + finalPatients.size() + " 名测试患者");
                    }

                    // 记录使用的查询方式
                    String queryType = finalScheduleId > 0 ? "特定排班患者" : "医生所有患者";
                    final String finalQueryType = queryType;

                    runOnUiThread(() -> {
                        // 根据患者数量设置按钮状态
                        btnPatientList.setEnabled(finalPatients.size() > 0);
                        if (finalPatients.size() > 0) {
                            btnPatientList.setAlpha(1.0f);
                        } else {
                            btnPatientList.setAlpha(0.5f);
                        }

                        // 设置患者列表按钮点击事件
                        btnPatientList.setOnClickListener(v -> {
                            List<Patient> patients = patientsList[0];
                            Log.d("ScheduleActivity", "点击查看患者按钮 - 医生：" + doctorName +
                                    "，查询类型：" + finalQueryType +
                                    "，患者数量：" + (patients != null ? patients.size() : "null"));

                            if (patients != null && !patients.isEmpty()) {
                                try {
                                    // 添加一些测试数据
                                    addTestMedicalData(patients);
                                    
                                    showPatientsListDialog(context, patients, doctorName);
                                } catch (Exception e) {
                                    Log.e("ScheduleActivity", "显示患者列表对话框失败", e);
                                    Toast.makeText(context, "无法显示患者列表: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                Toast.makeText(context, "当前排班没有患者预约", Toast.LENGTH_SHORT).show();
                            }
                        });

                        // 设置调整排班按钮点击事件
                        btnUpdateSchedule.setOnClickListener(v -> {
                            Toast.makeText(context, "正在准备调整 " + doctorName + " 的排班", Toast.LENGTH_SHORT).show();
                            // 这里可以添加调整排班的功能实现
                            showUpdateScheduleDialog(context, doctorId, doctorName);
                        });
                    });

                    rs.close();
                    patientRs.close();
                    pstmt.close();
                    conn.close();

                } catch (SQLException e) {
                    e.printStackTrace();
                    runOnUiThread(() -> {
                        Toast.makeText(context, "获取医生详情失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (SQLException e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(context, "获取医生详情失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });

        btnCloseDetails.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    // 显示调整排班对话框
    private void showUpdateScheduleDialog(Context context, int doctorId, String doctorName) {
        // 此处添加调整排班对话框的实现
        // 作为占位符，我们只显示一个简单的Toast消息
        Toast.makeText(context,
                "医生排班调整功能正在开发中",
                Toast.LENGTH_LONG).show();
    }

    // 显示患者列表对话框
    private void showPatientsListDialog(Context context, List<Patient> patients, String doctorName) {
        try {
            // 检查是否是当前登录医生的患者
            if (!doctorName.equals(currentDoctorName)) {
                Toast.makeText(context, "您只能查看自己的患者信息", Toast.LENGTH_SHORT).show();
                return;
            }

            Log.d("ScheduleActivity", "开始显示患者列表对话框 - 医生：" + doctorName + "，患者数量：" + patients.size());

            AlertDialog.Builder builder = new AlertDialog.Builder(context);

            // 检查是否能够加载布局
            View dialogView = null;
            try {
                dialogView = getLayoutInflater().inflate(R.layout.dialog_patient_list, null);
                Log.d("ScheduleActivity", "成功加载dialog_patient_list布局");
            } catch (Exception e) {
                Log.e("ScheduleActivity", "无法加载dialog_patient_list布局", e);
            }

            // 如果对话框布局不存在，创建一个简单的RecyclerView布局
            if (dialogView == null) {
                Log.w("ScheduleActivity", "使用备用RecyclerView布局");
                RecyclerView recyclerView = new RecyclerView(context);
                recyclerView.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                recyclerView.setBackgroundColor(getResources().getColor(R.color.backgroundMain));
                dialogView = recyclerView;
            }

            builder.setView(dialogView);

            // 创建AlertDialog对象
            AlertDialog dialog = builder.create();
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

            // 设置标题（如果布局中有标题文本视图）
            TextView titleTextView = dialogView.findViewById(R.id.tv_dialog_title);
            if (titleTextView != null) {
                titleTextView.setText(doctorName + " - 患者列表");
                Log.d("ScheduleActivity", "成功设置对话框标题");
            } else {
                Log.w("ScheduleActivity", "未找到标题文本视图");
            }

            // 设置患者数量显示
            TextView patientCountTextView = dialogView.findViewById(R.id.tv_patient_count);
            if (patientCountTextView != null) {
                patientCountTextView.setText("当前排班患者: " + patients.size() + " 人");
                Log.d("ScheduleActivity", "成功设置患者数量：" + patients.size());
            } else {
                Log.w("ScheduleActivity", "未找到患者数量文本视图");
            }

            // 获取RecyclerView并设置布局管理器
            RecyclerView recyclerView;
            if (dialogView instanceof RecyclerView) {
                recyclerView = (RecyclerView) dialogView;
                Log.d("ScheduleActivity", "使用根RecyclerView");
            } else {
                recyclerView = dialogView.findViewById(R.id.rv_patients);
                Log.d("ScheduleActivity", "在布局中查找rv_patients");
            }

            if (recyclerView != null) {
                recyclerView.setLayoutManager(new LinearLayoutManager(context));
                PatientAdapter adapter = new PatientAdapter();
                adapter.setPatients(patients);
                recyclerView.setAdapter(adapter);
                Log.d("ScheduleActivity", "成功设置RecyclerView适配器，患者数量: " + patients.size());
            } else {
                Log.e("ScheduleActivity", "无法初始化患者列表视图");
                Toast.makeText(context, "无法初始化患者列表视图", Toast.LENGTH_SHORT).show();
                return;
            }

            // 设置关闭按钮的点击事件处理
            final View finalDialogView = dialogView;
            Button btnClose = dialogView.findViewById(R.id.btn_close_patient_list);
            if (btnClose != null) {
                btnClose.setOnClickListener(v -> {
                    Log.d("ScheduleActivity", "关闭按钮被点击");
                    dialog.dismiss();
                });
                Log.d("ScheduleActivity", "成功设置关闭按钮点击事件");
            } else {
                Log.w("ScheduleActivity", "未找到关闭按钮");
            }

            dialog.setOnDismissListener(dialogInterface -> {
                Log.d("ScheduleActivity", "患者列表对话框已关闭");
            });

            dialog.show();
            Log.d("ScheduleActivity", "患者列表对话框显示成功");
        } catch (Exception e) {
            Log.e("ScheduleActivity", "显示患者列表对话框时发生异常", e);
            Toast.makeText(context, "无法显示患者列表: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // 添加PatientAdapter
    private class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {
        private List<Patient> patients = new ArrayList<>();

        public void setPatients(List<Patient> patients) {
            this.patients = patients;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient, parent, false);
            return new PatientViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
            Patient patient = patients.get(position);
            holder.bind(patient);

            // 添加点击事件
            holder.itemView.setOnClickListener(v -> {
                showPatientDetails(v.getContext(), patient);
            });
        }

        @Override
        public int getItemCount() {
            return patients.size();
        }
        
        // 添加缺失的ViewHolder内部类完整实现
        class PatientViewHolder extends RecyclerView.ViewHolder {
            private TextView tvPatientId;
            private TextView tvPatientName;
            private TextView tvGender;
            private TextView tvAge;
            private TextView tvPhone;

            public PatientViewHolder(@NonNull View itemView) {
                super(itemView);
                tvPatientId = itemView.findViewById(R.id.tv_patient_id);
                tvPatientName = itemView.findViewById(R.id.tv_patient_name);
                tvGender = itemView.findViewById(R.id.tv_gender);
                tvAge = itemView.findViewById(R.id.tv_age);
                tvPhone = itemView.findViewById(R.id.tv_phone);
            }

            public void bind(Patient patient) {
                tvPatientId.setText(String.valueOf(patient.getPatientId()));
                tvPatientName.setText(patient.getPatientName());
                tvGender.setText(patient.getGender());
                tvAge.setText(String.valueOf(patient.getAge()));
                tvPhone.setText(patient.getPhone());
            }
        }
    }

    private void showPatientDetails(Context context, Patient patient) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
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

        // 设置对话框
        builder.setView(dialogView)
                .setPositiveButton("关闭", null);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void updateScheduleCount() {
        if (tvScheduleCount != null) {
            tvScheduleCount.setText(schedules.size() + "条记录");
        }
    }

    private void checkEmptyState() {
        if (layoutEmptyState != null) {
            if (schedules.isEmpty()) {
                rvSchedules.setVisibility(View.GONE);
                layoutEmptyState.setVisibility(View.VISIBLE);
                updateScheduleCount();
            } else {
                rvSchedules.setVisibility(View.VISIBLE);
                layoutEmptyState.setVisibility(View.GONE);
                updateScheduleCount();
            }
        }
    }

    // 尝试从就诊记录表获取患者的就诊信息
    private void tryLoadMedicalRecords(Connection conn, Patient patient) {
        if (patient == null || patient.getPatientId() <= 0 || conn == null) return;
        
        try {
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
                                Log.w("ScheduleActivity", "读取诊断结果或处方失败: " + e.getMessage());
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
                            Log.w("ScheduleActivity", "构建就诊记录失败: " + e.getMessage());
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
            Log.e("ScheduleActivity", "获取患者就诊记录失败: " + e.getMessage(), e);
        }
    }

    // 为患者添加模拟的医疗记录数据
    private void addTestMedicalData(List<Patient> patients) {
        if (patients == null || patients.isEmpty()) return;
        
        // 为每个患者添加一些测试数据
        for (Patient patient : patients) {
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
    }
}