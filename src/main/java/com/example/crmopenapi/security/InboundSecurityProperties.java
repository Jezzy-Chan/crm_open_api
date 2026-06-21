package com.example.crmopenapi.security;

import com.example.crmopenapi.fxiaoke.common.Texts;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "crm.security")
public class InboundSecurityProperties {

    private boolean enabled = true;

    private String apiKey;

    @NotBlank
    private String apiKeyHeader = "X-CRM-API-Key";

    private boolean allowBearerToken = true;

    private boolean signatureEnabled = false;

    private String signatureSecret;

    @NotBlank
    private String signatureHeader = "X-CRM-Signature";

    @NotBlank
    private String timestampHeader = "X-CRM-Timestamp";

    @NotBlank
    private String nonceHeader = "X-CRM-Nonce";

    @NotNull
    private Duration signatureTolerance = Duration.ofMinutes(5);

    @Min(8)
    private int maxNonceLength = 128;

    private boolean trustForwardedHeaders = false;

    @NotBlank
    private String clientIpHeader = "X-Forwarded-For";

    private List<String> publicPaths = new ArrayList<>(List.of(
            "/actuator/health",
            "/actuator/health/**",
            "/actuator/info",
            "/error"));

    @Min(1)
    private int maxRequestsPerWindow = 60;

    @NotNull
    private Duration rateLimitWindow = Duration.ofMinutes(1);

    @Min(1)
    private long maxBodyBytes = 1_048_576;

    @Min(32)
    private int maxCredentialLength = 4_096;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = Texts.trimToNull(apiKey);
    }

    public String getApiKeyHeader() {
        return apiKeyHeader;
    }

    public void setApiKeyHeader(String apiKeyHeader) {
        this.apiKeyHeader = apiKeyHeader;
    }

    public boolean isAllowBearerToken() {
        return allowBearerToken;
    }

    public void setAllowBearerToken(boolean allowBearerToken) {
        this.allowBearerToken = allowBearerToken;
    }

    public boolean isSignatureEnabled() {
        return signatureEnabled;
    }

    public void setSignatureEnabled(boolean signatureEnabled) {
        this.signatureEnabled = signatureEnabled;
    }

    public String getSignatureSecret() {
        return signatureSecret;
    }

    public void setSignatureSecret(String signatureSecret) {
        this.signatureSecret = Texts.trimToNull(signatureSecret);
    }

    public String getSignatureHeader() {
        return signatureHeader;
    }

    public void setSignatureHeader(String signatureHeader) {
        this.signatureHeader = signatureHeader;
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

    public Duration getSignatureTolerance() {
        return signatureTolerance;
    }

    public void setSignatureTolerance(Duration signatureTolerance) {
        this.signatureTolerance = signatureTolerance;
    }

    public int getMaxNonceLength() {
        return maxNonceLength;
    }

    public void setMaxNonceLength(int maxNonceLength) {
        this.maxNonceLength = maxNonceLength;
    }

    public boolean isTrustForwardedHeaders() {
        return trustForwardedHeaders;
    }

    public void setTrustForwardedHeaders(boolean trustForwardedHeaders) {
        this.trustForwardedHeaders = trustForwardedHeaders;
    }

    public String getClientIpHeader() {
        return clientIpHeader;
    }

    public void setClientIpHeader(String clientIpHeader) {
        this.clientIpHeader = clientIpHeader;
    }

    public List<String> getPublicPaths() {
        return publicPaths;
    }

    public void setPublicPaths(List<String> publicPaths) {
        this.publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
    }

    public int getMaxRequestsPerWindow() {
        return maxRequestsPerWindow;
    }

    public void setMaxRequestsPerWindow(int maxRequestsPerWindow) {
        this.maxRequestsPerWindow = maxRequestsPerWindow;
    }

    public Duration getRateLimitWindow() {
        return rateLimitWindow;
    }

    public void setRateLimitWindow(Duration rateLimitWindow) {
        this.rateLimitWindow = rateLimitWindow;
    }

    public long getMaxBodyBytes() {
        return maxBodyBytes;
    }

    public void setMaxBodyBytes(long maxBodyBytes) {
        this.maxBodyBytes = maxBodyBytes;
    }

    public int getMaxCredentialLength() {
        return maxCredentialLength;
    }

    public void setMaxCredentialLength(int maxCredentialLength) {
        this.maxCredentialLength = maxCredentialLength;
    }

    public boolean hasApiKey() {
        return Texts.hasText(apiKey);
    }

    public boolean hasSignatureSecret() {
        return Texts.hasText(signatureSecret);
    }

    @AssertTrue(message = "rateLimitWindow must be positive")
    public boolean isRateLimitWindowValid() {
        return rateLimitWindow != null
                && !rateLimitWindow.isZero()
                && !rateLimitWindow.isNegative();
    }

    @AssertTrue(message = "signatureTolerance must be positive")
    public boolean isSignatureToleranceValid() {
        return signatureTolerance != null
                && !signatureTolerance.isZero()
                && !signatureTolerance.isNegative();
    }
}
