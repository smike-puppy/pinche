package com.heima.account;

import com.heima.account.configuration.APIConfigProperties;
import okhttp3.*;
// 【关键修改 1】：必须导入 jupiter 的 Test
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;

@SpringBootTest
public class APITokenTest {

    static final OkHttpClient HTTP_CLIENT = new OkHttpClient().newBuilder().build();

    @Autowired
    APIConfigProperties apiConfigProperties;

    // 【关键修改 2】：直接在方法签名上抛出 IOException，抛弃繁琐的 try-catch
    @Test
    public void generateAPIToken() throws IOException {

        MediaType mediaType = MediaType.parse("application/json");
        RequestBody body = RequestBody.create(mediaType, "");

        String url = String.format(
                "https://aip.baidubce.com/oauth/2.0/token?client_id=%s&client_secret=%s&grant_type=client_credentials",
                apiConfigProperties.getApikey(),
                apiConfigProperties.getSecretkey()
        );

        Request request = new Request.Builder()
                .url(url)
                .method("POST", body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .build();

        // 【关键修改 3】：所有的网络请求和读取都在同一个作用域内，且被 throws 覆盖
        Response response = HTTP_CLIENT.newCall(request).execute();

        // 增加一个严谨的判空逻辑，防止请求失败时 body() 为 null 导致二次报错
        if (response.isSuccessful() && response.body() != null) {
            System.out.println(response.body().string());
        } else {
            System.err.println("请求失败，状态码：" + response.code());
        }
    }
}