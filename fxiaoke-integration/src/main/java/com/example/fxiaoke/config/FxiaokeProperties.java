package com.example.fxiaoke.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Data
@Validated
@ConfigurationProperties(prefix = "fxiaoke")
public class FxiaokeProperties {

    @NotBlank
    private String host;

    @NotBlank
    private String tokenPath;

    @NotBlank
    private String appId;

    @NotBlank
    private String appSecret;

    @NotBlank
    private String permanentCode;

    private boolean mockEnabled = true;

    private Duration tokenRefreshSkew = Duration.ofMinutes(2);

    @Valid
    private Retry retry = new Retry();

    @Data
    public static class Retry {
        @Min(1)
        private int maxAttempts = 3;

        @Min(1)
        private long initialInterval = 500;

        private double multiplier = 2.0;

        @Min(1)
        private long maxInterval = 3000;
    }
}
