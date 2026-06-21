package com.example.crmopenapi.audit;

public record ApiCallAuditContext(
        String requestId,
        String traceId,
        String sourceIp,
        String sourceSystem,
        String userAgent,
        String tenantKey,
        String operatorId
) {

    private static final ThreadLocal<ApiCallAuditContext> CURRENT = new ThreadLocal<>();

    public static ApiCallAuditContext current() {
        return CURRENT.get();
    }

    public static Scope use(ApiCallAuditContext context) {
        ApiCallAuditContext previous = CURRENT.get();
        CURRENT.set(context);
        return () -> {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        };
    }

    @FunctionalInterface
    public interface Scope extends AutoCloseable {

        @Override
        void close();
    }
}
