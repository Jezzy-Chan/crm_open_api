package com.example.crmopenapi.fxiaoke.async;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import com.example.crmopenapi.fxiaoke.common.Texts;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectFamily;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectRef;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantContext;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record FxiaokeAsyncEvent(
        String eventId,
        String traceId,
        String tenantKey,
        FxiaokeEventType eventType,
        FxiaokeObjectFamily objectFamily,
        String objectApiName,
        String dataId,
        Map<String, Object> payload,
        int attempt,
        Instant occurredAt
) {

    public FxiaokeAsyncEvent {
        eventId = Texts.trimToNull(eventId);
        if (eventId == null) {
            eventId = UUID.randomUUID().toString();
        }
        traceId = Texts.trimToNull(traceId);
        if (traceId == null) {
            traceId = eventId;
        }
        tenantKey = Texts.trimToNull(tenantKey);
        if (tenantKey == null) {
            tenantKey = FxiaokeTenantContext.DEFAULT_TENANT_KEY;
        }
        if (eventType == null) {
            throw new IllegalArgumentException("eventType must not be null");
        }
        if (attempt < 0) {
            throw new IllegalArgumentException("attempt must be greater than or equal to 0");
        }
        objectApiName = Texts.trimToNull(objectApiName);
        dataId = Texts.trimToNull(dataId);
        payload = ImmutableCopies.stringObjectMap(payload);
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }

    public static FxiaokeAsyncEvent of(String traceId,
                                       FxiaokeEventType eventType,
                                       Map<String, Object> payload) {
        return new FxiaokeAsyncEvent(
                null,
                traceId,
                FxiaokeTenantContext.currentTenantKey(),
                eventType,
                null,
                null,
                null,
                payload,
                0,
                null);
    }

    public static FxiaokeAsyncEvent object(String traceId,
                                           FxiaokeEventType eventType,
                                           FxiaokeObjectRef objectRef,
                                           String dataId,
                                           Map<String, Object> payload) {
        Objects.requireNonNull(objectRef, "objectRef must not be null");
        return new FxiaokeAsyncEvent(
                null,
                traceId,
                FxiaokeTenantContext.currentTenantKey(),
                eventType,
                objectRef.family(),
                objectRef.apiName(),
                dataId,
                payload,
                0,
                null);
    }

    public FxiaokeAsyncEvent nextAttempt() {
        return new FxiaokeAsyncEvent(
                eventId,
                traceId,
                tenantKey,
                eventType,
                objectFamily,
                objectApiName,
                dataId,
                payload,
                attempt + 1,
                occurredAt);
    }

    public FxiaokeObjectRef objectRef() {
        if (objectFamily == null || !Texts.hasText(objectApiName)) {
            throw new IllegalStateException("objectFamily and objectApiName are required for object operation event");
        }
        return new FxiaokeObjectRef(objectFamily, objectApiName);
    }
}
