package com.example.crmopenapi.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisNonceReplayGuard {

    private static final Logger log = LoggerFactory.getLogger(RedisNonceReplayGuard.class);

    private final StringRedisTemplate redisTemplate;
    private final GatewaySecurityProperties properties;

    public RedisNonceReplayGuard(StringRedisTemplate redisTemplate, GatewaySecurityProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public void assertFresh(String appKey, String nonce) {
        String redisKey = properties.getSecurity().getNonceKeyPrefix() + appKey + ":" + nonce;
        Duration ttl = properties.getSecurity().getNonceTtl();
        try {
            /*
             * SETNX + EXPIRE 必须作为一个原子操作执行。
             * Spring Data Redis 的 setIfAbsent(key, value, ttl) 会下发 SET key value NX PX，
             * 避免先 SETNX 成功、后 EXPIRE 失败造成永久脏 nonce。
             */
            Boolean inserted = redisTemplate.opsForValue().setIfAbsent(redisKey, "1", ttl);
            if (!Boolean.TRUE.equals(inserted)) {
                throw new ReplayAttackException();
            }
        } catch (ReplayAttackException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("openapi replay guard redis failure appKey={} failClosed={} cause={}",
                    appKey, properties.getSecurity().isRedisFailClosed(), ex.toString());
            if (properties.getSecurity().isRedisFailClosed()) {
                throw new GatewayUnavailableException("Replay Guard Unavailable");
            }
        }
    }
}
