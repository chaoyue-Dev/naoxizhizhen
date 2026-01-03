package com.example.myapplication.EntityClass;

import java.sql.Date;
import java.sql.Time;

public class Schedule {
    private int scheduleId;
    private int doctorId;
    private String doctorName;
    private String department;
    private String position;  // 医生职称
    private String specialty; // 医生专长
    private Date scheduleDate;
    private String startTime;
    private String endTime;
    private int maxPatients;
    private int currentPatients;
    private String status;
    
    // Getters and Setters
    public int getScheduleId() { return scheduleId; }
    public void setScheduleId(int scheduleId) { this.scheduleId = scheduleId; }
    
    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }
    
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    
    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }
    
    public Date getScheduleDate() { return scheduleDate; }
    public void setScheduleDate(Date scheduleDate) { this.scheduleDate = scheduleDate; }
    
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    
    public int getMaxPatients() { return maxPatients; }
    public void setMaxPatients(int maxPatients) { this.maxPatients = maxPatients; }
    
    public int getCurrentPatients() { return currentPatients; }
    public void setCurrentPatients(int currentPatients) { this.currentPatients = currentPatients; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    // 添加获取格式化时间段的方法
    public String getFormattedTimeSlot() {
        if (startTime == null || endTime == null) {
            return "时间未定";
        }
        return startTime + " - " + endTime;
    }
} 