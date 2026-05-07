package com.heima.account.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "baidu")
public class APIConfigProperties {
    private String apikey;
    private String secretkey;
}
