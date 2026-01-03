package com.example.myapplication;

import java.sql.Connection;
import java.sql.DriverManager;

public class MySQLConnection {
    private static final String USER = "dk";
    private static final String PASSWORD = "123123";

    public static Connection getConnection() {
        try {
            Class.forName("com.mysql.jdbc.Driver");
            return DriverManager.getConnection(ServerConfig.DB_URL, USER, PASSWORD);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
