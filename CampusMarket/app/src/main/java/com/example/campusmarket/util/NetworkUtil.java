package com.example.campusmarket.util;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 网络工具（第 9 章网络编程）：
 * 用 HttpURLConnection 发起 HTTP GET 请求，读取返回的 JSON，
 * 用 org.json.JSONObject 解析出“每日一句”的内容与出处。
 * 该方法为同步调用，必须在子线程中执行。
 */
public final class NetworkUtil {

    /** 返回 JSON 的公开接口：{"hitokoto":"...","from":"..."} */
    public static final String NOTICE_URL = "https://v1.hitokoto.cn/?encode=json&c=d&c=k";

    private NetworkUtil() {
    }

    /** 成功返回 "内容 —— 出处"，任何异常或非 200 响应返回空串 */
    public static String fetchNotice() {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(NOTICE_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setRequestProperty("Accept", "application/json");

            if (connection.getResponseCode() != 200) {
                return "";
            }
            InputStream in = connection.getInputStream();
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[1024];
            int len;
            while ((len = in.read(data)) > 0) {
                buffer.write(data, 0, len);
            }
            in.close();

            JSONObject json = new JSONObject(buffer.toString("UTF-8"));
            String text = json.optString("hitokoto", "");
            String from = json.optString("from", "");
            if (text.isEmpty()) {
                return "";
            }
            return from.isEmpty() ? text : text + " —— " + from;
        } catch (Exception e) {
            return "";
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
