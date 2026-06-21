package com.example.crmopenapi.audit;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ApiCallAuditProperties.class)
public class ApiCallAuditConfiguration {
}
