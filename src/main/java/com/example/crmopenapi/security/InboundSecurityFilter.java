package com.example.crmopenapi.security;

import com.example.crmopenapi.fxiaoke.common.Texts;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@ConditionalOnProperty(prefix = "crm.security.legacy", name = "enabled", havingValue = "true")
public class InboundSecurityFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String JSON_CONTENT_TYPE = "application/json;charset=UTF-8";
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String SIGNATURE_PREFIX = "sha256=";

    private final InboundSecurityProperties properties;
    private final FixedWindowRateLimiter rateLimiter;
    private final Clock clock;
    private final Cache<String, Boolean> nonceCache;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public InboundSecurityFilter(InboundSecurityProperties properties) {
        this(properties, new FixedWindowRateLimiter(), Clock.systemUTC());
    }

    InboundSecurityFilter(InboundSecurityProperties properties,
                          FixedWindowRateLimiter rateLimiter,
                          Clock clock) {
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
        this.nonceCache = Caffeine.newBuilder()
                .maximumSize(100_000)
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        applySecurityHeaders(response);
        if (!properties.isEnabled() || publicPath(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!bodySizeAllowed(request)) {
            reject(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "request_body_too_large");
            return;
        }

        String clientId = clientId(request);
        if (!rateLimiter.tryAcquire(
                "client:" + clientId,
                properties.getMaxRequestsPerWindow(),
                properties.getRateLimitWindow())) {
            response.setHeader("Retry-After", retryAfterSeconds(properties.getRateLimitWindow()));
            reject(response, 429, "too_many_requests");
            return;
        }

        if (!properties.hasApiKey()) {
            reject(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "api_key_not_configured");
            return;
        }

        if (!authenticated(request)) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "unauthorized");
            return;
        }

        HttpServletRequest safeRequest = request;
        if (properties.isSignatureEnabled()) {
            if (!properties.hasSignatureSecret()) {
                reject(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "signature_secret_not_configured");
                return;
            }
            CachedBodyRequest cachedRequest;
            try {
                cachedRequest = CachedBodyRequest.from(request, properties.getMaxBodyBytes());
            } catch (RequestBodyTooLargeException ex) {
                reject(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "request_body_too_large");
                return;
            }
            SignatureStatus signatureStatus = signatureStatus(cachedRequest, clientId);
            if (signatureStatus != SignatureStatus.VALID) {
                reject(response, HttpServletResponse.SC_UNAUTHORIZED, signatureStatus.errorCode());
                return;
            }
            safeRequest = cachedRequest;
        }

        filterChain.doFilter(safeRequest, response);
    }

    private void applySecurityHeaders(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Cache-Control", "no-store");
    }

    private boolean publicPath(HttpServletRequest request) {
        String path = requestPath(request);
        return properties.getPublicPaths().stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    private String requestPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (Texts.hasText(contextPath) && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private boolean bodySizeAllowed(HttpServletRequest request) {
        long contentLength = request.getContentLengthLong();
        return contentLength < 0 || contentLength <= properties.getMaxBodyBytes();
    }

    private boolean authenticated(HttpServletRequest request) {
        String credential = credential(request);
        if (!Texts.hasText(credential) || credential.length() > properties.getMaxCredentialLength()) {
            return false;
        }
        return constantTimeEquals(properties.getApiKey(), credential);
    }

    private String credential(HttpServletRequest request) {
        String headerCredential = Texts.trimToNull(request.getHeader(properties.getApiKeyHeader()));
        if (headerCredential != null) {
            return headerCredential;
        }
        if (!properties.isAllowBearerToken()) {
            return null;
        }
        String authorization = Texts.trimToNull(request.getHeader("Authorization"));
        if (authorization != null && authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return Texts.trimToNull(authorization.substring(BEARER_PREFIX.length()));
        }
        return null;
    }

    private boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = actual.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, actualBytes);
    }

    private SignatureStatus signatureStatus(CachedBodyRequest request, String clientId) {
        String timestamp = Texts.trimToNull(request.getHeader(properties.getTimestampHeader()));
        String nonce = Texts.trimToNull(request.getHeader(properties.getNonceHeader()));
        String signature = normalizeSignature(request.getHeader(properties.getSignatureHeader()));
        if (timestamp == null || nonce == null || signature == null) {
            return SignatureStatus.INVALID_SIGNATURE;
        }
        if (nonce.length() > properties.getMaxNonceLength()) {
            return SignatureStatus.INVALID_SIGNATURE;
        }
        Instant signedAt = parseTimestamp(timestamp);
        if (signedAt == null || outsideTolerance(signedAt)) {
            return SignatureStatus.INVALID_TIMESTAMP;
        }

        String nonceKey = clientId + ":" + nonce;
        if (nonceCache.getIfPresent(nonceKey) != null) {
            return SignatureStatus.REPLAY_DETECTED;
        }

        String expected = hmacBase64(canonicalString(request, timestamp, nonce));
        if (!constantTimeEquals(expected, signature)) {
            return SignatureStatus.INVALID_SIGNATURE;
        }
        nonceCache.put(nonceKey, Boolean.TRUE);
        return SignatureStatus.VALID;
    }

    private String canonicalString(CachedBodyRequest request, String timestamp, String nonce) {
        return request.getMethod().toUpperCase(Locale.ROOT)
                + "\n" + requestPath(request)
                + "\n" + Texts.trimToEmpty(request.getQueryString())
                + "\n" + timestamp
                + "\n" + nonce
                + "\n" + sha256Hex(request.body());
    }

    private String normalizeSignature(String signature) {
        String value = Texts.trimToNull(signature);
        if (value == null) {
            return null;
        }
        if (value.regionMatches(true, 0, SIGNATURE_PREFIX, 0, SIGNATURE_PREFIX.length())) {
            return Texts.trimToNull(value.substring(SIGNATURE_PREFIX.length()));
        }
        return value;
    }

    private Instant parseTimestamp(String timestamp) {
        try {
            long value = Long.parseLong(timestamp);
            return timestamp.length() <= 10
                    ? Instant.ofEpochSecond(value)
                    : Instant.ofEpochMilli(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean outsideTolerance(Instant signedAt) {
        Duration age = Duration.between(signedAt, Instant.now(clock)).abs();
        return age.compareTo(properties.getSignatureTolerance()) > 0;
    }

    private String hmacBase64(String canonical) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(properties.getSignatureSecret().getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return Base64.getEncoder().encodeToString(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute request signature", ex);
        }
    }

    private String sha256Hex(byte[] body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(body));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute request body digest", ex);
        }
    }

    private String clientId(HttpServletRequest request) {
        if (properties.isTrustForwardedHeaders()) {
            String forwarded = firstForwardedAddress(request.getHeader(properties.getClientIpHeader()));
            if (forwarded != null) {
                return forwarded;
            }
        }
        String remoteAddress = Texts.trimToNull(request.getRemoteAddr());
        return remoteAddress == null ? "unknown" : remoteAddress;
    }

    private String firstForwardedAddress(String header) {
        String value = Texts.trimToNull(header);
        if (value == null) {
            return null;
        }
        String first = Texts.trimToNull(value.split(",", 2)[0]);
        if (first == null || first.length() > 128) {
            return null;
        }
        return first.toLowerCase(Locale.ROOT);
    }

    private String retryAfterSeconds(Duration window) {
        return String.valueOf(Math.max(1, window.toSeconds()));
    }

    private void reject(HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setContentType(JSON_CONTENT_TYPE);
        response.getWriter().write("{\"error\":\"" + code + "\"}");
    }

    private enum SignatureStatus {
        VALID(null),
        INVALID_SIGNATURE("invalid_signature"),
        INVALID_TIMESTAMP("invalid_timestamp"),
        REPLAY_DETECTED("replay_detected");

        private final String errorCode;

        SignatureStatus(String errorCode) {
            this.errorCode = errorCode;
        }

        private String errorCode() {
            return errorCode;
        }
    }

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        private static CachedBodyRequest from(HttpServletRequest request, long maxBodyBytes) throws IOException {
            return new CachedBodyRequest(request, readBody(request.getInputStream(), maxBodyBytes));
        }

        private byte[] body() {
            return body.clone();
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    throw new UnsupportedOperationException("Async request body reads are not supported");
                }

                @Override
                public int read() {
                    return input.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }

        private static byte[] readBody(InputStream input, long maxBodyBytes) throws IOException {
            java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > maxBodyBytes) {
                    throw new RequestBodyTooLargeException();
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    private static class RequestBodyTooLargeException extends IOException {
    }
}
