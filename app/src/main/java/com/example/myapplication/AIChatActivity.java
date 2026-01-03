package com.example.myapplication;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class AIChatActivity extends AppCompatActivity {

    private static final String TAG = "AIChatActivity";
    
    private RecyclerView recyclerMessages;
    private EditText etMessage;
    private ImageButton btnSend;
    private MaterialToolbar toolbar;
    private ProgressBar progressBar;
    private ChatAdapter chatAdapter;
    private DeepseekService deepseekService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_chat);

        // 初始化 DeepseekService 实例
        deepseekService = DeepseekService.getInstance(this);
        
        // 初始化视图
        recyclerMessages = findViewById(R.id.recyclerMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        toolbar = findViewById(R.id.titleLayout);
        progressBar = findViewById(R.id.progressBar);

        // 设置RecyclerView
        recyclerMessages.setLayoutManager(new LinearLayoutManager(this));
        chatAdapter = new ChatAdapter();
        recyclerMessages.setAdapter(chatAdapter);

        // 添加欢迎消息
        chatAdapter.addMessage(new ChatMessage("您好，我是基于deepseek-r1:7b模型的AI助手，请问有什么我可以帮助您的？", ChatMessage.TYPE_AI));
        
        // 测试Ollama服务器连接
        testServerConnection();

        // 设置发送按钮点击事件
        btnSend.setOnClickListener(v -> {
            String message = etMessage.getText().toString().trim();
            if (!message.isEmpty()) {
                // 添加用户消息
                addMessage(message, true);
                etMessage.setText("");
                
                // 发送消息到 AI
                deepseekService.sendChatMessage(message, new DeepseekService.ChatCallback() {
                    @Override
                    public void onResponse(String response) {
                        runOnUiThread(() -> {
                            // 添加 AI 回复
                            addMessage(response, false);
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            Toast.makeText(AIChatActivity.this, error, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            }
        });

        // 设置返回按钮点击事件
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void addMessage(String message, boolean isUser) {
        int type = isUser ? ChatMessage.TYPE_USER : ChatMessage.TYPE_AI;
        ChatMessage chatMessage = new ChatMessage(message, type);
        chatAdapter.addMessage(chatMessage);
        recyclerMessages.scrollToPosition(chatAdapter.getItemCount() - 1);
    }

    private void testServerConnection() {
        progressBar.setVisibility(View.VISIBLE);
        deepseekService.testConnection(new DeepseekService.ChatCallback() {
            @Override
            public void onResponse(String response) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    // 连接成功，不需要显示任何提示
                    Log.d(TAG, "服务器连接测试成功");
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    // 显示连接错误提示
                    Toast.makeText(AIChatActivity.this, "服务器连接失败: " + error, Toast.LENGTH_LONG).show();
                    chatAdapter.addMessage(new ChatMessage("警告：服务器连接失败。可能原因：\n1. Ollama服务未运行\n2. 网络连接问题\n3. 服务器地址配置错误\n\n请检查服务器设置，确保Ollama服务正常运行。", ChatMessage.TYPE_AI));
                });
            }
        });
    }
} 