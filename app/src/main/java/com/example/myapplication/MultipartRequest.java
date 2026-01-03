package com.example.myapplication;

import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.HttpHeaderParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.HashMap;
import java.util.Map;

public class MultipartRequest extends Request<String> {
    private static final String TAG = "MultipartRequest";
    private static final String BOUNDARY = "Boundary-" + System.currentTimeMillis();
    private static final String LINE_FEED = "\r\n";
    
    private final Response.Listener<String> mListener;
    private final File mFilePart;
    private final Map<String, String> mStringPart;
    
    public MultipartRequest(String url, File file, Response.Listener<String> listener,
                          Response.ErrorListener errorListener) {
        super(Method.POST, url, errorListener);
        mListener = listener;
        mFilePart = file;
        mStringPart = new HashMap<>();
    }
    
    @Override
    public String getBodyContentType() {
        return "multipart/form-data;boundary=" + BOUNDARY;
    }
    
    @Override
    public byte[] getBody() throws AuthFailureError {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            // 添加文本参数
            for (Map.Entry<String, String> entry : mStringPart.entrySet()) {
                bos.write(("--" + BOUNDARY + LINE_FEED).getBytes());
                bos.write(("Content-Disposition: form-data; name=\"" + entry.getKey() + "\"" + LINE_FEED).getBytes());
                bos.write(LINE_FEED.getBytes());
                bos.write(entry.getValue().getBytes());
                bos.write(LINE_FEED.getBytes());
            }
            
            // 添加文件
            if (mFilePart != null) {
                bos.write(("--" + BOUNDARY + LINE_FEED).getBytes());
                bos.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + mFilePart.getName() + "\"" + LINE_FEED).getBytes());
                bos.write(("Content-Type: application/octet-stream" + LINE_FEED).getBytes());
                bos.write(LINE_FEED.getBytes());
                
                FileInputStream fis = new FileInputStream(mFilePart);
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    bos.write(buffer, 0, bytesRead);
                }
                fis.close();
                bos.write(LINE_FEED.getBytes());
            }
            
            // 结束标记
            bos.write(("--" + BOUNDARY + "--" + LINE_FEED).getBytes());
        } catch (IOException e) {
            Log.e(TAG, "Error writing request body", e);
        }
        return bos.toByteArray();
    }
    
    @Override
    protected Response<String> parseNetworkResponse(NetworkResponse response) {
        String parsed;
        try {
            parsed = new String(response.data, HttpHeaderParser.parseCharset(response.headers));
        } catch (UnsupportedEncodingException e) {
            parsed = new String(response.data);
        }
        return Response.success(parsed, HttpHeaderParser.parseCacheHeaders(response));
    }
    
    @Override
    protected void deliverResponse(String response) {
        mListener.onResponse(response);
    }

    @Override
    public void deliverError(VolleyError error) {
        super.deliverError(error);
    }
} 