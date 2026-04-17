package com.heima.account;

import okhttp3.*;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.xml.ws.http.HTTPBinding;
import java.io.IOException;
import java.util.Base64;

@SpringBootTest
public class GetCarNumberByLicense {
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient();
    public static String imageUrlToBase64(String imageUrl) throws IOException {
        Request request = new Request.Builder()
                .url(imageUrl)
                .get()
                .build();
        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("下载图片失败，status=" + response.code());
            }
            byte[] bytes = response.body().bytes();
            return Base64.getEncoder().encodeToString(bytes);
        }
    }
    @Test
    public void getContent(){
        try{
            System.out.println(imageUrlToBase64("http://192.168.64.100:9005/hitch/1776421088901-545B7A5A048B47E285B883E983EE32A0.jpg"));
        }catch (IOException e){
            System.out.println(e.getMessage());
        }

    }
@Test
    public void getResult(){
        String base64Img=null;
        try {
             base64Img = imageUrlToBase64("http://192.168.64.100:9005/hitch/1776421088901-545B7A5A048B47E285B883E983EE32A0.jpg");
        }catch (IOException e){
            System.out.println(e.getMessage());
        }

        String access_token="24.8502d6d382d6d9eec1d3cea9a9c5b0c9.2592000.1779014776.282335-122926378";
    String url="https://aip.baidubce.com/rest/2.0/ocr/v1/vehicle_license?access_token="+access_token;
    RequestBody formBody = new FormBody.Builder()
            .add("image", base64Img)
            .build();

    // 5. 构建 POST 请求
    Request request = new Request.Builder()
            .url(url)
            .post(formBody)
            .build();

    // 6. 发送请求并打印结果
    try (Response response = HTTP_CLIENT.newCall(request).execute()) {
        if (response.isSuccessful() && response.body() != null) {
            System.out.println("识别成功，百度返回的数据：\n" + response.body().string());
        } else {
            System.err.println("识别失败，HTTP 状态码: " + response.code());
        }
    } catch (IOException e) {
        throw new RuntimeException(e);
    }
}
@Test
    public void getCarNumberByFrontCar(){
    String base64Img=null;
    try {
        base64Img = imageUrlToBase64("http://192.168.64.100:9005/hitch/1776421182268-752x0_q100_autohomecar__ChwEmmB5PfuAcjM1AAIn0HZgZrM052.jpg");
    }catch (IOException e){
        System.out.println(e.getMessage());
    }

    String access_token="24.8502d6d382d6d9eec1d3cea9a9c5b0c9.2592000.1779014776.282335-122926378";
    String url="https://aip.baidubce.com/rest/2.0/ocr/v1/license_plate?access_token="+access_token;
    RequestBody formBody = new FormBody.Builder()
            .add("image", base64Img)
            .build();

    // 5. 构建 POST 请求
    Request request = new Request.Builder()
            .url(url)
            .post(formBody)
            .build();

    // 6. 发送请求并打印结果
    try (Response response = HTTP_CLIENT.newCall(request).execute()) {
        if (response.isSuccessful() && response.body() != null) {
            System.out.println("识别车前身照成功，百度返回的数据：\n" + response.body().string());
        } else {
            System.err.println("识别失败，HTTP 状态码: " + response.code());
        }
    } catch (IOException e) {
        throw new RuntimeException(e);
    }
}

}
