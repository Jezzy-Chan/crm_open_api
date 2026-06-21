package com.example.crmopenapi.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ApiSignatureVerifierTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-06-21T08:00:00Z"), ZoneOffset.UTC);

    @Test
    void verifiesHmacSignatureWithSortedQueryAndCachedBody() throws Exception {
        GatewaySecurityProperties properties = properties();
        RedisNonceReplayGuard replayGuard = mock(RedisNonceReplayGuard.class);
        ApiSignatureVerifier verifier = verifier(properties, replayGuard);

        byte[] body = "{\"name\":\"alice\"}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest raw = new MockHttpServletRequest("POST", "/api/customer");
        raw.setQueryString("z=last&a=first");
        raw.setContent(body);
        raw.addHeader("X-App-Key", "app-a");
        raw.addHeader("X-Timestamp", String.valueOf(FIXED_CLOCK.instant().toEpochMilli()));
        raw.addHeader("X-Nonce", "nonce-1");
        CachedBodyHttpServletRequest request = CachedBodyHttpServletRequest.wrap(raw, properties.getMaxBodyBytes());

        String canonical = """
                POST
                /api/customer
                a=first&z=last
                %s
                nonce-1
                {"name":"alice"}""".formatted(FIXED_CLOCK.instant().toEpochMilli());
        raw.addHeader("X-Signature", signature(canonical, "secret-a"));

        OpenApiPartnerCredential credential = verifier.verify(request);

        assertThat(credential.appKey()).isEqualTo("app-a");
        verify(replayGuard).assertFresh("app-a", "nonce-1");
    }

    @Test
    void rejectsInvalidSignature() throws Exception {
        GatewaySecurityProperties properties = properties();
        ApiSignatureVerifier verifier = verifier(properties, mock(RedisNonceReplayGuard.class));
        MockHttpServletRequest raw = signedRequest(properties, "bad-signature", "nonce-2");
        CachedBodyHttpServletRequest request = CachedBodyHttpServletRequest.wrap(raw, properties.getMaxBodyBytes());

        assertThatThrownBy(() -> verifier.verify(request))
                .isInstanceOf(InvalidSignatureException.class);
    }

    @Test
    void rejectsReplayedNonceAfterSignaturePasses() throws Exception {
        GatewaySecurityProperties properties = properties();
        RedisNonceReplayGuard replayGuard = mock(RedisNonceReplayGuard.class);
        doThrow(new ReplayAttackException()).when(replayGuard).assertFresh("app-a", "nonce-3");
        ApiSignatureVerifier verifier = verifier(properties, replayGuard);

        MockHttpServletRequest raw = signedRequest(properties, null, "nonce-3");
        CachedBodyHttpServletRequest request = CachedBodyHttpServletRequest.wrap(raw, properties.getMaxBodyBytes());

        assertThatThrownBy(() -> verifier.verify(request))
                .isInstanceOf(ReplayAttackException.class);
    }

    private ApiSignatureVerifier verifier(GatewaySecurityProperties properties, RedisNonceReplayGuard replayGuard) {
        OpenApiPartnerSecretResolver resolver = appKey -> "app-a".equals(appKey)
                ? Optional.of(new OpenApiPartnerCredential("app-a", "secret-a", "tenant-a"))
                : Optional.empty();
        return new ApiSignatureVerifier(properties, resolver, replayGuard, FIXED_CLOCK);
    }

    private GatewaySecurityProperties properties() {
        GatewaySecurityProperties properties = new GatewaySecurityProperties();
        return properties;
    }

    private MockHttpServletRequest signedRequest(GatewaySecurityProperties properties,
                                                 String signature,
                                                 String nonce) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/customer");
        request.setContent("{\"name\":\"alice\"}".getBytes(StandardCharsets.UTF_8));
        request.addHeader("X-App-Key", "app-a");
        String timestamp = String.valueOf(FIXED_CLOCK.instant().toEpochMilli());
        request.addHeader("X-Timestamp", timestamp);
        request.addHeader("X-Nonce", nonce);
        String canonical = """
                POST
                /api/customer
                
                %s
                %s
                {"name":"alice"}""".formatted(timestamp, nonce);
        request.addHeader("X-Signature", signature == null ? signature(canonical, "secret-a") : signature);
        return request;
    }

    private String signature(String canonical, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
