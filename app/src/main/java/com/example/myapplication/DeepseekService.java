package com.example.myapplication;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.util.Log;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.TimeoutError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkResponse;
import org.json.JSONException;
import android.net.NetworkInfo;
import android.net.NetworkInfo.State;
import com.android.volley.toolbox.StringRequest;

public class DeepseekService {
    private static final String TAG = "DeepseekService";
    private static final Pattern THINK_PATTERN = Pattern.compile("<think>(.*?)</think>", Pattern.DOTALL);
    private static DeepseekService instance;
    private final RequestQueue requestQueue;
    private final Context context;

    private DeepseekService(Context context) {
        this.context = context;
        requestQueue = Volley.newRequestQueue(context);
    }

    public static synchronized DeepseekService getInstance(Context context) {
        if (instance == null) {
            instance = new DeepseekService(context);
        }
        return instance;
    }

    public interface ChatCallback {
        void onResponse(String response);
        void onError(String error);
    }

    public void sendChatMessage(String message, final ChatCallback callback) {
        // 检查网络连接
        if (!isNetworkAvailable()) {
            callback.onError("网络连接不可用");
            return;
        }

        String url = ServerConfig.OLLAMA_GENERATE_URL;
        Log.d(TAG, "Sending request to: " + url);
        
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("model", "deepseek-r1:7b");
            jsonBody.put("prompt", message);
            jsonBody.put("stream", false);
            
            // 添加 options 参数
            JSONObject options = new JSONObject();
            options.put("temperature", 1);
            jsonBody.put("options", options);

            JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                jsonBody,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        try {
                            // 检查响应格式
                            if (response.has("response")) {
                                String result = response.getString("response");
                                String processedResult = processThinkTags(result);
                                callback.onResponse(processedResult);
                            } else {
                                Log.e(TAG, "Invalid response format: " + response.toString());
                                callback.onError("无效的响应格式");
                            }
                        } catch (JSONException e) {
                            Log.e(TAG, "Error parsing response", e);
                            callback.onError("解析响应失败");
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e(TAG, "Error making request", error);
                        String errorMessage = error.getMessage();
                        if (errorMessage != null && errorMessage.contains("timeout")) {
                            callback.onError("请求超时，请检查网络连接和服务器状态");
                        } else {
                            callback.onError("请求失败: " + errorMessage);
                        }
                    }
                }
            ) {
                @Override
                public Map<String, String> getHeaders() {
                    Map<String, String> headers = new HashMap<>();
                    headers.put("Content-Type", "application/json");
                    return headers;
                }
            };

            // 设置更短的超时时间
            request.setRetryPolicy(new DefaultRetryPolicy(
                30000, // 30秒超时
                2, // 最多重试2次
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
            ));

            requestQueue.add(request);
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request body", e);
            callback.onError("创建请求失败");
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }

    private static String processThinkTags(String response) {
        if (response == null) {
            return "";
        }
        
        // 移除思考标签内容
        Matcher matcher = THINK_PATTERN.matcher(response);
        String processed = matcher.replaceAll("");
        
        // 移除多余的空白行
        processed = processed.replaceAll("(?m)^\\s*$\\n", "");
        
        // 移除开头的空白行
        processed = processed.replaceAll("^\\s*\\n+", "");
        
        // 移除结尾的空白行
        processed = processed.replaceAll("\\n+\\s*$", "");
        
        return processed;
    }

    public interface ThinkTagsCallback {
        void onSuccess(String result);
        void onError(String error);
    }

    // 测试服务器连接
    public void testConnection(final ChatCallback callback) {
        String url = ServerConfig.OLLAMA_STATUS_URL;
        Log.d(TAG, "测试连接: " + url);
        
        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.GET,
            url,
            null,
            response -> {
                Log.d(TAG, "连接成功: " + url);
                callback.onResponse("连接成功");
            },
            error -> {
                Log.e(TAG, "连接失败: " + url, error);
                String errorMessage = "无法连接到服务器: " + url;
                if (error instanceof TimeoutError) {
                    errorMessage = "连接服务器超时，请检查服务器地址是否正确且服务是否运行";
                }
                callback.onError(errorMessage);
            }
        );
        
        request.setRetryPolicy(new DefaultRetryPolicy(
            5000, // 5秒超时
            1, // 最多重试1次
            DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));
        
        requestQueue.add(request);
    }
} 