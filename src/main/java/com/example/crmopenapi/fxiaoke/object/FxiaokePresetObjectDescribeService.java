package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantCredentialResolver;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class FxiaokePresetObjectDescribeService {

    private static final Logger log = LoggerFactory.getLogger(FxiaokePresetObjectDescribeService.class);

    private final FxiaokeObjectDescribeClient describeClient;
    private final FxiaokeLegacyObjectDescribeClient legacyDescribeClient;
    private final FxiaokeTenantCredentialResolver tenantCredentialResolver;
    private final Cache<String, FxiaokeObjectDescribe> describeCache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofHours(6))
            .build();

    public FxiaokePresetObjectDescribeService(FxiaokeObjectDescribeClient describeClient,
                                              FxiaokeLegacyObjectDescribeClient legacyDescribeClient,
                                              FxiaokeTenantCredentialResolver tenantCredentialResolver) {
        this.describeClient = Objects.requireNonNull(describeClient, "describeClient must not be null");
        this.legacyDescribeClient = Objects.requireNonNull(legacyDescribeClient, "legacyDescribeClient must not be null");
        this.tenantCredentialResolver = Objects.requireNonNull(
                tenantCredentialResolver, "tenantCredentialResolver must not be null");
    }

    public FxiaokeObjectDescribe describe(FxiaokePresetObjectApiName apiName) {
        return describe(apiName, FxiaokeObjectDescribeOptions.defaults());
    }

    public FxiaokeObjectDescribe describe(FxiaokePresetObjectApiName apiName,
                                          FxiaokeObjectDescribeOptions options) {
        FxiaokeObjectDescribeOptions safeOptions = options == null
                ? FxiaokeObjectDescribeOptions.defaults()
                : options;
        String cacheKey = tokenCacheKey(apiName.apiName(), safeOptions);
        FxiaokeObjectDescribe cached = describeCache.getIfPresent(cacheKey);
        if (cached != null) {
            log.debug("event=cache.hit cache=fxiaokeObjectDescribe source=token objectApiName={} fieldCount={}",
                    apiName.apiName(), cached.fields().size());
            return cached;
        }
        log.debug("event=cache.miss cache=fxiaokeObjectDescribe source=token objectApiName={}", apiName.apiName());
        FxiaokeObjectDescribe loaded = describeClient.describe(FxiaokeObjectRef.preset(apiName), safeOptions);
        describeCache.put(cacheKey, loaded);
        log.debug("event=cache.put cache=fxiaokeObjectDescribe source=token objectApiName={} fieldCount={}",
                apiName.apiName(), loaded.fields().size());
        return loaded;
    }

    public FxiaokeObjectDescribe describe(FxiaokeObjectDescribeCredential credential,
                                          FxiaokePresetObjectApiName apiName,
                                          FxiaokeObjectDescribeOptions options) {
        FxiaokeObjectDescribeOptions safeOptions = options == null
                ? FxiaokeObjectDescribeOptions.defaults()
                : options;
        String cacheKey = legacyCacheKey(credential, apiName.apiName(), safeOptions);
        FxiaokeObjectDescribe cached = describeCache.getIfPresent(cacheKey);
        if (cached != null) {
            log.debug("event=cache.hit cache=fxiaokeObjectDescribe source=legacy objectApiName={} fieldCount={}",
                    apiName.apiName(), cached.fields().size());
            return cached;
        }
        log.debug("event=cache.miss cache=fxiaokeObjectDescribe source=legacy objectApiName={}", apiName.apiName());
        FxiaokeObjectDescribe loaded = legacyDescribeClient.describe(credential, apiName.apiName(), safeOptions);
        describeCache.put(cacheKey, loaded);
        log.debug("event=cache.put cache=fxiaokeObjectDescribe source=legacy objectApiName={} fieldCount={}",
                apiName.apiName(), loaded.fields().size());
        return loaded;
    }

    public List<FxiaokePresetObjectApiName> enabledPresetObjects(FxiaokeObjectDescribeCredential credential) {
        return legacyDescribeClient.listObjects(credential, true).stream()
                .map(FxiaokeObjectSummary::apiName)
                .map(FxiaokePresetObjectApiName::fromApiName)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .distinct()
                .toList();
    }

    public Map<FxiaokePresetObjectApiName, FxiaokeObjectDescribe> refreshEnabledPresetDescribes(
            FxiaokeObjectDescribeCredential credential,
            FxiaokeObjectDescribeBatchOptions options) {
        FxiaokeObjectDescribeBatchOptions safeOptions = options == null
                ? FxiaokeObjectDescribeBatchOptions.defaults()
                : options;
        List<FxiaokePresetObjectApiName> enabledPresetObjects = enabledPresetObjects(credential);
        Map<FxiaokePresetObjectApiName, FxiaokeObjectDescribe> describes = new LinkedHashMap<>();
        for (FxiaokePresetObjectApiName apiName : enabledPresetObjects) {
            describes.put(apiName, describe(credential, apiName, safeOptions.describeOptions()));
            sleep(safeOptions.requestInterval());
        }
        log.info("fxiaoke enabled preset object describes refreshed count={}", describes.size());
        return Map.copyOf(describes);
    }

    private String tokenCacheKey(String apiName, FxiaokeObjectDescribeOptions options) {
        FxiaokeObjectDescribeOptions safeOptions = options == null
                ? FxiaokeObjectDescribeOptions.defaults()
                : options;
        return "token:"
                + tenantCredentialResolver.resolveCurrent().tenantKey()
                + ":"
                + apiName
                + ":"
                + optionsKey(safeOptions);
    }

    private String legacyCacheKey(FxiaokeObjectDescribeCredential credential,
                                  String apiName,
                                  FxiaokeObjectDescribeOptions options) {
        FxiaokeObjectDescribeOptions safeOptions = options == null
                ? FxiaokeObjectDescribeOptions.defaults()
                : options;
        return "legacy:"
                + credential.corpId()
                + ":"
                + credential.currentOpenUserId()
                + ":"
                + apiName
                + ":"
                + optionsKey(safeOptions);
    }

    private String optionsKey(FxiaokeObjectDescribeOptions options) {
        return "includeNull=" + options.includeNull()
                + ",includeDetail=" + options.includeDetail()
                + ",convertUserId=" + options.convertUserId();
    }

    private void sleep(Duration interval) {
        if (interval.isZero()) {
            return;
        }
        try {
            Thread.sleep(interval.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while refreshing fxiaoke object describes", ex);
        }
    }
}
