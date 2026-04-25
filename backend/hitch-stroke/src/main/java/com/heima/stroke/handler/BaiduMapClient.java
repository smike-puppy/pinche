package com.heima.stroke.handler;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.heima.commons.domin.bo.RoutePlanResultBO;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class BaiduMapClient {

    @Value("${baidu.map.api}")
    private String api;

    @Value("${baidu.map.ak}")
    private String ak;

    private final static Logger logger = LoggerFactory.getLogger(BaiduMapClient.class);

    // 推荐在企业级项目中将 OkHttpClient 作为一个 @Bean 交给 Spring 管理，实现连接池复用。
    // 这里为了直观演示，直接实例化。
    private final OkHttpClient httpClient = new OkHttpClient();

    public RoutePlanResultBO pathPlanning(String origins, String destinations) {
        // 1. 优雅构建带参数的 URL，HttpUrl.Builder 会自动处理 UTF-8 和特殊字符的转码
        HttpUrl.Builder urlBuilder = HttpUrl.parse(api).newBuilder();
        urlBuilder.addQueryParameter("origins", origins);
        urlBuilder.addQueryParameter("destinations", destinations);
        urlBuilder.addQueryParameter("ak", ak);
        String requestUrl = urlBuilder.build().toString();

        // 2. 构建 GET 请求
        Request request = new Request.Builder()
                .url(requestUrl)
                .get()
                .build();

        // 3. 执行网络请求（try-with-resources 语法会自动安全关闭底层资源）
        try (Response response = httpClient.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                logger.error("调用百度地图API网络失败，HTTP状态码：{}", response.code());
                return null;
            }

            // 获取 API 返回的 JSON 纯文本字符串
            String responseBody = response.body().string();
            logger.info("百度API返回结果：{}", responseBody);

            // 4. 使用 Fastjson 解析结果
            JSONObject jsonObject = JSON.parseObject(responseBody);

            // 百度 API 的业务状态码 0 代表成功
            if (jsonObject.getInteger("status") != 0) {
                logger.error("百度地图算路失败，错误信息：{}", jsonObject.getString("message"));
                return null;
            }

            // 百度 API 支持批量算路，所以 result 是一个数组
            JSONArray resultArray = jsonObject.getJSONArray("result");
            if (resultArray != null && !resultArray.isEmpty()) {
                // 我们当前只查了一对起点和终点，所以直接取第 0 项数据
                JSONObject firstResult = resultArray.getJSONObject(0);

                // 核心：Fastjson 直接将 JSONObject 一键转为你的实体类 BO 对象
                return firstResult.toJavaObject(RoutePlanResultBO.class);
            }

        } catch (IOException e) {
            logger.error("请求百度地图API发生网络异常", e);
        }

        return null; // 异常或无数据时返回 null
    }
}