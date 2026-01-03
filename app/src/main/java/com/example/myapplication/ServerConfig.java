package com.example.myapplication;

public class ServerConfig {
    // 服务器基础地址
    private static final String BASE_HOST = "192.168.177.207";
    
    // 针对Android模拟器的特殊配置
    private static final String EMULATOR_LOCALHOST = "192.168.177.207";//127.0.0.1
    
    // 数据库配置
    public static final String DB_HOST = BASE_HOST;
    public static final String DB_PORT = "3306";
    public static final String DB_URL = "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/db1";
    
    // Flask 服务配置
    public static final String FLASK_PORT = "5000";
    public static final String FLASK_BASE_URL = "http://" + BASE_HOST + ":" + FLASK_PORT;
    
    // Flask API 接口
    public static final String UPLOAD_URL = FLASK_BASE_URL + "/upload";
    public static final String DIAGNOSIS_URL = FLASK_BASE_URL + "/diagnosis";
    public static final String SLICES_URL = FLASK_BASE_URL + "/slices";
    
    // Ollama 服务配置
    public static final String OLLAMA_PORT = "11434";
    // 在模拟器上使用特殊主机地址，在实际设备上使用真实IP
    public static final String OLLAMA_HOST = EMULATOR_LOCALHOST; // 如果在实际设备上运行,改回BASE_HOST
    public static final String OLLAMA_BASE_URL = "http://" + OLLAMA_HOST + ":" + OLLAMA_PORT;
    
    // Ollama API 接口
    public static final String OLLAMA_CHAT_URL = OLLAMA_BASE_URL + "/api/chat";
    public static final String OLLAMA_GENERATE_URL = OLLAMA_BASE_URL + "/api/generate";
    public static final String OLLAMA_STATUS_URL = OLLAMA_BASE_URL + "/api/tags"; // 用于检查服务器状态
} 