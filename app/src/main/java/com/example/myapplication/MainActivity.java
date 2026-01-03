package com.example.myapplication;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageButton;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.ChartTouchListener;
import com.github.mikephil.charting.listener.OnChartGestureListener;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.button.MaterialButton;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class MainActivity extends AppCompatActivity {

    private PieChart ageChart;
    private PieChart genderChart;
    private BarChart diseaseChart;
    private ProgressBar progressBar;
    private HorizontalBarChart prescriptionChart;
    private TextView tvDataSummary;
    
    // 添加日期筛选相关控件
    private Button btnStartDate;
    private Button btnEndDate;
    private Spinner spinnerDateRange;
    private Button btnApplyFilter;
    
    // 添加数据源切换按钮
    private MaterialButton btnHospitalData;
    private MaterialButton btnNationalData;
    
    // 添加省份数据相关控件
    private Spinner spinnerADDataType;
    private Spinner spinnerRegion;
    private Button btnViewProvinceData;
    private View nationalADCardView;
    
    // 新增性别疾病发病统计图表
    private BarChart genderIncidenceChart;
    private View genderIncidenceCardView;
    
    // 新增AD及其他痴呆死亡情况图表
    private BarChart mortalityChart;
    private View mortalityCardView;
    
    // 新增AD及其他痴呆患病情况图表
    private BarChart prevalenceChart;
    private View prevalenceCardView;
    
    // 新增AD及其他痴呆YLL情况图表
    private BarChart yllChart;
    private View yllCardView;
    
    // 新增AD及其他痴呆YLD情况图表
    private BarChart yldChart;
    private View yldCardView;
    
    // 新增AD及其他痴呆DALY情况图表
    private BarChart dalyChart;
    private View dalyCardView;
    
    // 日期筛选变量
    private Calendar startDate;
    private Calendar endDate;
    private static final int START_DATE_DIALOG = 1;
    private static final int END_DATE_DIALOG = 2;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private SimpleDateFormat sqlDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    // 数据源标识
    private boolean isHospitalData = true; // 默认显示本院数据
    
    // 添加返回按钮
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        // 添加返回按钮
        addBackButton();
        
        initViews();
        setupCharts();
        setupDataSourceButtons();
        initDateFilter();
        setupDateRangeSpinner();
        setupProvinceDataControls();
        setupADDataTypeSpinner();
        setupRegionSpinner();
        
        // 初始时隐藏全国性别疾病发病统计卡片、死亡情况卡片、患病情况卡片和阿尔茨海默病数据卡片
        genderIncidenceCardView.setVisibility(View.GONE);
        mortalityCardView.setVisibility(View.GONE);
        prevalenceCardView.setVisibility(View.GONE);
        yllCardView.setVisibility(View.GONE);
        yldCardView.setVisibility(View.GONE);
        dalyCardView.setVisibility(View.GONE);
        nationalADCardView.setVisibility(View.GONE);
        
        // 加载统计数据
        loadStatisticsData();
    }
    
    // 添加返回按钮功能
    private void addBackButton() {
        // 直接查找已在布局中添加的返回按钮
        ImageButton btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            // 设置返回按钮点击事件
            btnBack.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish(); // 结束当前Activity，返回上一级
                }
            });
        }
    }

    private void initViews() {
        // 初始化图表和数据摘要组件
        ageChart = findViewById(R.id.ageChart);
        genderChart = findViewById(R.id.genderChart);
        diseaseChart = findViewById(R.id.diseaseChart);
        progressBar = findViewById(R.id.progressBar);
        prescriptionChart = findViewById(R.id.prescriptionChart);
        tvDataSummary = findViewById(R.id.tvDataSummary);
        
        // 初始化日期筛选控件
        btnStartDate = findViewById(R.id.btnStartDate);
        btnEndDate = findViewById(R.id.btnEndDate);
        spinnerDateRange = findViewById(R.id.spinnerDateRange);
        btnApplyFilter = findViewById(R.id.btnApplyFilter);
        
        // 设置数据源按钮变量
        btnHospitalData = findViewById(R.id.btnHospitalData);
        btnNationalData = findViewById(R.id.btnNationalData);
        
        // 初始化全国性别疾病发病统计图表
        genderIncidenceChart = findViewById(R.id.genderIncidenceChart);
        genderIncidenceCardView = findViewById(R.id.genderIncidenceCardView);
        
        // 初始化AD及其他痴呆死亡情况图表
        mortalityChart = findViewById(R.id.mortalityChart);
        mortalityCardView = findViewById(R.id.mortalityCardView);
        
        // 初始化AD及其他痴呆患病情况图表
        prevalenceChart = findViewById(R.id.prevalenceChart);
        prevalenceCardView = findViewById(R.id.prevalenceCardView);
        
        // 初始化AD及其他痴呆YLL情况图表
        yllChart = findViewById(R.id.yllChart);
        yllCardView = findViewById(R.id.yllCardView);
        
        // 初始化AD及其他痴呆YLD情况图表
        yldChart = findViewById(R.id.yldChart);
        yldCardView = findViewById(R.id.yldCardView);
        
        // 初始化AD及其他痴呆DALY情况图表
        dalyChart = findViewById(R.id.dalyChart);
        dalyCardView = findViewById(R.id.dalyCardView);
        
        // 初始化全国阿尔茨海默数据统计组件
        spinnerADDataType = findViewById(R.id.spinnerADDataType);
        spinnerRegion = findViewById(R.id.spinnerRegion);
        btnViewProvinceData = findViewById(R.id.btnViewProvinceData);
        nationalADCardView = findViewById(R.id.nationalADCardView);
        
        // 根据初始数据模式设置日期筛选卡片的可见性
        findViewById(R.id.dateFilterCardView).setVisibility(isHospitalData ? View.VISIBLE : View.GONE);
        
        // 根据初始数据模式设置全国数据相关组件可见性
        genderIncidenceCardView.setVisibility(isHospitalData ? View.GONE : View.VISIBLE);
        mortalityCardView.setVisibility(isHospitalData ? View.GONE : View.VISIBLE);
        prevalenceCardView.setVisibility(isHospitalData ? View.GONE : View.VISIBLE);
        yllCardView.setVisibility(isHospitalData ? View.GONE : View.VISIBLE);
        yldCardView.setVisibility(isHospitalData ? View.GONE : View.VISIBLE);
        dalyCardView.setVisibility(isHospitalData ? View.GONE : View.VISIBLE);
        nationalADCardView.setVisibility(isHospitalData ? View.GONE : View.VISIBLE);
        
        setupProvinceDataControls();
    }
    
    private void initDateFilter() {
        // 初始化日期范围
        startDate = Calendar.getInstance();
        startDate.add(Calendar.MONTH, -1); // 默认开始日期为一个月前
        endDate = Calendar.getInstance();  // 默认结束日期为今天
        
        // 设置日期按钮文本
        updateDateButtonsText();
        
        // 设置日期选择按钮点击事件
        btnStartDate.setOnClickListener(v -> showDatePickerDialog(START_DATE_DIALOG));
        btnEndDate.setOnClickListener(v -> showDatePickerDialog(END_DATE_DIALOG));
        
        // 设置应用筛选按钮点击事件
        btnApplyFilter.setOnClickListener(v -> {
            // 点击应用筛选按钮时重新加载数据
            loadStatisticsData();
            Toast.makeText(MainActivity.this, "正在刷新数据...", Toast.LENGTH_SHORT).show();
        });
        
        // 设置预定义日期范围下拉菜单
        setupDateRangeSpinner();
    }
    
    private void setupDateRangeSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.date_ranges, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDateRange.setAdapter(adapter);
        
        spinnerDateRange.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // 根据选择的预定义范围设置日期
                Calendar now = Calendar.getInstance();
                endDate = (Calendar) now.clone();
                
                switch (position) {
                    case 0: // 全部数据
                        startDate = null;
                        endDate = null;
                        break;
                    case 1: // 最近7天
                        startDate = (Calendar) now.clone();
                        startDate.add(Calendar.DAY_OF_MONTH, -7);
                        break;
                    case 2: // 最近30天
                        startDate = (Calendar) now.clone();
                        startDate.add(Calendar.DAY_OF_MONTH, -30);
                        break;
                    case 3: // 最近3个月
                        startDate = (Calendar) now.clone();
                        startDate.add(Calendar.MONTH, -3);
                        break;
                    case 4: // 最近6个月
                        startDate = (Calendar) now.clone();
                        startDate.add(Calendar.MONTH, -6);
                        break;
                    case 5: // 最近1年
                        startDate = (Calendar) now.clone();
                        startDate.add(Calendar.YEAR, -1);
                        break;
                    case 6: // 自定义
                        // 保持当前选择的日期不变
                        break;
                }
                
                updateDateButtonsText();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // 不做任何处理
            }
        });
    }
    
    private void showDatePickerDialog(final int dialogId) {
        Calendar calendar = (dialogId == START_DATE_DIALOG) ? startDate : endDate;
        if (calendar == null) {
            calendar = Calendar.getInstance();
        }
        
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar selectedDate = Calendar.getInstance();
                    selectedDate.set(year, month, dayOfMonth);
                    
                    if (dialogId == START_DATE_DIALOG) {
                        startDate = selectedDate;
                        if (endDate != null && startDate.after(endDate)) {
                            // 如果开始日期晚于结束日期，将结束日期设为开始日期
                            endDate = (Calendar) startDate.clone();
                        }
                    } else {
                        endDate = selectedDate;
                        if (startDate != null && endDate.before(startDate)) {
                            // 如果结束日期早于开始日期，将开始日期设为结束日期
                            startDate = (Calendar) endDate.clone();
                        }
                    }
                    
                    // 更新日期按钮文本
                    updateDateButtonsText();
                    
                    // 将下拉菜单设置为"自定义"
                    spinnerDateRange.setSelection(6); // 假设"自定义"是第7个选项(索引6)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        dialog.show();
    }
    
    private void updateDateButtonsText() {
        if (startDate == null) {
            btnStartDate.setText("全部");
        } else {
            btnStartDate.setText(dateFormat.format(startDate.getTime()));
        }
        
        if (endDate == null) {
            btnEndDate.setText("至今");
        } else {
            btnEndDate.setText(dateFormat.format(endDate.getTime()));
        }
    }

    private void setupCharts() {
        // 年龄图表配置 - 增强版
        setupPieChart(ageChart, "年龄分布");
        
        // 性别图表配置 - 增强版
        setupPieChart(genderChart, "性别分布");

        // 疾病图表配置 - 增强版
        setupBarChart(diseaseChart, "疾病分布统计");
        
        // 处方药物使用统计 - 增强版
        setupHorizontalBarChart(prescriptionChart, "处方药物使用统计");
    }
    
    private void setupPieChart(PieChart chart, String centerText) {
        chart.getDescription().setEnabled(false);
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.WHITE);
        chart.setTransparentCircleRadius(61f);
        chart.setHoleRadius(58f);
        chart.setDrawCenterText(true);
        chart.setCenterText(centerText);
        chart.setCenterTextSize(16f);
        chart.setCenterTextColor(Color.rgb(50, 50, 50));
        chart.setRotationEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        chart.setUsePercentValues(true);
        chart.setEntryLabelColor(Color.BLACK);
        chart.setEntryLabelTextSize(12f);
        chart.setExtraOffsets(20, 20, 20, 20);
        
        // 图例配置
        Legend legend = chart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setTextSize(12f);
        legend.setXEntrySpace(10f);
        legend.setYEntrySpace(5f);
        legend.setWordWrapEnabled(true);
        
        // 动画效果
        chart.animateXY(1400, 1400);
        
        // 添加点击监听
        chart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                if (e instanceof PieEntry) {
                    PieEntry pe = (PieEntry) e;
                    String label = pe.getLabel();
                    float value = pe.getValue();
                    
                    // 获取当前图表的数据集
                    PieDataSet dataSet = (PieDataSet) chart.getData().getDataSet();
                    
                    // 计算总人数
                    float total = 0;
                    for (PieEntry entry : dataSet.getValues()) {
                        total += entry.getValue();
                    }
                    
                    // 计算百分比
                    float percent = (value / total) * 100;

                    String msg = String.format(Locale.getDefault(),
                            "%s\n人数: %.0f人\n占比: %.1f%%",
                            label, value, percent);
                    
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("详细数据")
                            .setMessage(msg)
                            .setPositiveButton("确定", null)
                            .show();
                }
            }

            @Override
            public void onNothingSelected() {
                // 可选：清除选中状态
            }
        });
    }
    
    private void setupBarChart(BarChart chart, String description) {
        chart.getDescription().setText(description);
        chart.getDescription().setTextSize(12f);
        chart.setFitBars(true);
        chart.setDrawValueAboveBar(true);
        chart.setDrawGridBackground(false);
        chart.setPinchZoom(false);
        chart.setDrawBarShadow(false);
        
        // X轴配置
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextSize(10f);
        
        // Y轴配置
        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setSpaceTop(30f);
        leftAxis.setAxisMinimum(0f);
        chart.getAxisRight().setEnabled(false);
        
        // 图例配置
        Legend legend = chart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);
        legend.setDrawInside(true);
        legend.setTextSize(12f);
        
        // 动画效果
        chart.animateY(1500);
    }
    
    private void setupHorizontalBarChart(HorizontalBarChart chart, String description) {
        chart.getDescription().setText(description);
        chart.getDescription().setTextSize(12f);
        chart.setDrawBarShadow(false);
        chart.setDrawValueAboveBar(true);
        chart.setPinchZoom(false);
        
        // X轴配置
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextSize(10f);
        
        // Y轴配置
        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setGranularity(1f);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setSpaceTop(35f);
        chart.getAxisRight().setEnabled(false);
        
        // 图例配置
        chart.getLegend().setEnabled(true);
        Legend legend = chart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);
        legend.setDrawInside(true);
        legend.setTextSize(12f);
        
        // 动画效果
        chart.animateY(1500);
    }

    private void loadStatisticsData() {
        new LoadStatisticsTask().execute();
    }

    private class LoadStatisticsTask extends AsyncTask<Void, Void, Map<String, Map<String, Integer>>> {
        private int totalPatients = 0;
        
        @Override
        protected void onPreExecute() {
            progressBar.setVisibility(View.VISIBLE);
            // 清空所有图表数据
            ageChart.clear();
            genderChart.clear();
            diseaseChart.clear();
            prescriptionChart.clear();
            if (tvDataSummary != null) {
                tvDataSummary.setText("正在加载数据...");
            }
        }

        @Override
        protected Map<String, Map<String, Integer>> doInBackground(Void... voids) {
            Map<String, Map<String, Integer>> result = new HashMap<>();

            try {
                if (isHospitalData) {
                    // 获取本院数据
                totalPatients = getTotalPatients();
                result.put("age", getAgeDistribution());
                result.put("gender", getGenderDistribution());
                result.put("disease", getDiseaseDistribution());
                result.put("prescription", getPrescriptionStatistics());
                } else {
                    // 获取全国数据 (全国数据暂未提供，使用模拟数据)
                    totalPatients = getNationalTotalPatients();
                    result.put("age", getNationalAgeDistribution());
                    result.put("gender", getNationalGenderDistribution());
                    result.put("disease", getNationalDiseaseDistribution());
                    result.put("prescription", getNationalPrescriptionStatistics());
                }

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "数据加载失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }

            return result;
        }

        @Override
        protected void onPostExecute(Map<String, Map<String, Integer>> data) {
            progressBar.setVisibility(View.GONE);

            if (data != null && !data.isEmpty()) {
                // 仅在医院数据模式下设置图表
                if (isHospitalData) {
                setupAgeChart(data.get("age"));
                setupGenderChart(data.get("gender"));
                setupDiseaseChart(data.get("disease"));
                setupPrescriptionChart(data.get("prescription"));
                
                    // 更新数据摘要，添加日期范围信息和数据源信息
                if (tvDataSummary != null) {
                    String dateRangeInfo = getDateRangeInfo();
                        String dataSourceInfo = "本院数据";
                    tvDataSummary.setText(String.format(
                            "数据统计摘要:\n数据源: %s\n时间范围: %s\n总患者数: %d人\n最常见疾病: %s\n最常用药物: %s", 
                            dataSourceInfo,
                        dateRangeInfo,
                        totalPatients,
                        getMostCommonItem(data.get("disease")),
                        getMostCommonItem(data.get("prescription"))
                    ));
                    }
                }
            } else {
                Toast.makeText(MainActivity.this, "没有找到统计数据", Toast.LENGTH_SHORT).show();
                if (tvDataSummary != null && isHospitalData) {
                    tvDataSummary.setText("无数据可显示");
                }
            }
        }
        
        private String getDateRangeInfo() {
            if (startDate == null && endDate == null) {
                return "全部数据";
            } else if (startDate != null && endDate == null) {
                return dateFormat.format(startDate.getTime()) + " 至今";
            } else if (startDate == null && endDate != null) {
                return "全部 至 " + dateFormat.format(endDate.getTime());
            } else {
                return dateFormat.format(startDate.getTime()) + " 至 " + 
                       dateFormat.format(endDate.getTime());
            }
        }
        
        private String getMostCommonItem(Map<String, Integer> data) {
            if (data == null || data.isEmpty()) return "无数据";
            
            String mostCommon = "";
            int maxCount = 0;
            
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                if (entry.getValue() > maxCount) {
                    maxCount = entry.getValue();
                    mostCommon = entry.getKey();
                }
            }
            
            return mostCommon;
        }
        
        private int getTotalPatients() {
            int count = 0;
            StringBuilder sql = new StringBuilder("SELECT COUNT(*) as total FROM patients");
            
            // 添加日期筛选条件
            if (startDate != null || endDate != null) {
                sql.append(" WHERE 1=1");
                
                if (startDate != null) {
                    sql.append(" AND registration_date >= '")
                       .append(sqlDateFormat.format(startDate.getTime()))
                       .append("'");
                }
                
                if (endDate != null) {
                    sql.append(" AND registration_date <= '")
                       .append(sqlDateFormat.format(endDate.getTime()))
                       .append("'");
                }
            }
            
            try (Connection conn = MySQLConnection.getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql.toString())) {
                
                if (rs.next()) {
                    count = rs.getInt("total");
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            
            return count;
        }
    }

    // 添加全国数据的获取方法（模拟数据，之后会替换为真实数据）
    private int getNationalTotalPatients() {
        // 模拟全国患者总数
        return 257893;
    }
    
    // 省份阿尔茨海默病数据类
    private static class ProvinceADData {
        String province;
        double mortalityRate;         // 死亡率
        double stdMortalityRate;      // 标化死亡率
        double prevalenceRate;        // 患病率
        double stdPrevalenceRate;     // 标化患病率
        double incidenceRate;         // 发病率
        double stdIncidenceRate;      // 标化发病率
        double yllRate;               // YLL率 (Years of Life Lost)
        double stdYllRate;            // 标化YLL率
        double yldRate;               // YLD率 (Years Lived with Disability)
        double stdYldRate;            // 标化YLD率
        double dalyRate;              // DALY率 (Disability-Adjusted Life Year)
        double stdDalyRate;           // 标化DALY率
        
        public ProvinceADData(String province, double mortalityRate, double stdMortalityRate,
                             double prevalenceRate, double stdPrevalenceRate,
                             double incidenceRate, double stdIncidenceRate,
                             double yllRate, double stdYllRate,
                             double yldRate, double stdYldRate,
                             double dalyRate, double stdDalyRate) {
            this.province = province;
            this.mortalityRate = mortalityRate;
            this.stdMortalityRate = stdMortalityRate;
            this.prevalenceRate = prevalenceRate;
            this.stdPrevalenceRate = stdPrevalenceRate;
            this.incidenceRate = incidenceRate;
            this.stdIncidenceRate = stdIncidenceRate;
            this.yllRate = yllRate;
            this.stdYllRate = stdYllRate;
            this.yldRate = yldRate;
            this.stdYldRate = stdYldRate;
            this.dalyRate = dalyRate;
            this.stdDalyRate = stdDalyRate;
        }
    }
    
    // 获取全国阿尔茨海默病及其他痴呆的疾病负担数据
    private ArrayList<ProvinceADData> getProvinceADDataList() {
        ArrayList<ProvinceADData> dataList = new ArrayList<>();
        
        // 添加各省份数据
        dataList.add(new ProvinceADData("安徽", 38.0, 30.0, 1314.5, 898.9, 225.8, 151.1, 501.9, 367.0, 268.4, 185.6, 769.4, 551.9));
        dataList.add(new ProvinceADData("北京", 35.1, 29.5, 1178.4, 858.7, 200.8, 145.1, 461.5, 358.1, 241.4, 177.3, 701.9, 534.7));
        dataList.add(new ProvinceADData("重庆", 41.0, 30.4, 1445.5, 905.0, 250.6, 153.4, 552.1, 372.7, 292.6, 185.4, 843.6, 557.3));
        dataList.add(new ProvinceADData("福建", 30.3, 30.3, 1062.0, 933.7, 179.3, 155.2, 398.4, 370.3, 216.5, 191.8, 614.3, 561.5));
        dataList.add(new ProvinceADData("甘肃", 27.0, 30.0, 1092.2, 911.9, 192.2, 154.4, 394.2, 370.7, 220.5, 188.2, 613.9, 558.2));
        dataList.add(new ProvinceADData("广东", 26.6, 33.4, 836.4, 930.3, 141.8, 155.1, 346.2, 406.9, 171.0, 192.0, 516.5, 598.1));
        dataList.add(new ProvinceADData("广西", 33.9, 29.5, 1140.1, 902.2, 193.1, 150.8, 441.0, 363.5, 232.5, 185.4, 672.7, 548.2));
        dataList.add(new ProvinceADData("贵州", 26.0, 29.5, 968.3, 874.9, 171.3, 150.0, 357.6, 358.2, 195.5, 179.6, 552.4, 537.2));
        dataList.add(new ProvinceADData("海南", 31.6, 29.5, 1036.9, 914.4, 174.2, 153.0, 398.3, 360.1, 212.5, 188.0, 609.9, 547.4));
        dataList.add(new ProvinceADData("河北", 37.7, 38.1, 1225.6, 965.8, 205.3, 157.1, 525.2, 461.6, 248.8, 199.3, 773.0, 660.0));
        dataList.add(new ProvinceADData("黑龙江", 34.7, 29.3, 1307.9, 874.4, 229.6, 149.4, 488.0, 358.3, 265.9, 180.6, 752.7, 538.1));
        dataList.add(new ProvinceADData("河南", 38.7, 35.4, 1244.8, 975.6, 207.3, 158.0, 517.0, 432.6, 254.9, 202.0, 770.8, 633.7));
        dataList.add(new ProvinceADData("香港", 80.3, 26.9, 1997.1, 819.1, 326.4, 137.5, 886.3, 332.9, 422.0, 169.9, 1307.3, 502.4));
        dataList.add(new ProvinceADData("湖北", 33.9, 30.6, 1249.8, 900.6, 217.1, 152.4, 470.9, 374.3, 254.1, 186.0, 724.0, 559.4));
        dataList.add(new ProvinceADData("湖南", 36.7, 29.8, 1317.7, 909.5, 226.7, 153.3, 492.9, 364.6, 268.0, 187.2, 760.0, 551.1));
        dataList.add(new ProvinceADData("内蒙古", 28.5, 29.1, 1123.9, 885.4, 196.8, 150.5, 406.2, 355.8, 228.1, 183.0, 633.5, 538.2));
        dataList.add(new ProvinceADData("江苏", 43.4, 30.9, 1453.8, 900.4, 245.8, 149.9, 565.8, 374.3, 296.0, 185.0, 860.7, 558.6));
        dataList.add(new ProvinceADData("江西", 25.4, 26.2, 901.0, 769.1, 162.5, 137.0, 348.6, 321.9, 183.5, 158.8, 531.5, 480.2));
        dataList.add(new ProvinceADData("吉林", 38.0, 34.9, 1380.5, 964.5, 236.5, 158.4, 544.9, 426.3, 279.8, 199.2, 823.6, 624.6));
        dataList.add(new ProvinceADData("辽宁", 39.6, 29.4, 1460.3, 879.2, 250.8, 148.1, 543.8, 357.4, 297.5, 181.6, 840.1, 538.3));
        dataList.add(new ProvinceADData("澳门", 39.8, 29.5, 1218.1, 944.7, 197.0, 154.7, 484.4, 364.5, 253.1, 195.4, 736.7, 559.3));
        dataList.add(new ProvinceADData("宁夏", 20.4, 30.1, 807.3, 879.8, 142.4, 149.3, 298.0, 368.9, 162.9, 181.4, 460.3, 549.7));
        dataList.add(new ProvinceADData("青海", 19.4, 30.6, 785.9, 923.9, 140.6, 157.9, 285.0, 378.1, 158.7, 191.1, 443.1, 568.5));
        dataList.add(new ProvinceADData("陕西", 29.8, 29.9, 1150.3, 899.4, 200.4, 152.0, 422.7, 366.3, 235.0, 187.1, 657.0, 552.7));
        dataList.add(new ProvinceADData("山东", 38.1, 30.0, 1265.4, 856.7, 219.1, 146.7, 508.9, 367.5, 258.5, 177.0, 766.4, 543.8));
        dataList.add(new ProvinceADData("上海", 43.8, 28.3, 1528.5, 929.0, 252.3, 153.6, 544.6, 340.9, 314.3, 191.4, 857.9, 531.7));
        dataList.add(new ProvinceADData("山西", 27.1, 27.5, 997.3, 796.2, 176.8, 138.9, 377.4, 334.1, 202.4, 164.4, 578.9, 497.8));
        dataList.add(new ProvinceADData("四川", 41.4, 29.7, 1477.6, 913.0, 255.1, 154.3, 554.3, 365.5, 299.9, 187.5, 853.3, 552.3));
        dataList.add(new ProvinceADData("天津", 34.3, 29.5, 1253.4, 888.7, 214.7, 149.7, 466.0, 359.3, 255.2, 183.2, 720.3, 541.8));
        dataList.add(new ProvinceADData("西藏", 10.3, 23.8, 503.4, 910.2, 90.8, 155.7, 157.9, 304.7, 101.5, 188.1, 259.1, 492.1));
        dataList.add(new ProvinceADData("新疆", 17.3, 28.4, 663.4, 853.0, 118.8, 147.0, 248.3, 352.5, 133.5, 175.4, 381.1, 526.9));
        dataList.add(new ProvinceADData("云南", 26.8, 30.8, 1010.0, 943.3, 175.6, 158.8, 370.9, 378.2, 204.0, 193.5, 574.1, 570.9));
        dataList.add(new ProvinceADData("浙江", 38.6, 33.3, 1186.6, 882.4, 202.1, 149.2, 510.8, 407.2, 240.9, 180.6, 750.9, 587.1));
        
        return dataList;
    }
    
    // 根据数据类型获取全国阿尔茨海默病数据
    private Map<String, Double> getNationalADDataByType(String dataType) {
        ArrayList<ProvinceADData> dataList = getProvinceADDataList();
        Map<String, Double> result = new HashMap<>();
        
        for (ProvinceADData data : dataList) {
            switch (dataType) {
                case "mortality":
                    result.put(data.province, data.mortalityRate);
                    break;
                case "stdMortality":
                    result.put(data.province, data.stdMortalityRate);
                    break;
                case "prevalence":
                    result.put(data.province, data.prevalenceRate);
                    break;
                case "stdPrevalence":
                    result.put(data.province, data.stdPrevalenceRate);
                    break;
                case "incidence":
                    result.put(data.province, data.incidenceRate);
                    break;
                case "stdIncidence":
                    result.put(data.province, data.stdIncidenceRate);
                    break;
                case "yll":
                    result.put(data.province, data.yllRate);
                    break;
                case "stdYll":
                    result.put(data.province, data.stdYllRate);
                    break;
                case "yld":
                    result.put(data.province, data.yldRate);
                    break;
                case "stdYld":
                    result.put(data.province, data.stdYldRate);
                    break;
                case "daly":
                    result.put(data.province, data.dalyRate);
                    break;
                case "stdDaly":
                    result.put(data.province, data.stdDalyRate);
                    break;
                default:
                    result.put(data.province, data.prevalenceRate);
                    break;
            }
        }
        
        return result;
    }
    
    private Map<String, Integer> getNationalAgeDistribution() {
        // 模拟全国年龄分布数据
        Map<String, Integer> result = new HashMap<>();
        result.put("20岁以下", 15246);
        result.put("20-29岁", 28735);
        result.put("30-39岁", 35781);
        result.put("40-49岁", 42698);
        result.put("50-59岁", 68432);
        result.put("60岁及以上", 67001);
        return result;
    }

    private Map<String, Integer> getGenderDistribution() throws Exception {
        Map<String, Integer> result = new HashMap<>();
        StringBuilder sql = new StringBuilder("SELECT gender, COUNT(*) as count FROM patients");
        
        // 添加日期筛选条件
        if (startDate != null || endDate != null) {
            sql.append(" WHERE 1=1");
            
            if (startDate != null) {
                sql.append(" AND registration_date >= '")
                   .append(sqlDateFormat.format(startDate.getTime()))
                   .append("'");
            }
            
            if (endDate != null) {
                sql.append(" AND registration_date <= '")
                   .append(sqlDateFormat.format(endDate.getTime()))
                   .append("'");
            }
        }
        
        sql.append(" GROUP BY gender");

        try (Connection conn = MySQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql.toString())) {

            while (rs.next()) {
                result.put(rs.getString("gender"), rs.getInt("count"));
            }
        }
        return result;
    }

    private Map<String, Integer> getDiseaseDistribution() throws Exception {
        Map<String, Integer> result = new HashMap<>();
        StringBuilder sql = new StringBuilder(
                "SELECT " +
                "CASE " +
                "WHEN medical_history LIKE '%高血压%' THEN '高血压' " +
                "WHEN medical_history LIKE '%糖尿病%' THEN '糖尿病' " +
                "WHEN medical_history LIKE '%心脏病%' THEN '心脏病' " +
                "WHEN medical_history LIKE '%阿尔茨海默%' THEN '阿尔茨海默症' " +
                "ELSE '其他' END AS disease, " +
                "COUNT(*) AS count " +
                "FROM patients");
        
        // 添加日期筛选条件
        if (startDate != null || endDate != null) {
            sql.append(" WHERE 1=1");
            
            if (startDate != null) {
                sql.append(" AND registration_date >= '")
                   .append(sqlDateFormat.format(startDate.getTime()))
                   .append("'");
            }
            
            if (endDate != null) {
                sql.append(" AND registration_date <= '")
                   .append(sqlDateFormat.format(endDate.getTime()))
                   .append("'");
            }
        }
        
        sql.append(" GROUP BY disease ORDER BY count DESC");

        try (Connection conn = MySQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql.toString())) {

            while (rs.next()) {
                result.put(rs.getString("disease"), rs.getInt("count"));
            }
        }
        return result;
    }

    private Map<String, Integer> getPrescriptionStatistics() {
        Map<String, Integer> result = new HashMap<>();
        StringBuilder sql = new StringBuilder(
                "SELECT " +
                "CASE " +
                "WHEN prescription LIKE '%多奈哌齐%' THEN '多奈哌齐' " +
                "WHEN prescription LIKE '%卡巴拉汀%' THEN '卡巴拉汀' " +
                "WHEN prescription LIKE '%美金刚%' THEN '美金刚' " +
                "WHEN prescription LIKE '%美托洛尔%' THEN '美托洛尔' " +
                "WHEN prescription LIKE '%氨氯地平%' THEN '氨氯地平' " +
                "ELSE '其他药物' END AS medicine, " +
                "COUNT(*) AS count " +
                "FROM medical_records " +
                "WHERE prescription IS NOT NULL");
        
        // 添加日期筛选条件
        if (startDate != null || endDate != null) {
            if (startDate != null) {
                sql.append(" AND visit_date >= '")
                   .append(sqlDateFormat.format(startDate.getTime()))
                   .append("'");
            }
            
            if (endDate != null) {
                sql.append(" AND visit_date <= '")
                   .append(sqlDateFormat.format(endDate.getTime()))
                   .append("'");
            }
        }
        
        sql.append(" GROUP BY medicine ORDER BY count DESC");

        try (Connection conn = MySQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql.toString())) {

            while (rs.next()) {
                result.put(rs.getString("medicine"), rs.getInt("count"));
            }
        } catch (SQLException e) {
            Log.e("PrescriptionStats", "获取处方统计失败", e);
        }
        return result;
    }

    // 图表数据绑定方法 - 增强美化版本
    private void setupAgeChart(Map<String, Integer> ageData) {
        if (ageData == null || ageData.isEmpty()) {
            ageChart.setNoDataText("没有年龄分布数据");
            return;
        }
        
        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : ageData.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        // 使用漂亮的渐变色彩
        ArrayList<Integer> colors = new ArrayList<>();
        colors.add(Color.rgb(64, 89, 128));
        colors.add(Color.rgb(149, 165, 124));
        colors.add(Color.rgb(217, 184, 162));
        colors.add(Color.rgb(191, 134, 134));
        colors.add(Color.rgb(179, 48, 80));
        colors.add(Color.rgb(217, 80, 138));
        dataSet.setColors(colors);
        
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueFormatter(new PercentFormatter(ageChart));
        dataSet.setXValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
        dataSet.setYValuePosition(PieDataSet.ValuePosition.INSIDE_SLICE);
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);
        dataSet.setValueLinePart1OffsetPercentage(80f);
        dataSet.setValueLinePart1Length(0.3f);
        dataSet.setValueLinePart2Length(0.4f);

        PieData pieData = new PieData(dataSet);
        ageChart.setData(pieData);
        ageChart.highlightValues(null);
        ageChart.invalidate();
    }

    private void setupGenderChart(Map<String, Integer> genderData) {
        if (genderData == null || genderData.isEmpty()) {
            genderChart.setNoDataText("没有性别分布数据");
            return;
        }
        
        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : genderData.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), entry.getKey()));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        // 性别饼图使用典型的蓝色和粉色
        ArrayList<Integer> colors = new ArrayList<>();
        colors.add(Color.rgb(255, 128, 170)); // 女性 - 粉色
        colors.add(Color.rgb(92, 173, 255));  // 男性 - 蓝色
        dataSet.setColors(colors);
        
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueFormatter(new PercentFormatter(genderChart));
        dataSet.setXValuePosition(PieDataSet.ValuePosition.INSIDE_SLICE);
        dataSet.setYValuePosition(PieDataSet.ValuePosition.INSIDE_SLICE);
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);

        PieData pieData = new PieData(dataSet);
        genderChart.setData(pieData);
        genderChart.highlightValues(null);
        genderChart.invalidate();
    }

    private void setupDiseaseChart(Map<String, Integer> diseaseData) {
        if (diseaseData == null || diseaseData.isEmpty()) {
            diseaseChart.setNoDataText("没有疾病分布数据");
            return;
        }
        
        List<BarEntry> entries = new ArrayList<>();
        final List<String> labels = new ArrayList<>();

        int index = 0;
        for (Map.Entry<String, Integer> entry : diseaseData.entrySet()) {
            entries.add(new BarEntry(index++, entry.getValue()));
            labels.add(entry.getKey());
        }

        BarDataSet dataSet = new BarDataSet(entries, "病例数");
        // 使用更丰富的颜色方案
        int[] colorsArray = new int[] {
            Color.rgb(76, 175, 80),   // 绿色
            Color.rgb(255, 193, 7),   // 黄色
            Color.rgb(156, 39, 176),  // 紫色
            Color.rgb(3, 169, 244),   // 蓝色
            Color.rgb(233, 30, 99)    // 粉色
        };
        dataSet.setColors(colorsArray);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.BLACK);
        
        // 自定义数字格式
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.format("%.0f例", value);
            }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        
        diseaseChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        diseaseChart.setData(barData);
        diseaseChart.invalidate();
    }

    private void setupPrescriptionChart(Map<String, Integer> prescriptionData) {
        if (prescriptionData == null || prescriptionData.isEmpty()) {
            Log.w("ChartSetup", "处方数据为空");
            prescriptionChart.setNoDataText("没有处方统计数据");
            return;
        }

        try {
            List<BarEntry> entries = new ArrayList<>();
            final List<String> labels = new ArrayList<>();

            int index = 0;
            for (Map.Entry<String, Integer> entry : prescriptionData.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    entries.add(new BarEntry(index++, entry.getValue()));
                    labels.add(entry.getKey());
                }
            }

            if (entries.isEmpty()) {
                Log.w("ChartSetup", "无有效的处方数据");
                prescriptionChart.setNoDataText("无有效处方数据");
                return;
            }

            BarDataSet dataSet = new BarDataSet(entries, "处方数量");
            // 使用清爽的配色方案
            ArrayList<Integer> colors = new ArrayList<>();
            for (int c : ColorTemplate.VORDIPLOM_COLORS)
                colors.add(c);
            for (int c : ColorTemplate.JOYFUL_COLORS)
                colors.add(c);
            dataSet.setColors(colors);
            
            dataSet.setValueTextSize(10f);
            dataSet.setValueTextColor(Color.BLACK);
            
            // 自定义数值格式
            dataSet.setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    return String.format("%.0f份", value);
                }
            });

            BarData barData = new BarData(dataSet);
            barData.setBarWidth(0.5f);

            prescriptionChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
            prescriptionChart.setData(barData);
            prescriptionChart.invalidate();
            prescriptionChart.animateY(1000);

        } catch (Exception e) {
            Log.e("ChartSetup", "图表初始化异常", e);
            prescriptionChart.setNoDataText("图表初始化失败");
        }
    }

    private void setupDataSourceButtons() {
        // 设置数据源切换按钮的样式和点击事件
        btnHospitalData = findViewById(R.id.btnHospitalData);
        btnNationalData = findViewById(R.id.btnNationalData);
        
        // 初始状态更新按钮样式
        updateDataSourceButtonsState();
        
        // 设置本院数据按钮点击事件
        btnHospitalData.setOnClickListener(v -> {
            isHospitalData = true;
            updateDataSourceButtonsState();
            
            // 显示日期筛选卡片
            findViewById(R.id.dateFilterCardView).setVisibility(View.VISIBLE);
            
            // 在本院数据模式下隐藏全国性别疾病发病统计
            genderIncidenceCardView.setVisibility(View.GONE);
            // 隐藏AD及其他痴呆死亡情况卡片
            mortalityCardView.setVisibility(View.GONE);
            // 隐藏AD及其他痴呆患病情况卡片
            prevalenceCardView.setVisibility(View.GONE);
            // 隐藏AD及其他痴呆YLL情况卡片
            yllCardView.setVisibility(View.GONE);
            // 隐藏AD及其他痴呆YLD情况卡片
            yldCardView.setVisibility(View.GONE);
            // 隐藏AD及其他痴呆DALY情况卡片
            dalyCardView.setVisibility(View.GONE);
            // 隐藏全国阿尔茨海默数据卡片
            nationalADCardView.setVisibility(View.GONE);
            loadStatisticsData();
        });
        
        // 设置全国数据按钮点击事件
        btnNationalData.setOnClickListener(v -> {
            isHospitalData = false;
            updateDataSourceButtonsState();
            
            // 隐藏日期筛选卡片
            findViewById(R.id.dateFilterCardView).setVisibility(View.GONE);
            
            // 在全国数据模式下显示全国性别疾病发病统计
            genderIncidenceCardView.setVisibility(View.VISIBLE);
            setupGenderIncidenceChart();
            // 显示AD及其他痴呆死亡情况卡片
            mortalityCardView.setVisibility(View.VISIBLE);
            setupMortalityChart();
            // 显示AD及其他痴呆患病情况卡片
            prevalenceCardView.setVisibility(View.VISIBLE);
            setupPrevalenceChart();
            // 显示AD及其他痴呆YLL情况卡片
            yllCardView.setVisibility(View.VISIBLE);
            setupYllChart();
            // 显示AD及其他痴呆YLD情况卡片
            yldCardView.setVisibility(View.VISIBLE);
            setupYldChart();
            // 显示AD及其他痴呆DALY情况卡片
            dalyCardView.setVisibility(View.VISIBLE);
            setupDalyChart();
            // 显示全国阿尔茨海默数据卡片
            nationalADCardView.setVisibility(View.VISIBLE);
            loadStatisticsData();
        });
    }
    
    private void updateDataSourceButtonsState() {
        if (isHospitalData) {
            // 本院数据按钮激活状态
            btnHospitalData.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#3F51B5")));
            btnHospitalData.setTextColor(Color.WHITE);
            btnHospitalData.setStrokeWidth(0);
            
            // 全国数据按钮非激活状态
            btnNationalData.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
            btnNationalData.setTextColor(Color.parseColor("#3F51B5"));
            btnNationalData.setStrokeWidth(1);
            btnNationalData.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#3F51B5")));
            
            // 隐藏全国阿尔茨海默病数据卡片
            nationalADCardView.setVisibility(View.GONE);
            
            // 显示医院的四个图表
            ((View) findViewById(R.id.ageChart).getParent().getParent()).setVisibility(View.VISIBLE);
            ((View) findViewById(R.id.genderChart).getParent().getParent()).setVisibility(View.VISIBLE);
            ((View) findViewById(R.id.diseaseChart).getParent().getParent()).setVisibility(View.VISIBLE);
            ((View) findViewById(R.id.prescriptionChart).getParent().getParent()).setVisibility(View.VISIBLE);
            
            // 显示数据摘要
            ((View) tvDataSummary.getParent().getParent()).setVisibility(View.VISIBLE);
        } else {
            // 全国数据按钮激活状态
            btnNationalData.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#3F51B5")));
            btnNationalData.setTextColor(Color.WHITE);
            btnNationalData.setStrokeWidth(0);
            
            // 本院数据按钮非激活状态
            btnHospitalData.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
            btnHospitalData.setTextColor(Color.parseColor("#3F51B5"));
            btnHospitalData.setStrokeWidth(1);
            btnHospitalData.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#3F51B5")));
            
            // 显示全国阿尔茨海默病数据卡片
            nationalADCardView.setVisibility(View.VISIBLE);
            
            // 隐藏医院的四个图表
            ((View) findViewById(R.id.ageChart).getParent().getParent()).setVisibility(View.GONE);
            ((View) findViewById(R.id.genderChart).getParent().getParent()).setVisibility(View.GONE);
            ((View) findViewById(R.id.diseaseChart).getParent().getParent()).setVisibility(View.GONE);
            ((View) findViewById(R.id.prescriptionChart).getParent().getParent()).setVisibility(View.GONE);
            
            // 隐藏数据摘要
            ((View) tvDataSummary.getParent().getParent()).setVisibility(View.GONE);
        }
    }

    private Map<String, Integer> getNationalGenderDistribution() {
        // 模拟全国性别分布数据
        Map<String, Integer> result = new HashMap<>();
        result.put("男", 121357);
        result.put("女", 136536);
        return result;
    }
    
    private Map<String, Integer> getNationalDiseaseDistribution() {
        // 模拟全国疾病分布数据
        Map<String, Integer> result = new HashMap<>();
        result.put("高血压", 68932);
        result.put("糖尿病", 54237);
        result.put("心脏病", 43278);
        result.put("阿尔茨海默症", 32165);
        result.put("其他", 59281);
        return result;
    }
    
    private Map<String, Integer> getNationalPrescriptionStatistics() {
        // 全国处方统计数据 (使用阿尔茨海默病相关数据)
        Map<String, Double> provincePrevalenceData = getNationalADDataByType("prevalence");
        Map<String, Integer> result = new HashMap<>();
        
        // 生成药物使用统计数据 (基于各省份的患病率数据)
        // 计算总患病率 (不使用Stream API)
        double totalPrevalence = 0;
        for (Double value : provincePrevalenceData.values()) {
            totalPrevalence += value;
        }
        double ratio = 250000.0 / totalPrevalence; // 总患者数的比例系数
        
        result.put("多奈哌齐", (int)(totalPrevalence * ratio * 0.28));
        result.put("卡巴拉汀", (int)(totalPrevalence * ratio * 0.22));
        result.put("美金刚", (int)(totalPrevalence * ratio * 0.25));
        result.put("美托洛尔", (int)(totalPrevalence * ratio * 0.33));
        result.put("氨氯地平", (int)(totalPrevalence * ratio * 0.38));
        result.put("其他药物", (int)(totalPrevalence * ratio * 0.54));
        
        return result;
    }
    
    // 设置省份数据相关控件
    private void setupProvinceDataControls() {
        // 默认隐藏全国阿尔茨海默病卡片（仅在全国数据模式下显示）
        nationalADCardView.setVisibility(View.GONE);
        
        // 设置数据类型下拉菜单
        setupADDataTypeSpinner();
        
        // 设置地区筛选下拉菜单
        setupRegionSpinner();
        
        // 设置查看按钮点击事件
        btnViewProvinceData.setOnClickListener(v -> {
            String selectedDataType = getSelectedADDataType();
            String selectedRegion = getSelectedRegion();
            setupProvinceADChart(selectedDataType, selectedRegion);
        });
    }
    
    // 设置阿尔茨海默病数据类型下拉菜单
    private void setupADDataTypeSpinner() {
        String[] dataTypes = new String[]{
            "患病率 (每10万人)",
            "标化患病率 (每10万人)",
            "发病率 (每10万人)",
            "标化发病率 (每10万人)",
            "死亡率 (每10万人)",
            "标化死亡率 (每10万人)",
            "YLL率 (每10万人)",
            "标化YLL率 (每10万人)",
            "YLD率 (每10万人)",
            "标化YLD率 (每10万人)",
            "DALY率 (每10万人)",
            "标化DALY率 (每10万人)"
        };
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, dataTypes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerADDataType.setAdapter(adapter);
    }
    
    // 设置地区筛选下拉菜单
    private void setupRegionSpinner() {
        String[] regions = new String[]{
            "全部地区",
            "华北地区 (北京、天津、河北、山西、内蒙古)",
            "东北地区 (辽宁、吉林、黑龙江)",
            "华东地区 (上海、江苏、浙江、安徽、福建、江西、山东)",
            "华中地区 (河南、湖北、湖南)",
            "华南地区 (广东、广西、海南)",
            "西南地区 (重庆、四川、贵州、云南、西藏)",
            "西北地区 (陕西、甘肃、青海、宁夏、新疆)",
            "特别行政区 (香港、澳门)"
        };
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, regions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRegion.setAdapter(adapter);
    }
    
    // 获取选中的地区
    private String getSelectedRegion() {
        int position = spinnerRegion.getSelectedItemPosition();
        switch (position) {
            case 0: return "all";           // 全部地区
            case 1: return "north";         // 华北地区
            case 2: return "northeast";     // 东北地区
            case 3: return "east";          // 华东地区
            case 4: return "central";       // 华中地区
            case 5: return "south";         // 华南地区
            case 6: return "southwest";     // 西南地区
            case 7: return "northwest";     // 西北地区
            case 8: return "sar";           // 特别行政区
            default: return "all";
        }
    }
    
    // 根据地区过滤省份列表
    private boolean isProvinceInRegion(String province, String region) {
        if ("all".equals(region)) {
            return true;
        }
        
        switch (region) {
            case "north": // 华北地区
                return province.equals("北京") || province.equals("天津") || 
                       province.equals("河北") || province.equals("山西") || 
                       province.equals("内蒙古");
                       
            case "northeast": // 东北地区
                return province.equals("辽宁") || province.equals("吉林") || 
                       province.equals("黑龙江");
                       
            case "east": // 华东地区
                return province.equals("上海") || province.equals("江苏") || 
                       province.equals("浙江") || province.equals("安徽") || 
                       province.equals("福建") || province.equals("江西") || 
                       province.equals("山东");
                       
            case "central": // 华中地区
                return province.equals("河南") || province.equals("湖北") || 
                       province.equals("湖南");
                       
            case "south": // 华南地区
                return province.equals("广东") || province.equals("广西") || 
                       province.equals("海南");
                       
            case "southwest": // 西南地区
                return province.equals("重庆") || province.equals("四川") || 
                       province.equals("贵州") || province.equals("云南") || 
                       province.equals("西藏");
                       
            case "northwest": // 西北地区
                return province.equals("陕西") || province.equals("甘肃") || 
                       province.equals("青海") || province.equals("宁夏") || 
                       province.equals("新疆");
                       
            case "sar": // 特别行政区
                return province.equals("香港") || province.equals("澳门");
                
            default:
                return true;
        }
    }
    
    // 创建省份阿尔茨海默病数据可视化
    private void setupProvinceADChart(String dataType, String region) {
        // 将数据转换为排序后的条目列表，并按地区筛选
        Map<String, Double> provinceData = getNationalADDataByType(dataType);
        List<Map.Entry<String, Double>> sortedEntries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : provinceData.entrySet()) {
            if (isProvinceInRegion(entry.getKey(), region)) {
                sortedEntries.add(entry);
            }
        }
        
        // 使用自定义比较器排序
        Collections.sort(sortedEntries, new Comparator<Map.Entry<String, Double>>() {
            @Override
            public int compare(Map.Entry<String, Double> o1, Map.Entry<String, Double> o2) {
                return o2.getValue().compareTo(o1.getValue()); // 降序排列
            }
        });
        
        // 如果没有数据，显示提示信息
        if (sortedEntries.isEmpty()) {
            Toast.makeText(this, "所选地区没有数据", Toast.LENGTH_SHORT).show();
            return;
        }
        
        int provinceCount = sortedEntries.size();
        Log.d("ProvinceChart", "地区: " + region + ", 省份数量: " + provinceCount);
        
        // 创建主容器
        LinearLayout mainContainer = new LinearLayout(this);
        mainContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                LinearLayout.LayoutParams.WRAP_CONTENT));
        mainContainer.setOrientation(LinearLayout.VERTICAL);
        mainContainer.setPadding(16, 16, 16, 16);
        
        // 添加标题显示有多少个省份
        TextView infoText = new TextView(this);
        infoText.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        String regionName = getRegionNameByCode(region);
        infoText.setText(String.format("%s - %s\n共 %d 个省份数据", 
                getDataTypeTitle(dataType), regionName, provinceCount));
        infoText.setTextSize(16f);
        infoText.setTextColor(Color.BLACK);
        infoText.setGravity(Gravity.CENTER);
        infoText.setPadding(0, 0, 0, 16);
        mainContainer.addView(infoText);
        
        // ===== 使用TableLayout替代图表，确保所有省份显示 =====
        TableLayout tableLayout = new TableLayout(this);
        tableLayout.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        tableLayout.setStretchAllColumns(true);
        tableLayout.setShrinkAllColumns(true);
        
        // 添加表头
        TableRow headerRow = new TableRow(this);
        
        TextView rankHeader = new TextView(this);
        rankHeader.setText("排名");
        rankHeader.setTextColor(Color.WHITE);
        rankHeader.setBackgroundColor(Color.rgb(70, 70, 70));
        rankHeader.setGravity(Gravity.CENTER);
        rankHeader.setPadding(8, 12, 8, 12);
        
        TextView provinceHeader = new TextView(this);
        provinceHeader.setText("省份");
        provinceHeader.setTextColor(Color.WHITE);
        provinceHeader.setBackgroundColor(Color.rgb(70, 70, 70));
        provinceHeader.setGravity(Gravity.CENTER);
        provinceHeader.setPadding(8, 12, 8, 12);
        
        TextView valueHeader = new TextView(this);
        valueHeader.setText(getDataTypeTitle(dataType));
        valueHeader.setTextColor(Color.WHITE);
        valueHeader.setBackgroundColor(Color.rgb(70, 70, 70));
        valueHeader.setGravity(Gravity.CENTER);
        valueHeader.setPadding(8, 12, 8, 12);
        
        headerRow.addView(rankHeader);
        headerRow.addView(provinceHeader);
        headerRow.addView(valueHeader);
        tableLayout.addView(headerRow);
        
        // 添加数据行
        int[] backgroundColors = new int[] {
            Color.rgb(245, 245, 245),  // 浅灰色
            Color.rgb(255, 255, 255)   // 白色
        };
        
        for (int i = 0; i < sortedEntries.size(); i++) {
            Map.Entry<String, Double> entry = sortedEntries.get(i);
            TableRow row = new TableRow(this);
            row.setBackgroundColor(backgroundColors[i % 2]);
            
            TextView rankView = new TextView(this);
            rankView.setText(String.valueOf(i + 1));
            rankView.setGravity(Gravity.CENTER);
            rankView.setPadding(8, 12, 8, 12);
            
            TextView provinceView = new TextView(this);
            provinceView.setText(entry.getKey());
            provinceView.setGravity(Gravity.CENTER);
            provinceView.setPadding(8, 12, 8, 12);
            
            TextView valueView = new TextView(this);
            valueView.setText(String.format("%.1f", entry.getValue()));
            valueView.setGravity(Gravity.CENTER);
            valueView.setPadding(8, 12, 8, 12);
            
            row.addView(rankView);
            row.addView(provinceView);
            row.addView(valueView);
            tableLayout.addView(row);
        }
        
        mainContainer.addView(tableLayout);
        
        // ===== 创建有图表的版本 =====
        // 创建新的水平条形图布局
        HorizontalBarChart chart = new HorizontalBarChart(this);
        // 全部地区时给予更多空间
        int heightPerItem = "all".equals(region) ? 120 : 100;  
        int chartHeight = (int)(provinceCount * heightPerItem);
        chart.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, chartHeight));
        
        // 创建图表数据
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        
        for (int i = 0; i < sortedEntries.size(); i++) {
            Map.Entry<String, Double> entry = sortedEntries.get(i);
            entries.add(new BarEntry(i, entry.getValue().floatValue()));
            labels.add(entry.getKey());
        }
        
        BarDataSet dataSet = new BarDataSet(entries, getDataTypeTitle(dataType));
        
        // 设置颜色 - 针对全部地区优化颜色方案，使不同省份更容易区分
        ArrayList<Integer> colors = new ArrayList<>();
        if ("all".equals(region)) {
            // 使用更多不同的颜色使省份更易区分
            for (int i = 0; i < sortedEntries.size(); i++) {
                // 使用HSV颜色模型创建更多渐变色
                float hue = i * 360f / sortedEntries.size();
                colors.add(Color.HSVToColor(new float[]{hue, 0.7f, 0.9f}));
            }
        } else {
            // 其他地区使用标准配色
            for (int c : ColorTemplate.JOYFUL_COLORS)
                colors.add(c);
            for (int c : ColorTemplate.MATERIAL_COLORS)
                colors.add(c);
        }
        dataSet.setColors(colors);
        
        // 全部地区时缩小字体，提高可读性
        float textSize = "all".equals(region) ? 10f : 12f;
        dataSet.setValueTextSize(textSize);
        dataSet.setValueTextColor(Color.BLACK);
        
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.format("%.1f", value);
            }
        });

        BarData barData = new BarData(dataSet);
        // 全部地区时减小条形宽度，增加间距
        barData.setBarWidth("all".equals(region) ? 0.5f : 0.6f);
        
        // 配置X轴
        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        // 全部地区时减小标签字体
        xAxis.setTextSize("all".equals(region) ? 9f : 12f);
        // 设置标签为正向显示（不倾斜）
        xAxis.setLabelRotationAngle(0f);
        // 全部地区时增加标签的偏移量
        xAxis.setYOffset("all".equals(region) ? 10f : 5f);
        
        // 配置Y轴
        chart.getAxisLeft().setDrawGridLines(true);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisRight().setEnabled(false);
        
        chart.setDrawValueAboveBar(true);
        chart.setFitBars(true);
        // 全部地区时增加底部偏移量，避免标签被裁剪
        chart.setExtraBottomOffset("all".equals(region) ? 30f : 20f);
        chart.setPadding(0, 20, 0, 20);
        
        // 启用图表交互功能
        chart.setScaleEnabled(true); // 允许所有地区都可以缩放
        chart.setDragEnabled(true);
        chart.setHighlightPerTapEnabled(true);
        
        // 为全部地区模式设置额外的缩放选项
        if ("all".equals(region)) {
            chart.setPinchZoom(true); // 启用捏合缩放
            chart.setDoubleTapToZoomEnabled(true); // 启用双击缩放
            chart.setMinOffset(30f); // 设置最小偏移量，确保缩放时标签仍可见
            chart.setExtraBottomOffset(35f); // 增加底部偏移，为标签留出更多空间
        }
        
        // 设置图表数据和说明
        chart.setData(barData);
        chart.getDescription().setText(getDataTypeDescription(dataType) + " - " + getRegionNameByCode(region));
        chart.getDescription().setTextSize(12f);
        chart.getDescription().setPosition(chart.getWidth() - 50, 30f);
        
        // 设置图表标题，确保在任何大小下都能显示地区信息
        TextView chartTitle = new TextView(this);
        chartTitle.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        chartTitle.setText("\n图表视图 - " + getRegionNameByCode(region));
        chartTitle.setTextSize(16f);
        chartTitle.setTextColor(Color.BLACK);
        chartTitle.setGravity(Gravity.CENTER);
        chartTitle.setPadding(0, 32, 0, 16);
        
        // 为确保地区信息始终可见，创建一个水平布局来放置信息标签和图表
        LinearLayout chartContainer = new LinearLayout(this);
        chartContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        chartContainer.setOrientation(LinearLayout.HORIZONTAL);
        
        // 仅在非"全部地区"模式下添加左侧标签
        if (!"all".equals(region)) {
            // 创建左侧永久显示的地区信息标签
            TextView sideRegionInfo = new TextView(this);
            sideRegionInfo.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.MATCH_PARENT));
            sideRegionInfo.setText(getRegionNameByCode(region));
            sideRegionInfo.setTextSize(14f);
            sideRegionInfo.setTextColor(Color.BLACK);
            sideRegionInfo.setGravity(Gravity.CENTER);
            sideRegionInfo.setPadding(10, 0, 10, 0);
            sideRegionInfo.setRotation(270f);  // 垂直显示文本
            sideRegionInfo.setBackgroundColor(Color.rgb(245, 245, 245));
            
            // 设置固定宽度
            LinearLayout.LayoutParams sideParams = (LinearLayout.LayoutParams) sideRegionInfo.getLayoutParams();
            sideParams.width = (int)(40 * getResources().getDisplayMetrics().density);
            sideRegionInfo.setLayoutParams(sideParams);
            
            // 将地区标签添加到水平容器中
            chartContainer.addView(sideRegionInfo);
        }
        
        // 调整图表布局参数
        LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                chartHeight);
        
        // 在"全部地区"模式下，图表占据整个宽度
        if (!"all".equals(region)) {
            chartParams.width = 0;
            chartParams.weight = 1.0f;
        }
        
        chart.setLayoutParams(chartParams);
        chartContainer.addView(chart);
        
        // 全部地区时，进一步调整X轴标签，使省份名称更清晰
        if ("all".equals(region)) {
            // 增加文本颜色对比度
            xAxis.setTextColor(Color.BLACK);
            xAxis.setTextSize(10f);
            // 调整为合适的旋转角度
            xAxis.setLabelRotationAngle(45f);
            // 避免标签重叠
            xAxis.setAvoidFirstLastClipping(true);
            // 设置最大可见标签数量，避免同时显示过多标签
            xAxis.setLabelCount(7, false);
            // 增加标签间距
            xAxis.setGranularityEnabled(true);
            xAxis.setGranularity(1f);
            // 增加标签偏移
            xAxis.setYOffset(12f);
            // 设置更大的底部边距
            chart.setExtraBottomOffset(30f);
            
            // 增加顶部空间
            chart.setExtraTopOffset(10f);
            
            // 取消显示序号，直接显示省份名称
            xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
            
            // 设置省份名称最大长度限制，防止名称过长
            xAxis.setValueFormatter(new IndexAxisValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    int idx = (int) value;
                    if (idx >= 0 && idx < labels.size()) {
                        String label = labels.get(idx);
                        return label;
                    }
                    return "";
                }
            });
        }
        
        // 全部地区时，为缩放添加监听器，在缩放时显示地区标签
        if ("all".equals(region)) {
            // 创建左侧地区标签，但设置为不可见
            final TextView sideRegionInfo = new TextView(this);
            sideRegionInfo.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.MATCH_PARENT));
            sideRegionInfo.setText(getRegionNameByCode(region));
            sideRegionInfo.setTextSize(14f);
            sideRegionInfo.setTextColor(Color.BLACK);
            sideRegionInfo.setGravity(Gravity.CENTER);
            sideRegionInfo.setPadding(10, 0, 10, 0);
            sideRegionInfo.setRotation(270f);  // 垂直显示文本
            sideRegionInfo.setBackgroundColor(Color.rgb(245, 245, 245));
            
            // 设置固定宽度
            LinearLayout.LayoutParams sideParams = (LinearLayout.LayoutParams) sideRegionInfo.getLayoutParams();
            sideParams.width = (int)(40 * getResources().getDisplayMetrics().density);
            sideRegionInfo.setLayoutParams(sideParams);
            
            // 初始状态为不可见
            sideRegionInfo.setVisibility(View.GONE);
            
            // 将地区标签添加到水平容器中
            chartContainer.addView(sideRegionInfo);
            
            // 添加缩放监听器
            chart.setOnChartGestureListener(new OnChartGestureListener() {
                @Override
                public void onChartGestureStart(MotionEvent me, ChartTouchListener.ChartGesture lastPerformedGesture) {}
                
                @Override
                public void onChartGestureEnd(MotionEvent me, ChartTouchListener.ChartGesture lastPerformedGesture) {}
                
                @Override
                public void onChartLongPressed(MotionEvent me) {}
                
                @Override
                public void onChartDoubleTapped(MotionEvent me) {
                    // 双击时切换地区标签可见性
                    if (sideRegionInfo.getVisibility() == View.VISIBLE) {
                        sideRegionInfo.setVisibility(View.GONE);
                    } else {
                        sideRegionInfo.setVisibility(View.VISIBLE);
                    }
                }
                
                @Override
                public void onChartSingleTapped(MotionEvent me) {}
                
                @Override
                public void onChartFling(MotionEvent me1, MotionEvent me2, float velocityX, float velocityY) {}
                
                @Override
                public void onChartScale(MotionEvent me, float scaleX, float scaleY) {
                    // 当用户缩放图表时显示地区标签
                    float currentScaleX = chart.getScaleX();
                    float currentScaleY = chart.getScaleY();
                    
                    // 当缩放比例大于1.2时显示地区标签
                    if (currentScaleX > 1.2f || currentScaleY > 1.2f) {
                        sideRegionInfo.setVisibility(View.VISIBLE);
                    } else {
                        sideRegionInfo.setVisibility(View.GONE);
                    }
                }
                
                @Override
                public void onChartTranslate(MotionEvent me, float dX, float dY) {}
            });
        }
        
        // 添加图表到主布局
        mainContainer.addView(chartTitle);
        mainContainer.addView(chartContainer);
        
        // 创建一个ScrollView来容纳图表
        ScrollView scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        scrollView.setFillViewport(true);
        scrollView.addView(mainContainer);
        
        // 创建对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("全国阿尔茨海默病数据");
        
        Dialog dialog = builder.setView(scrollView)
            .setPositiveButton("关闭", null)
            .create();
        
        dialog.show();
        
        // 设置对话框大小
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        
        // 使用屏幕的大部分空间
        dialog.getWindow().setLayout((int)(screenWidth * 0.95), (int)(screenHeight * 0.9));
    }
    
    // 获取地区名称
    private String getRegionNameByCode(String regionCode) {
        switch (regionCode) {
            case "north": return "华北地区";
            case "northeast": return "东北地区";
            case "east": return "华东地区";
            case "central": return "华中地区";
            case "south": return "华南地区";
            case "southwest": return "西南地区";
            case "northwest": return "西北地区";
            case "sar": return "特别行政区";
            default: return "全部地区";
        }
    }

    // 获取数据类型标题
    private String getDataTypeTitle(String dataType) {
        switch (dataType) {
            case "mortality": return "死亡率 (/10万)";
            case "stdMortality": return "标化死亡率 (/10万)";
            case "prevalence": return "患病率 (/10万)";
            case "stdPrevalence": return "标化患病率 (/10万)";
            case "incidence": return "发病率 (/10万)";
            case "stdIncidence": return "标化发病率 (/10万)";
            case "yll": return "YLL率 (/10万)";
            case "stdYll": return "标化YLL率 (/10万)";
            case "yld": return "YLD率 (/10万)";
            case "stdYld": return "标化YLD率 (/10万)";
            case "daly": return "DALY率 (/10万)";
            case "stdDaly": return "标化DALY率 (/10万)";
            default: return "数据 (/10万)";
        }
    }
    
    // 获取数据类型描述
    private String getDataTypeDescription(String dataType) {
        switch (dataType) {
            case "mortality": return "各省阿尔茨海默病死亡率";
            case "stdMortality": return "各省阿尔茨海默病标化死亡率";
            case "prevalence": return "各省阿尔茨海默病患病率";
            case "stdPrevalence": return "各省阿尔茨海默病标化患病率";
            case "incidence": return "各省阿尔茨海默病发病率";
            case "stdIncidence": return "各省阿尔茨海默病标化发病率";
            case "yll": return "各省阿尔茨海默病YLL率(寿命损失年)";
            case "stdYll": return "各省阿尔茨海默病标化YLL率(寿命损失年)";
            case "yld": return "各省阿尔茨海默病YLD率(伤残生存年)";
            case "stdYld": return "各省阿尔茨海默病标化YLD率(伤残生存年)";
            case "daly": return "各省阿尔茨海默病DALY率(伤残调整生命年)";
            case "stdDaly": return "各省阿尔茨海默病标化DALY率(伤残调整生命年)";
            default: return "各省阿尔茨海默病数据";
        }
    }

    // 获取选中的阿尔茨海默病数据类型
    private String getSelectedADDataType() {
        int position = spinnerADDataType.getSelectedItemPosition();
        switch (position) {
            case 0: return "prevalence";
            case 1: return "stdPrevalence";
            case 2: return "incidence";
            case 3: return "stdIncidence";
            case 4: return "mortality";
            case 5: return "stdMortality";
            case 6: return "yll";
            case 7: return "stdYll";
            case 8: return "yld";
            case 9: return "stdYld";
            case 10: return "daly";
            case 11: return "stdDaly";
            default: return "prevalence";
        }
    }
    
    // 数据库查询方法 - 添加日期筛选
    private Map<String, Integer> getAgeDistribution() throws Exception {
        Map<String, Integer> result = new HashMap<>();
        StringBuilder sql = new StringBuilder(
                "SELECT " +
                "CASE " +
                "WHEN age < 20 THEN '20岁以下' " +
                "WHEN age BETWEEN 20 AND 29 THEN '20-29岁' " +
                "WHEN age BETWEEN 30 AND 39 THEN '30-39岁' " +
                "WHEN age BETWEEN 40 AND 49 THEN '40-49岁' " +
                "WHEN age BETWEEN 50 AND 59 THEN '50-59岁' " +
                "ELSE '60岁及以上' END AS ageGroup, " +
                "COUNT(*) AS count FROM patients");
        
        // 添加日期筛选条件
        if (startDate != null || endDate != null) {
            sql.append(" WHERE 1=1");
            
            if (startDate != null) {
                sql.append(" AND registration_date >= '")
                   .append(sqlDateFormat.format(startDate.getTime()))
                   .append("'");
            }
            
            if (endDate != null) {
                sql.append(" AND registration_date <= '")
                   .append(sqlDateFormat.format(endDate.getTime()))
                   .append("'");
            }
        }
        
        sql.append(" GROUP BY ageGroup");
        
        try (Connection conn = MySQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql.toString())) {

            while (rs.next()) {
                result.put(rs.getString("ageGroup"), rs.getInt("count"));
            }
        }
        return result;
    }

    // 添加设置性别疾病发病统计图表的方法
    private void setupGenderIncidenceChart() {
        // 设置图表基本属性
        genderIncidenceChart.getDescription().setEnabled(false);
        genderIncidenceChart.setDrawGridBackground(false);
        genderIncidenceChart.setDrawBarShadow(false);
        genderIncidenceChart.setHighlightFullBarEnabled(false);
        genderIncidenceChart.setPinchZoom(false);
        genderIncidenceChart.setDrawValueAboveBar(true);
        genderIncidenceChart.setMaxVisibleValueCount(60);
        genderIncidenceChart.setScaleEnabled(true);
        
        // 设置X轴
        XAxis xAxis = genderIncidenceChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"男性", "女性", "合计"}));
        xAxis.setLabelCount(3);
        xAxis.setTextSize(12f);
        
        // 设置左侧Y轴
        YAxis leftAxis = genderIncidenceChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.1f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 关闭右侧Y轴
        genderIncidenceChart.getAxisRight().setEnabled(false);
        
        // 准备数据 - 只显示发病人数
        ArrayList<BarEntry> incidenceCases = new ArrayList<>();
        incidenceCases.add(new BarEntry(0, 1077297f)); // 男性
        incidenceCases.add(new BarEntry(1, 1836815f)); // 女性 
        incidenceCases.add(new BarEntry(2, 2914112f)); // 合计
        
        // 创建数据集
        BarDataSet casesDataSet = new BarDataSet(incidenceCases, "发病人数（例）");
        casesDataSet.setColor(Color.rgb(76, 175, 80));
        casesDataSet.setValueTextSize(12f);
        casesDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.2f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 创建条形图
        BarData barData = new BarData(casesDataSet);
        barData.setBarWidth(0.6f);
        
        // 设置图表数据
        genderIncidenceChart.setData(barData);
        
        // 设置图例
        Legend legend = genderIncidenceChart.getLegend();
        legend.setEnabled(false); // 只有一个数据集，不需要图例
        
        // 刷新图表
        genderIncidenceChart.invalidate();
    }

    // 添加设置AD及其他痴呆死亡情况图表的方法
    private void setupMortalityChart() {
        // 设置图表基本属性
        mortalityChart.getDescription().setEnabled(false);
        mortalityChart.setDrawGridBackground(false);
        mortalityChart.setDrawBarShadow(false);
        mortalityChart.setHighlightFullBarEnabled(false);
        mortalityChart.setPinchZoom(false);
        mortalityChart.setDrawValueAboveBar(true);
        mortalityChart.setMaxVisibleValueCount(60);
        mortalityChart.setScaleEnabled(true);
        
        // 设置X轴
        XAxis xAxis = mortalityChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"男", "女", "合计"}));
        xAxis.setLabelCount(3);
        xAxis.setTextSize(12f);
        
        // 设置左侧Y轴
        YAxis leftAxis = mortalityChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.1f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 关闭右侧Y轴
        mortalityChart.getAxisRight().setEnabled(false);
        
        // 准备数据 - 只显示死亡人数
        ArrayList<BarEntry> mortalityCases = new ArrayList<>();
        mortalityCases.add(new BarEntry(0, 163535f)); // 男性
        mortalityCases.add(new BarEntry(1, 329239f)); // 女性 
        mortalityCases.add(new BarEntry(2, 492774f)); // 合计
        
        // 创建数据集
        BarDataSet casesDataSet = new BarDataSet(mortalityCases, "死亡人数（例）");
        casesDataSet.setColor(Color.rgb(244, 67, 54)); // 红色
        casesDataSet.setValueTextSize(12f);
        casesDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.2f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 创建条形图
        BarData barData = new BarData(casesDataSet);
        barData.setBarWidth(0.6f);
        
        // 设置图表数据
        mortalityChart.setData(barData);
        
        // 设置图例
        Legend legend = mortalityChart.getLegend();
        legend.setEnabled(false); // 只有一个数据集，不需要图例
        
        // 刷新图表
        mortalityChart.invalidate();
    }

    // 添加设置AD及其他痴呆患病情况图表的方法
    private void setupPrevalenceChart() {
        // 设置图表基本属性
        prevalenceChart.getDescription().setEnabled(false);
        prevalenceChart.setDrawGridBackground(false);
        prevalenceChart.setDrawBarShadow(false);
        prevalenceChart.setHighlightFullBarEnabled(false);
        prevalenceChart.setPinchZoom(false);
        prevalenceChart.setDrawValueAboveBar(true);
        prevalenceChart.setMaxVisibleValueCount(60);
        prevalenceChart.setScaleEnabled(true);
        
        // 设置X轴
        XAxis xAxis = prevalenceChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"男性", "女性", "合计"}));
        xAxis.setLabelCount(3);
        xAxis.setTextSize(12f);
        
        // 设置左侧Y轴
        YAxis leftAxis = prevalenceChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.1f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 关闭右侧Y轴
        prevalenceChart.getAxisRight().setEnabled(false);
        
        // 准备数据 - 只显示患病人数
        ArrayList<BarEntry> prevalenceCases = new ArrayList<>();
        prevalenceCases.add(new BarEntry(0, 6162198f)); // 男性
        prevalenceCases.add(new BarEntry(1, 10828629f)); // 女性 
        prevalenceCases.add(new BarEntry(2, 16990827f)); // 合计
        
        // 创建数据集
        BarDataSet casesDataSet = new BarDataSet(prevalenceCases, "患病人数（例）");
        casesDataSet.setColor(Color.rgb(156, 39, 176)); // 紫色
        casesDataSet.setValueTextSize(12f);
        casesDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.2f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 创建条形图
        BarData barData = new BarData(casesDataSet);
        barData.setBarWidth(0.6f);
        
        // 设置图表数据
        prevalenceChart.setData(barData);
        
        // 设置图例
        Legend legend = prevalenceChart.getLegend();
        legend.setEnabled(false); // 只有一个数据集，不需要图例
        
        // 刷新图表
        prevalenceChart.invalidate();
    }

    // 添加设置AD及其他痴呆YLL情况图表的方法
    private void setupYllChart() {
        // 设置图表基本属性
        yllChart.getDescription().setEnabled(false);
        yllChart.setDrawGridBackground(false);
        yllChart.setDrawBarShadow(false);
        yllChart.setHighlightFullBarEnabled(false);
        yllChart.setPinchZoom(false);
        yllChart.setDrawValueAboveBar(true);
        yllChart.setMaxVisibleValueCount(60);
        yllChart.setScaleEnabled(true);
        
        // 设置X轴
        XAxis xAxis = yllChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"男性", "女性", "合计"}));
        xAxis.setLabelCount(3);
        xAxis.setTextSize(12f);
        
        // 设置左侧Y轴
        YAxis leftAxis = yllChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.1f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 关闭右侧Y轴
        yllChart.getAxisRight().setEnabled(false);
        
        // 准备数据 - 使用实际YLL数据
        ArrayList<BarEntry> yllCases = new ArrayList<>();
        yllCases.add(new BarEntry(0, 2389383f)); // 男性
        yllCases.add(new BarEntry(1, 4234034f)); // 女性 
        yllCases.add(new BarEntry(2, 6623417f)); // 合计
        
        // 创建数据集
        BarDataSet casesDataSet = new BarDataSet(yllCases, "YLL数（人年）");
        casesDataSet.setColor(Color.rgb(0, 188, 212)); // 青色
        casesDataSet.setValueTextSize(12f);
        casesDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.2f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 创建条形图
        BarData barData = new BarData(casesDataSet);
        barData.setBarWidth(0.6f);
        
        // 设置图表数据
        yllChart.setData(barData);
        
        // 设置图例
        Legend legend = yllChart.getLegend();
        legend.setEnabled(false); // 只有一个数据集，不需要图例
        
        // 刷新图表
        yllChart.invalidate();
    }

    // 添加设置AD及其他痴呆YLD情况图表的方法
    private void setupYldChart() {
        // 设置图表基本属性
        yldChart.getDescription().setEnabled(false);
        yldChart.setDrawGridBackground(false);
        yldChart.setDrawBarShadow(false);
        yldChart.setHighlightFullBarEnabled(false);
        yldChart.setPinchZoom(false);
        yldChart.setDrawValueAboveBar(true);
        yldChart.setMaxVisibleValueCount(60);
        yldChart.setScaleEnabled(true);
        
        // 设置X轴
        XAxis xAxis = yldChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"男性", "女性", "合计"}));
        xAxis.setLabelCount(3);
        xAxis.setTextSize(12f);
        
        // 设置左侧Y轴
        YAxis leftAxis = yldChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.1f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 关闭右侧Y轴
        yldChart.getAxisRight().setEnabled(false);
        
        // 准备数据 - 使用实际YLD数据
        ArrayList<BarEntry> yldCases = new ArrayList<>();
        yldCases.add(new BarEntry(0, 1184781f)); // 男性
        yldCases.add(new BarEntry(1, 2275535f)); // 女性 
        yldCases.add(new BarEntry(2, 3460316f)); // 合计
        
        // 创建数据集
        BarDataSet casesDataSet = new BarDataSet(yldCases, "YLD数（人年）");
        casesDataSet.setColor(Color.rgb(76, 175, 80)); // 绿色
        casesDataSet.setValueTextSize(12f);
        casesDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.2f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 创建条形图
        BarData barData = new BarData(casesDataSet);
        barData.setBarWidth(0.6f);
        
        // 设置图表数据
        yldChart.setData(barData);
        
        // 设置图例
        Legend legend = yldChart.getLegend();
        legend.setEnabled(false); // 只有一个数据集，不需要图例
        
        // 刷新图表
        yldChart.invalidate();
    }

    // 添加设置AD及其他痴呆DALY情况图表的方法
    private void setupDalyChart() {
        // 设置图表基本属性
        dalyChart.getDescription().setEnabled(false);
        dalyChart.setDrawGridBackground(false);
        dalyChart.setDrawBarShadow(false);
        dalyChart.setHighlightFullBarEnabled(false);
        dalyChart.setPinchZoom(false);
        dalyChart.setDrawValueAboveBar(true);
        dalyChart.setMaxVisibleValueCount(60);
        dalyChart.setScaleEnabled(true);
        
        // 设置X轴
        XAxis xAxis = dalyChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"男性", "女性", "合计"}));
        xAxis.setLabelCount(3);
        xAxis.setTextSize(12f);
        
        // 设置左侧Y轴
        YAxis leftAxis = dalyChart.getAxisLeft();
        leftAxis.setAxisMinimum(0f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.1f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 关闭右侧Y轴
        dalyChart.getAxisRight().setEnabled(false);
        
        // 准备数据 - 使用实际DALY数据
        ArrayList<BarEntry> dalyCases = new ArrayList<>();
        dalyCases.add(new BarEntry(0, 3574164f)); // 男性
        dalyCases.add(new BarEntry(1, 6509569f)); // 女性 
        dalyCases.add(new BarEntry(2, 10083733f)); // 合计
        
        // 创建数据集
        BarDataSet casesDataSet = new BarDataSet(dalyCases, "DALY数（人年）");
        casesDataSet.setColor(Color.rgb(255, 152, 0)); // 橙色
        casesDataSet.setValueTextSize(12f);
        casesDataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                if (value >= 1000000) {
                    return String.format("%.2f百万", value / 1000000);
                } else if (value >= 1000) {
                    return String.format("%.0f千", value / 1000);
                }
                return String.format("%.0f", value);
            }
        });
        
        // 创建条形图
        BarData barData = new BarData(casesDataSet);
        barData.setBarWidth(0.6f);
        
        // 设置图表数据
        dalyChart.setData(barData);
        
        // 设置图例
        Legend legend = dalyChart.getLegend();
        legend.setEnabled(false); // 只有一个数据集，不需要图例
        
        // 刷新图表
        dalyChart.invalidate();
    }
}