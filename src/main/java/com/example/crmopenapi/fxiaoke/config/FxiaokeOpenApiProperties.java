package com.example.crmopenapi.fxiaoke.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "fxiaoke.openapi")
public class FxiaokeOpenApiProperties {

    /**
     * Fxiaoke OpenAPI V2 base URL, for example https://open.fxiaoke.com.
     */
    @NotBlank
    private String baseUrl;

    @NotBlank
    private String appId;

    @NotBlank
    private String appSecret;

    @NotBlank
    private String permanentCode;

    /**
     * OpenAPI V2 public header x-fs-userid. Client credentials mode allows using an employee id
     * to access APIs, so keep it tenant-configurable rather than deriving it from openUserId.
     */
    @NotBlank
    private String fsUserId;

    /**
     * Token endpoint path. Auth uses a RestClient without the business request interceptor.
     */
    @NotBlank
    private String tokenPath = "/oauth2.0/token";

    /**
     * Refresh skew leaves room for Redis clock drift, network jitter, and multi-instance scheduling.
     */
    @NotNull
    private Duration refreshSkew = Duration.ofMinutes(10);

    @NotNull
    private Duration refreshCheckInterval = Duration.ofMinutes(1);

    @NotBlank
    private String redisTokenKey = "fxiaoke:openapi:access-token";

    @NotBlank
    private String redisRefreshLockKey = "fxiaoke:openapi:access-token:refresh-lock";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }

    public String getPermanentCode() {
        return permanentCode;
    }

    public void setPermanentCode(String permanentCode) {
        this.permanentCode = permanentCode;
    }

    public String getFsUserId() {
        return fsUserId;
    }

    public void setFsUserId(String fsUserId) {
        this.fsUserId = fsUserId;
    }

    public String getTokenPath() {
        return tokenPath;
    }

    public void setTokenPath(String tokenPath) {
        this.tokenPath = tokenPath;
    }

    public Duration getRefreshSkew() {
        return refreshSkew;
    }

    public void setRefreshSkew(Duration refreshSkew) {
        this.refreshSkew = refreshSkew;
    }

    public Duration getRefreshCheckInterval() {
        return refreshCheckInterval;
    }

    public void setRefreshCheckInterval(Duration refreshCheckInterval) {
        this.refreshCheckInterval = refreshCheckInterval;
    }

    public String getRedisTokenKey() {
        return redisTokenKey;
    }

    public void setRedisTokenKey(String redisTokenKey) {
        this.redisTokenKey = redisTokenKey;
    }

    public String getRedisRefreshLockKey() {
        return redisRefreshLockKey;
    }

    public void setRedisRefreshLockKey(String redisRefreshLockKey) {
        this.redisRefreshLockKey = redisRefreshLockKey;
    }

    @AssertTrue(message = "baseUrl must be an absolute http(s) URL")
    public boolean isBaseUrlValid() {
        if (baseUrl == null || baseUrl.isBlank()) {
            return true;
        }
        try {
            URI uri = URI.create(baseUrl);
            String scheme = uri.getScheme();
            return uri.isAbsolute()
                    && uri.getHost() != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    @AssertTrue(message = "tokenPath must start with /")
    public boolean isTokenPathValid() {
        return tokenPath == null || tokenPath.isBlank() || tokenPath.startsWith("/");
    }

    @AssertTrue(message = "refreshSkew must not be negative")
    public boolean isRefreshSkewValid() {
        return refreshSkew != null && !refreshSkew.isNegative();
    }

    @AssertTrue(message = "refreshCheckInterval must be positive")
    public boolean isRefreshCheckIntervalValid() {
        return refreshCheckInterval != null
                && !refreshCheckInterval.isZero()
                && !refreshCheckInterval.isNegative();
    }
}
