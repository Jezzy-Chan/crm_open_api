package com.example.fxiaoke.service;

import com.example.fxiaoke.config.FxiaokeProperties;
import com.example.fxiaoke.model.TokenRequest;
import com.example.fxiaoke.model.TokenResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Service
public class AuthService {

    private final FxiaokeProperties properties;
    private final RestClient authRestClient;
    private final ReentrantLock refreshLock = new ReentrantLock();

    /*
     * volatile 保证多个线程读取 cachedToken 时具备可见性。
     * TokenSnapshot 是不可变对象，刷新时整体替换引用，避免半更新状态被其他线程看到。
     */
    private volatile TokenSnapshot cachedToken;

    public AuthService(FxiaokeProperties properties,
                       @Qualifier("fxiaokeAuthRestClient") RestClient authRestClient) {
        this.properties = properties;
        this.authRestClient = authRestClient;
    }

    public String getAccessToken() {
        TokenSnapshot snapshot = cachedToken;
        if (valid(snapshot)) {
            return snapshot.accessToken();
        }

        /*
         * 双重检查锁 DCL：
         * 第一层无锁快速判断覆盖绝大多数正常请求。
         * 只有 token 不存在或即将过期时才进入锁；拿到锁后必须再次检查，
         * 因为等待锁期间可能已有其他线程完成刷新。这样高并发下只会产生一次真正的刷新请求。
         */
        refreshLock.lock();
        try {
            snapshot = cachedToken;
            if (valid(snapshot)) {
                return snapshot.accessToken();
            }
            cachedToken = refreshTokenFromRemote();
            return cachedToken.accessToken();
        } finally {
            refreshLock.unlock();
        }
    }

    public void invalidate() {
        refreshLock.lock();
        try {
            cachedToken = null;
        } finally {
            refreshLock.unlock();
        }
    }

    private boolean valid(TokenSnapshot snapshot) {
        return snapshot != null && snapshot.expiresAt().isAfter(Instant.now().plus(properties.getTokenRefreshSkew()));
    }

    private TokenSnapshot refreshTokenFromRemote() {
        log.info("Refreshing Fxiaoke access token");
        TokenRequest request = new TokenRequest(
                properties.getAppId(),
                properties.getAppSecret(),
                properties.getPermanentCode(),
                "app_secret");
        TokenResponse response = authRestClient.post()
                .uri(properties.getTokenPath())
                .body(request)
                .retrieve()
                .body(TokenResponse.class);

        TokenResponse.TokenData tokenData = Objects.requireNonNull(response, "Fxiaoke token response is empty")
                .asGenericResponse()
                .requireSuccess("getAccessToken");
        if (tokenData.accessToken() == null || tokenData.accessToken().isBlank()) {
            throw new IllegalStateException("Fxiaoke token response does not contain accessToken");
        }
        long expiresIn = tokenData.expiresIn() == null ? 7200 : tokenData.expiresIn();
        return new TokenSnapshot(tokenData.accessToken(), Instant.now().plusSeconds(expiresIn));
    }

    private record TokenSnapshot(String accessToken, Instant expiresAt) {
    }
}
