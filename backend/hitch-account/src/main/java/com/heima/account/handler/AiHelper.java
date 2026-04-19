package com.heima.account.handler;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.heima.account.configuration.APIConfigProperties;
import com.heima.commons.enums.BusinessErrors;
import com.heima.commons.exception.BusinessRuntimeException;
import com.heima.modules.po.VehiclePO;
import okhttp3.*;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Component
public class AiHelper {
   @Autowired
    APIConfigProperties apiConfigProperties;
   @Autowired
    StringRedisTemplate stringRedisTemplate;

    private final static Logger logger = LoggerFactory.getLogger(AiHelper.class);

    final OkHttpClient HTTP_CLIENT = new OkHttpClient().newBuilder().build();
    final String ACCESS_TOKEN_NAME="baidu:access_token";
    final String CAR_BACK_URL="https://aip.baidubce.com/rest/2.0/ocr/v1/vehicle_license?access_token=";
    final String CAR_FRONT_URL="https://aip.baidubce.com/rest/2.0/ocr/v1/license_plate?access_token=";



    /*

    图像识别，获取车牌信息
    文档（行驶证识别）：https://cloud.baidu.com/doc/OCR/s/yk3h7y3ks
    文档（车牌识别）：https://cloud.baidu.com/doc/OCR/s/ck3h7y191
    获取车辆照片url
    将url下载到某个临时文件夹
    将文件编码为base64
    调百度AI接口，返回对应信息
    对比：行驶证车牌 和 车辆车牌是否一致
    如果一致，设置车牌信息，认证通过，身份变更为车主

    简化版业务流程（至少完成）：识别车辆车牌号即可

    * */


    public String getLicense(VehiclePO vehiclePO) throws IOException {
        //TODO:任务2.1-车辆信息验证代码编写-2day
        //判断redis是否有access_token，没有获取token并缓存
        String accessToken = stringRedisTemplate.opsForValue().get(ACCESS_TOKEN_NAME);
        if(StringUtils.isEmpty(accessToken) || accessToken==null){
            accessToken=generateAPIToken();
            if(accessToken!=null){
                long expireTime=30*24*3600L;
                stringRedisTemplate.opsForValue().set(ACCESS_TOKEN_NAME,accessToken,expireTime, TimeUnit.SECONDS);
            }else{
                throw new BusinessRuntimeException(BusinessErrors.AUTHENTICATION_ERROR,"获取百度token失败");
            }

        }
        //获取行驶证和车前身照片照片并base64编码
        String carBackPhotoUrl = vehiclePO.getCarBackPhoto();
        String carFrontPhotoUrl = vehiclePO.getCarFrontPhoto();
        String carBackPhotoBase64=imageUrlToBase64(carBackPhotoUrl);
        String carFrontPhotoBase64 = imageUrlToBase64(carFrontPhotoUrl);
        //拼接请求路径
        String getCarNumberByBackUrl=CAR_BACK_URL+accessToken;
        String getCarNumberByFrontUrl=CAR_FRONT_URL+accessToken;
        //向识别行驶证的大模型发送请求
        String carNumberBack=getCarNumberByBack(getCarNumberByBackUrl,carBackPhotoBase64);
        String carNumberFront=getCarNumberByFront(getCarNumberByFrontUrl,carFrontPhotoBase64);
        if(carNumberBack==null){
            throw new BusinessRuntimeException(BusinessErrors.DATA_NOT_EXIST,"无法识别行驶证车牌号");
        }
        if(carNumberFront==null){
            throw new BusinessRuntimeException(BusinessErrors.DATA_NOT_EXIST,"无法识别车前身车牌号");
        }
        if(!carNumberBack.equals(carNumberFront)){
            throw new BusinessRuntimeException(BusinessErrors.DATA_STATUS_ERROR,"行驶证与车辆车牌号不一致，请重新上传");
        }
        return carNumberBack;
    }


    public String generateAPIToken() throws IOException {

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
            String jsonResult=response.body().string();
            System.out.println(jsonResult);
            JSONObject jsonObject = JSON.parseObject(jsonResult);
            String accessToken=jsonObject.getString("access_token");
            return accessToken;
        } else {
            System.out.println("请求获取access_token失败");
            return null;
        }


    }
    public  String imageUrlToBase64(String imageUrl) throws IOException {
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
    public String getCarNumberByBack(String getCarNumberByBackUrl,String carBackPhotoBase64){
        RequestBody requestBody=new FormBody.Builder()
                .add("image",carBackPhotoBase64)
                .build();
        Request request=new Request.Builder()
                .url(getCarNumberByBackUrl)
                .post(requestBody)
                .build();

        try (Response response = HTTP_CLIENT.newCall(request).execute()){
            if(response.isSuccessful() ){
                JSONObject jsonResult = JSON.parseObject(response.body().string());


                // 2. 获取 "words_result" 这个内层 JSON 对象
                JSONObject wordsResult = jsonResult.getJSONObject("words_result");

                // 3. 在 words_result 中，获取 "号牌号码" 对象
                JSONObject plateNumberObj = wordsResult.getJSONObject("号牌号码");

                // 4. 最后，拿到 "words" 对应的值
                String plateNumber = plateNumberObj.getString("words");
                return plateNumber;

            }else{
                System.err.println("调用识别行驶证大模型失败"+response.code());

            }
        }catch (Exception e){
            System.out.println(e.getMessage());
        }
        return null;
    }
    private String getCarNumberByFront(String getCarNumberByFrontUrl, String carFrontPhotoBase64) {
        RequestBody requestBody=new FormBody.Builder()
                .add("image",carFrontPhotoBase64)
                .build();
        Request request=new Request.Builder()
                .url(getCarNumberByFrontUrl)
                .post(requestBody)
                .build();

        try (Response response = HTTP_CLIENT.newCall(request).execute()){
            if(response.isSuccessful() ){
                com.alibaba.fastjson.JSONObject jsonResult = JSON.parseObject(response.body().string());


                // 1. 获取 "words_result" 这个内层 JSON 对象
                JSONObject wordsResult = jsonResult.getJSONObject("words_result");

                // 2. 最后，拿到 "number" 对应的值
                String plateNumber = wordsResult.getString("number");
                return plateNumber;

            }else{
                System.err.println("调用识别车辆前身大模型失败"+response.code());

            }
        }catch (Exception e){
            System.out.println(e.getMessage());
        }
        return null;
    }


}
