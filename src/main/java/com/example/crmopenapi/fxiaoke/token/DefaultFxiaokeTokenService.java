package com.example.crmopenapi.fxiaoke.token;

import com.example.crmopenapi.fxiaoke.common.Texts;
import com.example.crmopenapi.fxiaoke.config.FxiaokeOpenApiProperties;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantCredential;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantCredentialResolver;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class DefaultFxiaokeTokenService implements FxiaokeTokenService {

    private static final Logger log = LoggerFactory.getLogger(DefaultFxiaokeTokenService.class);

    private static final String LOCAL_CACHE_KEY = "accessToken";
    private static final Duration REMOTE_TOKEN_SAFETY_DEDUCTION = Duration.ofSeconds(60);

    private final FxiaokeOpenApiProperties properties;
    private final RestClient authRestClient;
    private final StringRedisTemplate redisTemplate;
    private final RedissonClient redissonClient;
    private final ObjectMapper objectMapper;
    private final FxiaokeTenantCredentialResolver credentialResolver;
    private final Cache<String, TokenCacheEntry> localCache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .build();

    public DefaultFxiaokeTokenService(FxiaokeOpenApiProperties properties,
                                      @Qualifier("fxiaokeAuthRestClient") RestClient authRestClient,
                                      StringRedisTemplate redisTemplate,
                                      RedissonClient redissonClient,
                                      ObjectMapper objectMapper,
                                      FxiaokeTenantCredentialResolver credentialResolver) {
        this.properties = properties;
        this.authRestClient = authRestClient;
        this.redisTemplate = redisTemplate;
        this.redissonClient = redissonClient;
        this.objectMapper = objectMapper;
        this.credentialResolver = credentialResolver;
    }

    @Override
    public TokenCacheEntry getToken(String traceId) {
        FxiaokeTenantCredential credential = credentialResolver.resolveCurrent();
        Instant now = Instant.now();
        TokenCacheEntry localToken = localCache.getIfPresent(localCacheKey(credential));
        if (isUsable(localToken, now)) {
            log.debug("event=cache.hit cache=fxiaokeTokenLocal traceId={} tenantKey={}",
                    traceId, credential.tenantKey());
            return localToken;
        }
        log.debug("event=cache.miss cache=fxiaokeTokenLocal traceId={} tenantKey={}",
                traceId, credential.tenantKey());

        TokenCacheEntry redisToken = readRedisToken(traceId, credential);
        if (isUsable(redisToken, now)) {
            localCache.put(localCacheKey(credential), redisToken);
            log.debug("event=cache.put cache=fxiaokeTokenLocal traceId={} tenantKey={} source=redis",
                    traceId, credential.tenantKey());
            return redisToken;
        }

        return refreshWithDistributedLock(traceId, credential, false);
    }

    @Override
    public TokenCacheEntry forceRefresh(String traceId) {
        FxiaokeTenantCredential credential = credentialResolver.resolveCurrent();
        log.warn("fxiaoke token force refresh requested traceId={} tenantKey={}", traceId, credential.tenantKey());
        localCache.invalidate(localCacheKey(credential));
        redisTemplate.delete(redisTokenKey(credential));
        log.info("event=cache.invalidate cache=fxiaokeToken traceId={} tenantKey={}",
                traceId, credential.tenantKey());
        return refreshWithDistributedLock(traceId, credential, true);
    }

    @Scheduled(fixedDelayString = "${fxiaoke.openapi.refresh-check-interval:PT1M}")
    public void refreshBeforeExpired() {
        String traceId = "scheduled-token-refresh";
        credentialResolver.activeCredentials().forEach(credential -> {
            try {
                refreshBeforeExpired(traceId, credential);
            } catch (RuntimeException ex) {
                log.warn("fxiaoke scheduled token refresh failed traceId={} tenantKey={} cause={}",
                        traceId, credential.tenantKey(), ex.toString(), ex);
            }
        });
    }

    private void refreshBeforeExpired(String traceId, FxiaokeTenantCredential credential) {
        TokenCacheEntry token = localCache.getIfPresent(localCacheKey(credential));
        if (token == null) {
            token = readRedisToken(traceId, credential);
        }

        Instant now = Instant.now();
        if (!isUsable(token, now)) {
            localCache.invalidate(localCacheKey(credential));
            log.info("fxiaoke scheduled token check skipped traceId={} tenantKey={} reason=no-token",
                    traceId, credential.tenantKey());
            return;
        }

        if (token.shouldRefresh(now, properties.getRefreshSkew())) {
            log.info("fxiaoke scheduled token refresh triggered traceId={} tenantKey={} expiresAt={}",
                    traceId, credential.tenantKey(), token.expiresAt());
            refreshWithDistributedLock(traceId, credential, false);
        }
    }

    private TokenCacheEntry refreshWithDistributedLock(String traceId,
                                                      FxiaokeTenantCredential credential,
                                                      boolean force) {
        RLock lock = redissonClient.getLock(redisRefreshLockKey(credential));
        boolean locked = false;
        try {
            /*
             * waitTime lets a small number of concurrent callers reuse a token refreshed by
             * another instance. leaseTime should exceed token endpoint P99 latency while staying
             * bounded so a crashed instance cannot hold the lock indefinitely.
             */
            locked = lock.tryLock(5, 30, TimeUnit.SECONDS);
            if (!locked) {
                TokenCacheEntry redisToken = readRedisToken(traceId, credential);
                if (isUsable(redisToken, Instant.now())) {
                    localCache.put(localCacheKey(credential), redisToken);
                    log.debug("event=cache.put cache=fxiaokeTokenLocal traceId={} tenantKey={} source=redis-lock-wait",
                            traceId, credential.tenantKey());
                    return redisToken;
                }
                throw new FxiaokeTokenException("Unable to acquire fxiaoke token refresh lock");
            }

            if (!force) {
                TokenCacheEntry redisToken = readRedisToken(traceId, credential);
                Instant now = Instant.now();
                if (isUsable(redisToken, now)
                        && !redisToken.shouldRefresh(now, properties.getRefreshSkew())) {
                    localCache.put(localCacheKey(credential), redisToken);
                    log.debug("event=cache.put cache=fxiaokeTokenLocal traceId={} tenantKey={} source=redis-lock",
                            traceId, credential.tenantKey());
                    return redisToken;
                }
            }

            TokenCacheEntry refreshed = requestRemoteToken(traceId, credential);
            writeTokenToRedis(refreshed, traceId, credential);
            localCache.put(localCacheKey(credential), refreshed);
            log.debug("event=cache.put cache=fxiaokeTokenLocal traceId={} tenantKey={} source=remote",
                    traceId, credential.tenantKey());
            log.info("fxiaoke token refresh succeeded traceId={} tenantKey={} ea={} openUserId={} expiresAt={}",
                    traceId, credential.tenantKey(), refreshed.ea(), refreshed.openUserId(), refreshed.expiresAt());
            return refreshed;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new FxiaokeTokenException("Interrupted while acquiring fxiaoke token refresh lock", ex);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private TokenCacheEntry requestRemoteToken(String traceId, FxiaokeTenantCredential credential) {
        log.info("fxiaoke token remote request begin traceId={} tenantKey={} tokenPath={}",
                traceId, credential.tenantKey(), properties.getTokenPath());
        FxiaokeTokenResponse response = authRestClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path(properties.getTokenPath())
                        .queryParam("thirdTraceId", UUID.randomUUID().toString())
                        .build())
                .body(new FxiaokeTokenRequest(
                        credential.appId(),
                        credential.appSecret(),
                        credential.permanentCode(),
                        "app_secret"))
                .retrieve()
                .body(FxiaokeTokenResponse.class);

        if (response == null) {
            throw new FxiaokeTokenException("Empty response from fxiaoke token endpoint");
        }
        if (!response.success()) {
            throw new FxiaokeTokenException("Fxiaoke token endpoint failed: " + response.errorCode()
                    + ", " + response.errorMessage());
        }
        if (!Texts.hasText(response.accessToken())
                || !Texts.hasText(response.ea())
                || response.expiresIn() == null
                || response.expiresIn() <= 0) {
            throw new FxiaokeTokenException("Invalid fxiaoke token response: missing token or expiresIn");
        }

        Instant expiresAt = Instant.now()
                .plusSeconds(response.expiresIn())
                // Deduct a fixed safety margin for transport, serialization, and clock drift.
                .minus(REMOTE_TOKEN_SAFETY_DEDUCTION);
        if (!expiresAt.isAfter(Instant.now())) {
            throw new FxiaokeTokenException("Invalid fxiaoke token response: expiresIn is too short");
        }
        log.info("fxiaoke token remote request end traceId={} ea={} openUserId={} expiresAt={}",
                traceId, response.ea(), response.openUserId(), expiresAt);
        return new TokenCacheEntry(
                response.accessToken(),
                response.appId(),
                response.ea(),
                response.openUserId(),
                credential.fsUserId(),
                expiresAt);
    }

    private TokenCacheEntry readRedisToken(String traceId, FxiaokeTenantCredential credential) {
        String key = redisTokenKey(credential);
        String value = redisTemplate.opsForValue().get(key);
        if (!Texts.hasText(value)) {
            log.debug("event=cache.miss cache=fxiaokeTokenRedis traceId={} tenantKey={}",
                    traceId, credential.tenantKey());
            return null;
        }
        try {
            TokenCacheEntry token = objectMapper.readValue(value, TokenCacheEntry.class);
            if (token == null || !token.hasRequiredFields()) {
                log.warn("fxiaoke token redis value incomplete traceId={} tenantKey={}",
                        traceId, credential.tenantKey());
                redisTemplate.delete(key);
                return null;
            }
            if (token.isExpired(Instant.now())) {
                redisTemplate.delete(key);
                log.info("event=cache.invalidate cache=fxiaokeTokenRedis traceId={} tenantKey={} reason=expired",
                        traceId, credential.tenantKey());
                return null;
            }
            log.debug("event=cache.hit cache=fxiaokeTokenRedis traceId={} tenantKey={}",
                    traceId, credential.tenantKey());
            return token;
        } catch (JsonProcessingException ex) {
            log.warn("fxiaoke token redis value deserialize failed traceId={} tenantKey={}",
                    traceId, credential.tenantKey(), ex);
            redisTemplate.delete(key);
            return null;
        }
    }

    private void writeTokenToRedis(TokenCacheEntry token, String traceId, FxiaokeTenantCredential credential) {
        try {
            Duration ttl = token.redisTtl(Instant.now());
            if (ttl.isZero() || ttl.isNegative()) {
                throw new FxiaokeTokenException("Refreshed fxiaoke token already expired");
            }
            redisTemplate.opsForValue().set(
                    redisTokenKey(credential),
                    objectMapper.writeValueAsString(token),
                    ttl);
            log.debug("event=cache.put cache=fxiaokeTokenRedis traceId={} tenantKey={} ttlSeconds={}",
                    traceId, credential.tenantKey(), ttl.toSeconds());
        } catch (JsonProcessingException ex) {
            log.error("fxiaoke token redis value serialize failed traceId={} tenantKey={}",
                    traceId, credential.tenantKey(), ex);
            throw new FxiaokeTokenException("Unable to serialize fxiaoke token", ex);
        }
    }

    private boolean isUsable(TokenCacheEntry token, Instant now) {
        return token != null && token.isUsable(now);
    }

    private String localCacheKey(FxiaokeTenantCredential credential) {
        return LOCAL_CACHE_KEY + ":" + credential.tenantKey();
    }

    private String redisTokenKey(FxiaokeTenantCredential credential) {
        return properties.getRedisTokenKey() + ":" + credential.tenantKey();
    }

    private String redisRefreshLockKey(FxiaokeTenantCredential credential) {
        return properties.getRedisRefreshLockKey() + ":" + credential.tenantKey();
    }
}
