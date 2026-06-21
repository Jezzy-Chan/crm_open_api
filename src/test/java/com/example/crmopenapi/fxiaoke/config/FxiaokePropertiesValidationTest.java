package com.example.crmopenapi.fxiaoke.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class FxiaokePropertiesValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void openApiPropertiesValidateUrlPathAndDurations() {
        FxiaokeOpenApiProperties properties = validOpenApiProperties();

        assertThat(validator.validate(properties)).isEmpty();

        properties.setBaseUrl("ftp://bad.example");
        assertThat(validator.validate(properties)).anyMatch(v -> v.getMessage().contains("http(s)"));
        properties = validOpenApiProperties();
        properties.setTokenPath("oauth2.0/token");
        assertThat(validator.validate(properties)).anyMatch(v -> v.getMessage().contains("tokenPath"));
        properties = validOpenApiProperties();
        properties.setRefreshCheckInterval(Duration.ZERO);
        assertThat(validator.validate(properties)).anyMatch(v -> v.getMessage().contains("refreshCheckInterval"));
    }

    @Test
    void rabbitPropertiesValidateRetryAndNames() {
        FxiaokeRabbitProperties properties = new FxiaokeRabbitProperties();

        assertThat(validator.validate(properties)).isEmpty();

        properties.setRetryDelay(Duration.ZERO);
        assertThat(validator.validate(properties)).anyMatch(v -> v.getMessage().contains("retryDelay"));
        properties = new FxiaokeRabbitProperties();
        properties.setMaxAttempts(0);
        assertThat(validator.validate(properties)).anyMatch(v -> v.getPropertyPath().toString().equals("maxAttempts"));
        properties = new FxiaokeRabbitProperties();
        properties.setQueueName(" ");
        assertThat(validator.validate(properties)).anyMatch(v -> v.getPropertyPath().toString().equals("queueName"));
    }

    private FxiaokeOpenApiProperties validOpenApiProperties() {
        FxiaokeOpenApiProperties properties = new FxiaokeOpenApiProperties();
        properties.setBaseUrl("https://open.fxiaoke.example");
        properties.setAppId("app");
        properties.setAppSecret("secret");
        properties.setPermanentCode("code");
        properties.setFsUserId("user");
        return properties;
    }
}
