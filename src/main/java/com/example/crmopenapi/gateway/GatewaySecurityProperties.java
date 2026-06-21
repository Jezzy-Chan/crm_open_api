package com.example.crmopenapi.gateway;

import com.example.crmopenapi.fxiaoke.common.Texts;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "crm.gateway")
public class GatewaySecurityProperties {

    private boolean enabled = true;

    @Min(1)
    private long maxBodyBytes = 1_048_576;

    private List<String> publicPaths = new ArrayList<>(List.of(
            "/actuator/**",
            "/error"));

    @Valid
    @NotNull
    private Security security = new Security();

    @Valid
    @NotNull
    private RateLimit rateLimit = new RateLimit();

    @Valid
    private Map<String, Partner> partners = new LinkedHashMap<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getMaxBodyBytes() {
        return maxBodyBytes;
    }

    public void setMaxBodyBytes(long maxBodyBytes) {
        this.maxBodyBytes = maxBodyBytes;
    }

    public List<String> getPublicPaths() {
        return publicPaths;
    }

    public void setPublicPaths(List<String> publicPaths) {
        this.publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
    }

    public Security getSecurity() {
        return security;
    }

    public void setSecurity(Security security) {
        this.security = security == null ? new Security() : security;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit == null ? new RateLimit() : rateLimit;
    }

    public Map<String, Partner> getPartners() {
        return partners;
    }

    public void setPartners(Map<String, Partner> partners) {
        this.partners = partners == null ? Map.of() : new LinkedHashMap<>(partners);
    }

    public static class Security {

        @NotBlank
        private String appKeyHeader = "X-App-Key";

        @NotBlank
        private String timestampHeader = "X-Timestamp";

        @NotBlank
        private String nonceHeader = "X-Nonce";

        @NotBlank
        private String signatureHeader = "X-Signature";

        @NotNull
        private Duration timestampTolerance = Duration.ofMinutes(5);

        @NotNull
        private Duration nonceTtl = Duration.ofMinutes(10);

        @NotBlank
        private String nonceKeyPrefix = "crm:openapi:nonce:";

        @Min(8)
        private int maxNonceLength = 128;

        private boolean redisFailClosed = true;

        public String getAppKeyHeader() {
            return appKeyHeader;
        }

        public void setAppKeyHeader(String appKeyHeader) {
            this.appKeyHeader = appKeyHeader;
        }

        public String getTimestampHeader() {
            return timestampHeader;
        }

        public void setTimestampHeader(String timestampHeader) {
            this.timestampHeader = timestampHeader;
        }

        public String getNonceHeader() {
            return nonceHeader;
        }

        public void setNonceHeader(String nonceHeader) {
            this.nonceHeader = nonceHeader;
        }

        public String getSignatureHeader() {
            return signatureHeader;
        }

        public void setSignatureHeader(String signatureHeader) {
            this.signatureHeader = signatureHeader;
        }

        public Duration getTimestampTolerance() {
            return timestampTolerance;
        }

        public void setTimestampTolerance(Duration timestampTolerance) {
            this.timestampTolerance = timestampTolerance;
        }

        public Duration getNonceTtl() {
            return nonceTtl;
        }

        public void setNonceTtl(Duration nonceTtl) {
            this.nonceTtl = nonceTtl;
        }

        public String getNonceKeyPrefix() {
            return nonceKeyPrefix;
        }

        public void setNonceKeyPrefix(String nonceKeyPrefix) {
            this.nonceKeyPrefix = nonceKeyPrefix;
        }

        public int getMaxNonceLength() {
            return maxNonceLength;
        }

        public void setMaxNonceLength(int maxNonceLength) {
            this.maxNonceLength = maxNonceLength;
        }

        public boolean isRedisFailClosed() {
            return redisFailClosed;
        }

        public void setRedisFailClosed(boolean redisFailClosed) {
            this.redisFailClosed = redisFailClosed;
        }

        @AssertTrue(message = "timestampTolerance must be positive")
        public boolean isTimestampToleranceValid() {
            return timestampTolerance != null
                    && !timestampTolerance.isZero()
                    && !timestampTolerance.isNegative();
        }

        @AssertTrue(message = "nonceTtl must be positive")
        public boolean isNonceTtlValid() {
            return nonceTtl != null
                    && !nonceTtl.isZero()
                    && !nonceTtl.isNegative();
        }
    }

    public static class RateLimit {

        private boolean enabled = true;

        @Min(1)
        private int defaultPermits = 50;

        @NotNull
        private Duration window = Duration.ofSeconds(1);

        @NotBlank
        private String keyPrefix = "crm:openapi:rate:";

        private boolean redisFailOpen = true;

        private boolean includeHttpMethod = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getDefaultPermits() {
            return defaultPermits;
        }

        public void setDefaultPermits(int defaultPermits) {
            this.defaultPermits = defaultPermits;
        }

        public Duration getWindow() {
            return window;
        }

        public void setWindow(Duration window) {
            this.window = window;
        }

        public String getKeyPrefix() {
            return keyPrefix;
        }

        public void setKeyPrefix(String keyPrefix) {
            this.keyPrefix = keyPrefix;
        }

        public boolean isRedisFailOpen() {
            return redisFailOpen;
        }

        public void setRedisFailOpen(boolean redisFailOpen) {
            this.redisFailOpen = redisFailOpen;
        }

        public boolean isIncludeHttpMethod() {
            return includeHttpMethod;
        }

        public void setIncludeHttpMethod(boolean includeHttpMethod) {
            this.includeHttpMethod = includeHttpMethod;
        }

        @AssertTrue(message = "window must be positive")
        public boolean isWindowValid() {
            return window != null && !window.isZero() && !window.isNegative();
        }
    }

    public static class Partner {

        private boolean enabled = true;

        @NotBlank
        private String appSecret;

        private String tenantId;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getAppSecret() {
            return appSecret;
        }

        public void setAppSecret(String appSecret) {
            this.appSecret = Texts.trimToNull(appSecret);
        }

        public String getTenantId() {
            return tenantId;
        }

        public void setTenantId(String tenantId) {
            this.tenantId = Texts.trimToNull(tenantId);
        }
    }
}
