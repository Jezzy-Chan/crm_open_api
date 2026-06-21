package com.example.crmopenapi.fxiaoke.token;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.time.Duration;
import java.time.Instant;

public record TokenCacheEntry(
        String accessToken,
        String appId,
        String ea,
        String openUserId,
        String fsUserId,
        Instant expiresAt
) {

    public boolean hasRequiredFields() {
        return Texts.hasText(accessToken)
                && Texts.hasText(ea)
                && Texts.hasText(fsUserId)
                && expiresAt != null;
    }

    public boolean isUsable(Instant now) {
        return hasRequiredFields() && !isExpired(now);
    }

    public boolean isExpired(Instant now) {
        return expiresAt == null || !expiresAt.isAfter(now);
    }

    public boolean shouldRefresh(Instant now, Duration refreshSkew) {
        Duration safeRefreshSkew = refreshSkew == null || refreshSkew.isNegative() ? Duration.ZERO : refreshSkew;
        return expiresAt == null || !expiresAt.minus(safeRefreshSkew).isAfter(now);
    }

    public Duration redisTtl(Instant now) {
        if (expiresAt == null || !expiresAt.isAfter(now)) {
            return Duration.ZERO;
        }
        return Duration.between(now, expiresAt);
    }
}
