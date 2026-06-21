package com.example.crmopenapi.audit;

import java.time.Instant;
import java.util.UUID;

public final class ApiCallAuditRecord {

    private final UUID id;
    private final String requestId;
    private final String traceId;
    private final String parentRequestId;
    private final ApiCallDirection callDirection;
    private final ApiCallCategory callCategory;
    private final String applicationName;
    private final String tenantKey;
    private final String operatorId;
    private final String sourceIp;
    private final String sourceSystem;
    private final String userAgent;
    private final String httpMethod;
    private final String requestPath;
    private final String requestRoute;
    private final String requestParamsJson;
    private final String targetSystem;
    private final String targetEndpoint;
    private final String operationName;
    private final String objectApiName;
    private final String requestHeadersJson;
    private final String responseHeadersJson;
    private final Payload requestPayload;
    private final Payload responsePayload;
    private final Integer statusCode;
    private final Boolean success;
    private final String errorCode;
    private final String errorMessage;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final Long elapsedMs;
    private final Instant expireAt;

    private ApiCallAuditRecord(Builder builder) {
        this.id = builder.id == null ? UUID.randomUUID() : builder.id;
        this.requestId = builder.requestId;
        this.traceId = builder.traceId;
        this.parentRequestId = builder.parentRequestId;
        this.callDirection = builder.callDirection;
        this.callCategory = builder.callCategory;
        this.applicationName = builder.applicationName;
        this.tenantKey = builder.tenantKey;
        this.operatorId = builder.operatorId;
        this.sourceIp = builder.sourceIp;
        this.sourceSystem = builder.sourceSystem;
        this.userAgent = builder.userAgent;
        this.httpMethod = builder.httpMethod;
        this.requestPath = builder.requestPath;
        this.requestRoute = builder.requestRoute;
        this.requestParamsJson = builder.requestParamsJson;
        this.targetSystem = builder.targetSystem;
        this.targetEndpoint = builder.targetEndpoint;
        this.operationName = builder.operationName;
        this.objectApiName = builder.objectApiName;
        this.requestHeadersJson = builder.requestHeadersJson;
        this.responseHeadersJson = builder.responseHeadersJson;
        this.requestPayload = builder.requestPayload;
        this.responsePayload = builder.responsePayload;
        this.statusCode = builder.statusCode;
        this.success = builder.success;
        this.errorCode = builder.errorCode;
        this.errorMessage = builder.errorMessage;
        this.startedAt = builder.startedAt;
        this.finishedAt = builder.finishedAt;
        this.elapsedMs = builder.elapsedMs;
        this.expireAt = builder.expireAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID id() {
        return id;
    }

    public String requestId() {
        return requestId;
    }

    public String traceId() {
        return traceId;
    }

    public String parentRequestId() {
        return parentRequestId;
    }

    public ApiCallDirection callDirection() {
        return callDirection;
    }

    public ApiCallCategory callCategory() {
        return callCategory;
    }

    public String applicationName() {
        return applicationName;
    }

    public String tenantKey() {
        return tenantKey;
    }

    public String operatorId() {
        return operatorId;
    }

    public String sourceIp() {
        return sourceIp;
    }

    public String sourceSystem() {
        return sourceSystem;
    }

    public String userAgent() {
        return userAgent;
    }

    public String httpMethod() {
        return httpMethod;
    }

    public String requestPath() {
        return requestPath;
    }

    public String requestRoute() {
        return requestRoute;
    }

    public String requestParamsJson() {
        return requestParamsJson;
    }

    public String targetSystem() {
        return targetSystem;
    }

    public String targetEndpoint() {
        return targetEndpoint;
    }

    public String operationName() {
        return operationName;
    }

    public String objectApiName() {
        return objectApiName;
    }

    public String requestHeadersJson() {
        return requestHeadersJson;
    }

    public String responseHeadersJson() {
        return responseHeadersJson;
    }

    public Payload requestPayload() {
        return requestPayload;
    }

    public Payload responsePayload() {
        return responsePayload;
    }

    public Integer statusCode() {
        return statusCode;
    }

    public Boolean success() {
        return success;
    }

    public String errorCode() {
        return errorCode;
    }

    public String errorMessage() {
        return errorMessage;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public Instant finishedAt() {
        return finishedAt;
    }

    public Long elapsedMs() {
        return elapsedMs;
    }

    public Instant expireAt() {
        return expireAt;
    }

    public static final class Builder {

        private UUID id;
        private String requestId;
        private String traceId;
        private String parentRequestId;
        private ApiCallDirection callDirection;
        private ApiCallCategory callCategory;
        private String applicationName;
        private String tenantKey;
        private String operatorId;
        private String sourceIp;
        private String sourceSystem;
        private String userAgent;
        private String httpMethod;
        private String requestPath;
        private String requestRoute;
        private String requestParamsJson;
        private String targetSystem;
        private String targetEndpoint;
        private String operationName;
        private String objectApiName;
        private String requestHeadersJson;
        private String responseHeadersJson;
        private Payload requestPayload;
        private Payload responsePayload;
        private Integer statusCode;
        private Boolean success;
        private String errorCode;
        private String errorMessage;
        private Instant startedAt;
        private Instant finishedAt;
        private Long elapsedMs;
        private Instant expireAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder requestId(String requestId) {
            this.requestId = requestId;
            return this;
        }

        public Builder traceId(String traceId) {
            this.traceId = traceId;
            return this;
        }

        public Builder parentRequestId(String parentRequestId) {
            this.parentRequestId = parentRequestId;
            return this;
        }

        public Builder callDirection(ApiCallDirection callDirection) {
            this.callDirection = callDirection;
            return this;
        }

        public Builder callCategory(ApiCallCategory callCategory) {
            this.callCategory = callCategory;
            return this;
        }

        public Builder applicationName(String applicationName) {
            this.applicationName = applicationName;
            return this;
        }

        public Builder tenantKey(String tenantKey) {
            this.tenantKey = tenantKey;
            return this;
        }

        public Builder operatorId(String operatorId) {
            this.operatorId = operatorId;
            return this;
        }

        public Builder sourceIp(String sourceIp) {
            this.sourceIp = sourceIp;
            return this;
        }

        public Builder sourceSystem(String sourceSystem) {
            this.sourceSystem = sourceSystem;
            return this;
        }

        public Builder userAgent(String userAgent) {
            this.userAgent = userAgent;
            return this;
        }

        public Builder httpMethod(String httpMethod) {
            this.httpMethod = httpMethod;
            return this;
        }

        public Builder requestPath(String requestPath) {
            this.requestPath = requestPath;
            return this;
        }

        public Builder requestRoute(String requestRoute) {
            this.requestRoute = requestRoute;
            return this;
        }

        public Builder requestParamsJson(String requestParamsJson) {
            this.requestParamsJson = requestParamsJson;
            return this;
        }

        public Builder targetSystem(String targetSystem) {
            this.targetSystem = targetSystem;
            return this;
        }

        public Builder targetEndpoint(String targetEndpoint) {
            this.targetEndpoint = targetEndpoint;
            return this;
        }

        public Builder operationName(String operationName) {
            this.operationName = operationName;
            return this;
        }

        public Builder objectApiName(String objectApiName) {
            this.objectApiName = objectApiName;
            return this;
        }

        public Builder requestHeadersJson(String requestHeadersJson) {
            this.requestHeadersJson = requestHeadersJson;
            return this;
        }

        public Builder responseHeadersJson(String responseHeadersJson) {
            this.responseHeadersJson = responseHeadersJson;
            return this;
        }

        public Builder requestPayload(Payload requestPayload) {
            this.requestPayload = requestPayload;
            return this;
        }

        public Builder responsePayload(Payload responsePayload) {
            this.responsePayload = responsePayload;
            return this;
        }

        public Builder statusCode(Integer statusCode) {
            this.statusCode = statusCode;
            return this;
        }

        public Builder success(Boolean success) {
            this.success = success;
            return this;
        }

        public Builder errorCode(String errorCode) {
            this.errorCode = errorCode;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public Builder startedAt(Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }

        public Builder finishedAt(Instant finishedAt) {
            this.finishedAt = finishedAt;
            return this;
        }

        public Builder elapsedMs(Long elapsedMs) {
            this.elapsedMs = elapsedMs;
            return this;
        }

        public Builder expireAt(Instant expireAt) {
            this.expireAt = expireAt;
            return this;
        }

        public ApiCallAuditRecord build() {
            return new ApiCallAuditRecord(this);
        }
    }

    public record Payload(
            String contentType,
            String json,
            String preview,
            String sha256,
            Integer bytes,
            boolean truncated,
            boolean masked
    ) {
    }
}
