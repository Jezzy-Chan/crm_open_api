package com.example.crmopenapi.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;

class InboundSecurityFilterTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-06-20T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void publicPathBypassesAuthenticationAndAddsSecurityHeaders() throws ServletException, IOException {
        InboundSecurityFilter filter = new InboundSecurityFilter(new InboundSecurityProperties());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, okChain());

        assertThat(response.getStatus()).isEqualTo(204);
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.getHeader("X-Frame-Options")).isEqualTo("DENY");
    }

    @Test
    void protectedPathRequiresConfiguredApiKey() throws ServletException, IOException {
        InboundSecurityFilter filter = new InboundSecurityFilter(new InboundSecurityProperties());
        MockHttpServletRequest request = request("GET", "/api/orders");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, okChain());

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString()).contains("api_key_not_configured");
    }

    @Test
    void protectedPathRejectsInvalidKeyAndAcceptsHeaderKey() throws ServletException, IOException {
        InboundSecurityProperties properties = secureProperties();
        InboundSecurityFilter filter = new InboundSecurityFilter(properties);
        MockHttpServletResponse rejected = new MockHttpServletResponse();

        MockHttpServletRequest invalid = request("GET", "/api/orders");
        invalid.addHeader(properties.getApiKeyHeader(), "bad");
        filter.doFilter(invalid, rejected, okChain());

        MockHttpServletRequest valid = request("GET", "/api/orders");
        valid.addHeader(properties.getApiKeyHeader(), "secret");
        MockHttpServletResponse accepted = new MockHttpServletResponse();
        filter.doFilter(valid, accepted, okChain());

        assertThat(rejected.getStatus()).isEqualTo(401);
        assertThat(accepted.getStatus()).isEqualTo(204);
    }

    @Test
    void bearerTokenIsAcceptedWhenEnabled() throws ServletException, IOException {
        InboundSecurityFilter filter = new InboundSecurityFilter(secureProperties());
        MockHttpServletRequest request = request("POST", "/api/orders");
        request.addHeader("Authorization", "Bearer secret");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, okChain());

        assertThat(response.getStatus()).isEqualTo(204);
    }

    @Test
    void rateLimitRejectsRequestsAfterWindowCapacity() throws ServletException, IOException {
        InboundSecurityProperties properties = secureProperties();
        properties.setMaxRequestsPerWindow(1);
        properties.setRateLimitWindow(Duration.ofMinutes(1));
        InboundSecurityFilter filter = new InboundSecurityFilter(properties);

        MockHttpServletRequest first = authorizedRequest(properties);
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        filter.doFilter(first, firstResponse, okChain());

        MockHttpServletRequest second = authorizedRequest(properties);
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        filter.doFilter(second, secondResponse, okChain());

        assertThat(firstResponse.getStatus()).isEqualTo(204);
        assertThat(secondResponse.getStatus()).isEqualTo(429);
        assertThat(secondResponse.getHeader("Retry-After")).isEqualTo("60");
    }

    @Test
    void requestBodyLimitRejectsLargeContentLength() throws ServletException, IOException {
        InboundSecurityProperties properties = secureProperties();
        properties.setMaxBodyBytes(2);
        InboundSecurityFilter filter = new InboundSecurityFilter(properties);
        MockHttpServletRequest request = authorizedRequest(properties);
        request.setContent(new byte[]{1, 2, 3});
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, okChain());

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(response.getContentAsString()).contains("request_body_too_large");
    }

    @Test
    void signedRequestIsAcceptedAndBodyRemainsReadable() throws ServletException, IOException {
        InboundSecurityProperties properties = secureSignedProperties();
        InboundSecurityFilter filter = signedFilter(properties);
        byte[] body = "{\"name\":\"order\"}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest request = signedRequest("POST", "/api/orders", "page=1", body, properties, "nonce-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, echoBodyLengthChain());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo(String.valueOf(body.length));
    }

    @Test
    void signedRequestRejectsInvalidSignature() throws ServletException, IOException {
        InboundSecurityProperties properties = secureSignedProperties();
        InboundSecurityFilter filter = signedFilter(properties);
        MockHttpServletRequest request = authorizedRequest(properties);
        request.addHeader(properties.getTimestampHeader(), String.valueOf(fixedClock.instant().toEpochMilli()));
        request.addHeader(properties.getNonceHeader(), "nonce-2");
        request.addHeader(properties.getSignatureHeader(), "bad");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, okChain());

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("invalid_signature");
    }

    @Test
    void signedRequestRejectsStaleTimestamp() throws ServletException, IOException {
        InboundSecurityProperties properties = secureSignedProperties();
        InboundSecurityFilter filter = signedFilter(properties);
        String oldTimestamp = String.valueOf(fixedClock.instant().minus(Duration.ofHours(1)).toEpochMilli());
        MockHttpServletRequest request = signedRequest(
                "POST",
                "/api/orders",
                null,
                new byte[0],
                properties,
                "nonce-3",
                oldTimestamp);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, okChain());

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("invalid_timestamp");
    }

    @Test
    void signedRequestRejectsReplayedNonce() throws ServletException, IOException {
        InboundSecurityProperties properties = secureSignedProperties();
        InboundSecurityFilter filter = signedFilter(properties);
        MockHttpServletRequest first = signedRequest("POST", "/api/orders", null, new byte[0], properties, "nonce-4");
        MockHttpServletRequest replay = signedRequest("POST", "/api/orders", null, new byte[0], properties, "nonce-4");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        MockHttpServletResponse replayResponse = new MockHttpServletResponse();

        filter.doFilter(first, firstResponse, okChain());
        filter.doFilter(replay, replayResponse, okChain());

        assertThat(firstResponse.getStatus()).isEqualTo(204);
        assertThat(replayResponse.getStatus()).isEqualTo(401);
        assertThat(replayResponse.getContentAsString()).contains("replay_detected");
    }

    @Test
    void propertiesValidateSecurityThresholds() {
        InboundSecurityProperties properties = secureProperties();
        assertThat(validator.validate(properties)).isEmpty();

        properties.setRateLimitWindow(Duration.ZERO);
        assertThat(validator.validate(properties)).anyMatch(v -> v.getMessage().contains("rateLimitWindow"));
        properties = secureProperties();
        properties.setApiKeyHeader(" ");
        assertThat(validator.validate(properties)).anyMatch(v -> v.getPropertyPath().toString().equals("apiKeyHeader"));
        properties = secureProperties();
        properties.setMaxRequestsPerWindow(0);
        assertThat(validator.validate(properties))
                .anyMatch(v -> v.getPropertyPath().toString().equals("maxRequestsPerWindow"));
        properties = secureProperties();
        properties.setSignatureTolerance(Duration.ZERO);
        assertThat(validator.validate(properties)).anyMatch(v -> v.getMessage().contains("signatureTolerance"));
    }

    private InboundSecurityProperties secureProperties() {
        InboundSecurityProperties properties = new InboundSecurityProperties();
        properties.setApiKey("secret");
        return properties;
    }

    private InboundSecurityProperties secureSignedProperties() {
        InboundSecurityProperties properties = secureProperties();
        properties.setSignatureEnabled(true);
        properties.setSignatureSecret("sign-secret");
        return properties;
    }

    private InboundSecurityFilter signedFilter(InboundSecurityProperties properties) {
        return new InboundSecurityFilter(properties, new FixedWindowRateLimiter(fixedClock), fixedClock);
    }

    private MockHttpServletRequest authorizedRequest(InboundSecurityProperties properties) {
        MockHttpServletRequest request = request("GET", "/api/orders");
        request.addHeader(properties.getApiKeyHeader(), "secret");
        return request;
    }

    private MockHttpServletRequest signedRequest(String method,
                                                 String path,
                                                 String query,
                                                 byte[] body,
                                                 InboundSecurityProperties properties,
                                                 String nonce) {
        return signedRequest(
                method,
                path,
                query,
                body,
                properties,
                nonce,
                String.valueOf(fixedClock.instant().toEpochMilli()));
    }

    private MockHttpServletRequest signedRequest(String method,
                                                 String path,
                                                 String query,
                                                 byte[] body,
                                                 InboundSecurityProperties properties,
                                                 String nonce,
                                                 String timestamp) {
        MockHttpServletRequest request = request(method, path);
        request.addHeader(properties.getApiKeyHeader(), "secret");
        request.addHeader(properties.getTimestampHeader(), timestamp);
        request.addHeader(properties.getNonceHeader(), nonce);
        request.setContent(body);
        if (query != null) {
            request.setQueryString(query);
        }
        request.addHeader(properties.getSignatureHeader(), signature(method, path, query, timestamp, nonce, body, properties));
        return request;
    }

    private MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("10.0.0.1");
        return request;
    }

    private MockFilterChain okChain() {
        return new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(jakarta.servlet.http.HttpServletRequest request,
                                   jakarta.servlet.http.HttpServletResponse response) {
                response.setStatus(204);
            }
        });
    }

    private MockFilterChain echoBodyLengthChain() {
        return new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(jakarta.servlet.http.HttpServletRequest request,
                                   jakarta.servlet.http.HttpServletResponse response) throws IOException {
                response.setStatus(200);
                response.getWriter().write(String.valueOf(request.getInputStream().readAllBytes().length));
            }
        });
    }

    private String signature(String method,
                             String path,
                             String query,
                             String timestamp,
                             String nonce,
                             byte[] body,
                             InboundSecurityProperties properties) {
        String canonical = method.toUpperCase(java.util.Locale.ROOT)
                + "\n" + path
                + "\n" + (query == null ? "" : query)
                + "\n" + timestamp
                + "\n" + nonce
                + "\n" + sha256Hex(body);
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getSignatureSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String sha256Hex(byte[] body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(body));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
