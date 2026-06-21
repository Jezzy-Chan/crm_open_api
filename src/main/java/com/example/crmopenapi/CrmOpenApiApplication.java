package com.example.crmopenapi;

import com.example.crmopenapi.fxiaoke.config.FxiaokeOpenApiProperties;
import com.example.crmopenapi.fxiaoke.config.FxiaokeRabbitProperties;
import com.example.crmopenapi.gateway.GatewaySecurityProperties;
import com.example.crmopenapi.security.InboundSecurityProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
@EnableConfigurationProperties({
        FxiaokeOpenApiProperties.class,
        FxiaokeRabbitProperties.class,
        GatewaySecurityProperties.class,
        InboundSecurityProperties.class
})
public class CrmOpenApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(CrmOpenApiApplication.class, args);
    }
}
