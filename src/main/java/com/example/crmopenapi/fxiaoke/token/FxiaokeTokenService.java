package com.example.crmopenapi.fxiaoke.token;

public interface FxiaokeTokenService {

    /**
     * 返回当前可用的 accessToken。
     * 读取顺序：本地 Caffeine -> Redis -> 分布式锁保护下远程刷新。
     */
    TokenCacheEntry getToken(String traceId);

    default String getAccessToken(String traceId) {
        return getToken(traceId).accessToken();
    }

    /**
     * 被动容错刷新：当 HTTP 调用发现 errorCode=4000x Token 失效时调用。
     * 实现必须先清理本地与 Redis 缓存，再用分布式锁串行刷新，避免多实例同时拿到不同版本 Token。
     */
    TokenCacheEntry forceRefresh(String traceId);
}
