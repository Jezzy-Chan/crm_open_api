package com.example.crmopenapi.gateway;

import com.example.crmopenapi.fxiaoke.common.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisSlidingWindowRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RedisSlidingWindowRateLimiter.class);

    /*
     * 滑动窗口限流 Lua：
     * 1. 删除窗口外的历史请求；
     * 2. 统计当前窗口请求数；
     * 3. 未达阈值则写入当前请求，达阈值则返回剩余等待时间。
     *
     * 所有操作在 Redis 单线程脚本中完成，保证同一 key 下判断和写入的原子性。
     */
    public static final String SLIDING_WINDOW_LUA = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            local limit = tonumber(ARGV[3])
            local member = ARGV[4]
            redis.call('ZREMRANGEBYSCORE', key, 0, now - window)
            local current = redis.call('ZCARD', key)
            if current >= limit then
                local oldest = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')
                local retryAfter = window
                if oldest[2] then
                    retryAfter = math.max(1, window - (now - tonumber(oldest[2])))
                end
                redis.call('PEXPIRE', key, window)
                return {0, current, retryAfter}
            end
            redis.call('ZADD', key, now, member)
            redis.call('PEXPIRE', key, window)
            return {1, current + 1, 0}
            """;

    private final StringRedisTemplate redisTemplate;
    private final GatewaySecurityProperties properties;
    private final DefaultRedisScript<List> script = new DefaultRedisScript<>(SLIDING_WINDOW_LUA, List.class);

    public RedisSlidingWindowRateLimiter(StringRedisTemplate redisTemplate, GatewaySecurityProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public RateLimitDecision tryAcquire(String appKey, String routeKey, int permits, Duration window) {
        String redisKey = properties.getRateLimit().getKeyPrefix()
                + safePart(appKey)
                + ":"
                + sha256Hex(routeKey);
        long now = System.currentTimeMillis();
        long windowMillis = Math.max(1, window.toMillis());
        String member = now + "-" + ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);

        try {
            List<?> result = redisTemplate.execute(
                    script,
                    List.of(redisKey),
                    String.valueOf(now),
                    String.valueOf(windowMillis),
                    String.valueOf(permits),
                    member);
            if (result == null || result.size() < 3) {
                throw new GatewayUnavailableException("Rate Limit Service Unavailable");
            }
            boolean allowed = number(result.get(0)) == 1;
            long current = number(result.get(1));
            long retryAfterMillis = number(result.get(2));
            return new RateLimitDecision(allowed, current, retryAfterMillis);
        } catch (OpenApiGatewayException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("openapi rate limit redis failure appKey={} routeKey={} failOpen={} cause={}",
                    appKey, routeKey, properties.getRateLimit().isRedisFailOpen(), ex.toString());
            if (properties.getRateLimit().isRedisFailOpen()) {
                return new RateLimitDecision(true, 0, 0);
            }
            throw new GatewayUnavailableException("Rate Limit Service Unavailable");
        }
    }

    private long number(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    private String safePart(String value) {
        String text = Texts.trimToNull(value);
        return text == null ? "anonymous" : text.replaceAll("[^A-Za-z0-9_.:-]", "_");
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to hash route key", ex);
        }
    }

    public record RateLimitDecision(boolean allowed, long current, long retryAfterMillis) {
    }
}
