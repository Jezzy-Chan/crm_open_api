package com.example.crmopenapi.gateway;

import com.example.crmopenapi.fxiaoke.common.Texts;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ApiSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String SIGNATURE_PREFIX = "sha256=";

    private final GatewaySecurityProperties properties;
    private final OpenApiPartnerSecretResolver secretResolver;
    private final RedisNonceReplayGuard replayGuard;
    private final Clock clock;

    public ApiSignatureVerifier(GatewaySecurityProperties properties,
                                OpenApiPartnerSecretResolver secretResolver,
                                RedisNonceReplayGuard replayGuard) {
        this(properties, secretResolver, replayGuard, Clock.systemUTC());
    }

    ApiSignatureVerifier(GatewaySecurityProperties properties,
                         OpenApiPartnerSecretResolver secretResolver,
                         RedisNonceReplayGuard replayGuard,
                         Clock clock) {
        this.properties = properties;
        this.secretResolver = secretResolver;
        this.replayGuard = replayGuard;
        this.clock = clock;
    }

    public OpenApiPartnerCredential verify(HttpServletRequest request) {
        GatewaySecurityProperties.Security security = properties.getSecurity();
        String appKey = requiredHeader(request, security.getAppKeyHeader(), "Missing AppKey");
        String timestamp = requiredHeader(request, security.getTimestampHeader(), "Missing Timestamp");
        String nonce = requiredHeader(request, security.getNonceHeader(), "Missing Nonce");
        String signature = normalizeSignature(requiredHeader(request, security.getSignatureHeader(), "Missing Signature"));

        if (nonce.length() > security.getMaxNonceLength()) {
            throw new OpenApiAuthenticationException("Invalid Nonce");
        }
        Instant signedAt = parseTimestamp(timestamp);
        if (signedAt == null || outsideTolerance(signedAt, security.getTimestampTolerance())) {
            throw new OpenApiAuthenticationException("Invalid Timestamp");
        }

        OpenApiPartnerCredential credential = secretResolver.resolve(appKey)
                .orElseThrow(() -> new OpenApiAuthenticationException("Invalid AppKey"));

        SignatureDigest expected = sign(canonicalString(request, timestamp, nonce), credential.appSecret());
        if (!constantTimeEquals(expected.base64(), signature)
                && !constantTimeEquals(expected.hex(), signature.toLowerCase(Locale.ROOT))) {
            throw new InvalidSignatureException();
        }

        replayGuard.assertFresh(credential.appKey(), nonce);
        return credential;
    }

    String canonicalString(HttpServletRequest request, String timestamp, String nonce) {
        /*
         * 生产约定：
         * METHOD\n
         * URI path（不含 query）\n
         * 字典序 query string（name/value 都做 URL 标准化编码）\n
         * Timestamp\n
         * Nonce\n
         * 原始 Body UTF-8 文本
         *
         * Body 不使用 message/errorMessage 等业务字段参与判断，只作为防篡改内容进入 HMAC。
         */
        return request.getMethod().toUpperCase(Locale.ROOT)
                + "\n" + requestPath(request)
                + "\n" + sortedQueryString(request.getQueryString())
                + "\n" + timestamp
                + "\n" + nonce
                + "\n" + bodyText(request);
    }

    private String requiredHeader(HttpServletRequest request, String headerName, String message) {
        String value = Texts.trimToNull(request.getHeader(headerName));
        if (value == null) {
            throw new OpenApiAuthenticationException(message);
        }
        return value;
    }

    private String requestPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        return contextPath != null && !contextPath.isBlank() && uri.startsWith(contextPath)
                ? uri.substring(contextPath.length())
                : uri;
    }

    private String bodyText(HttpServletRequest request) {
        if (request instanceof CachedBodyHttpServletRequest cachedRequest) {
            return cachedRequest.getCachedBodyAsString();
        }
        return "";
    }

    private String sortedQueryString(String queryString) {
        String query = Texts.trimToNull(queryString);
        if (query == null) {
            return "";
        }
        List<QueryPair> pairs = new ArrayList<>();
        for (String item : query.split("&")) {
            if (item.isBlank()) {
                continue;
            }
            int separator = item.indexOf('=');
            String name = separator >= 0 ? item.substring(0, separator) : item;
            String value = separator >= 0 ? item.substring(separator + 1) : "";
            pairs.add(new QueryPair(decode(name), decode(value)));
        }
        pairs.sort(Comparator.comparing(QueryPair::name).thenComparing(QueryPair::value));
        return String.join("&", pairs.stream()
                .map(pair -> encode(pair.name()) + "=" + encode(pair.value()))
                .toList());
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String normalizeSignature(String signature) {
        String value = Texts.trimToNull(signature);
        if (value == null) {
            throw new InvalidSignatureException();
        }
        if (value.regionMatches(true, 0, SIGNATURE_PREFIX, 0, SIGNATURE_PREFIX.length())) {
            return Texts.trimToNull(value.substring(SIGNATURE_PREFIX.length()));
        }
        return value;
    }

    private Instant parseTimestamp(String timestamp) {
        try {
            long value = Long.parseLong(timestamp);
            return timestamp.length() <= 10 ? Instant.ofEpochSecond(value) : Instant.ofEpochMilli(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean outsideTolerance(Instant signedAt, Duration tolerance) {
        return Duration.between(signedAt, Instant.now(clock)).abs().compareTo(tolerance) > 0;
    }

    private SignatureDigest sign(String canonical, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] digest = mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8));
            return new SignatureDigest(
                    Base64.getEncoder().encodeToString(digest),
                    HexFormat.of().formatHex(digest));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute request signature", ex);
        }
    }

    private boolean constantTimeEquals(String expected, String actual) {
        if (!Texts.hasText(expected) || !Texts.hasText(actual)) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    private record QueryPair(String name, String value) {
    }

    private record SignatureDigest(String base64, String hex) {
    }
}
