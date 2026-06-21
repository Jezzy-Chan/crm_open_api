package com.example.crmopenapi.fxiaoke.token;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FxiaokeTokenServiceTest {

    @Test
    void defaultGetAccessTokenDelegatesToGetToken() {
        AtomicInteger calls = new AtomicInteger();
        FxiaokeTokenService service = new FxiaokeTokenService() {
            @Override
            public TokenCacheEntry getToken(String traceId) {
                calls.incrementAndGet();
                return new TokenCacheEntry("access-token", "app", "ea", "open-user", "fs-user", Instant.now().plusSeconds(60));
            }

            @Override
            public TokenCacheEntry forceRefresh(String traceId) {
                throw new UnsupportedOperationException("not needed");
            }
        };

        assertThat(service.getAccessToken("trace-1")).isEqualTo("access-token");
        assertThat(calls).hasValue(1);
    }

    @Test
    void tokenExceptionConstructorsPreserveMessageAndCause() {
        RuntimeException cause = new RuntimeException("root");

        assertThatThrownBy(() -> {
            throw new FxiaokeTokenException("bad");
        }).isInstanceOf(FxiaokeTokenException.class).hasMessage("bad");
        assertThatThrownBy(() -> {
            throw new FxiaokeTokenException("bad", cause);
        }).isInstanceOf(FxiaokeTokenException.class).hasCause(cause);
    }
}
