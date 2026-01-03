package com.example.myapplication;

import android.util.Log;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import EntityClass.Doctor;

/**
 * 数据库帮助类，处理所有数据库操作
 */
public class DBHelper {
    private static final String TAG = "DBHelper";

    /**
     * 获取数据库连接
     * @return 数据库连接对象
     */
    public static Connection getConnection() {
        return MySQLConnection.getConnection();
    }

    /**
     * 测试数据库连接
     * @return 是否连接成功
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null;
        } catch (SQLException e) {
            Log.e(TAG, "数据库连接测试失败: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * 验证医生登录信息
     * @param doctorId 医生ID
     * @param password 密码
     * @return 如果验证成功，返回Doctor对象；否则返回null
     */
    public static Doctor verifyDoctorLogin(String doctorId, String password) {
        try (Connection conn = getConnection()) {
            if (conn == null) {
                Log.e(TAG, "无法连接到数据库");
                return null;
            }

            String sql = "SELECT * FROM doctors WHERE doctor_id = ? AND password = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, doctorId);
                stmt.setString(2, password);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        Doctor doctor = new Doctor();
                        doctor.setDoctorId(rs.getInt("doctor_id"));
                        doctor.setName(rs.getString("name"));
                        doctor.setDepartment(rs.getString("department"));
                        doctor.setPosition(rs.getString("position"));
                        doctor.setPhone(rs.getString("phone"));
                        return doctor;
                    }
                }
            }
        } catch (SQLException e) {
            Log.e(TAG, "验证医生登录失败: " + e.getMessage(), e);
        }
        return null;
    }
    
    /**
     * 获取医生信息
     * @param doctorId 医生ID
     * @return 医生对象
     */
    public static Doctor getDoctorById(int doctorId) {
        try (Connection conn = getConnection()) {
            if (conn == null) {
                Log.e(TAG, "无法连接到数据库");
                return null;
            }

            String sql = "SELECT * FROM doctors WHERE doctor_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, doctorId);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        Doctor doctor = new Doctor();
                        doctor.setDoctorId(rs.getInt("doctor_id"));
                        doctor.setName(rs.getString("name"));
                        doctor.setDepartment(rs.getString("department"));
                        doctor.setPosition(rs.getString("position"));
                        doctor.setPhone(rs.getString("phone"));
                        return doctor;
                    }
                }
            }
        } catch (SQLException e) {
            Log.e(TAG, "获取医生信息失败: " + e.getMessage(), e);
        }
        return null;
    }
} 