package com.example.crmopenapi.fxiaoke.token;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TokenCacheEntryTest {

    @Test
    void shouldRefreshTreatsNullOrNegativeSkewAsZero() {
        TokenCacheEntry token = new TokenCacheEntry(
                "token",
                "app",
                "ea",
                "open-user",
                "fs-user",
                Instant.now().plusSeconds(30));

        assertThat(token.shouldRefresh(Instant.now(), null)).isFalse();
        assertThat(token.shouldRefresh(Instant.now(), Duration.ofSeconds(-10))).isFalse();
    }

    @Test
    void usabilityRequiresIdentityFieldsAndFutureExpiry() {
        Instant future = Instant.now().plusSeconds(60);

        assertThat(new TokenCacheEntry("token", "app", "ea", "open-user", "fs-user", future).isUsable(Instant.now()))
                .isTrue();
        assertThat(new TokenCacheEntry(" ", "app", "ea", "open-user", "fs-user", future).hasRequiredFields())
                .isFalse();
        assertThat(new TokenCacheEntry("token", "app", " ", "open-user", "fs-user", future).hasRequiredFields())
                .isFalse();
        assertThat(new TokenCacheEntry("token", "app", "ea", "open-user", " ", future).hasRequiredFields())
                .isFalse();
        assertThat(new TokenCacheEntry("token", "app", "ea", "open-user", "fs-user", Instant.now().minusSeconds(1))
                .isUsable(Instant.now()))
                .isFalse();
    }
}
