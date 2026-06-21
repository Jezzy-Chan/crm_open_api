package com.example.crmopenapi.audit;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;

@Repository
@ConditionalOnProperty(prefix = "api.audit", name = "enabled", havingValue = "true")
public class JdbcApiCallAuditRepository implements ApiCallAuditRepository {

    private static final String INSERT_LOG = """
            INSERT INTO audit.api_call_log (
                id, request_id, trace_id, parent_request_id,
                call_direction, call_category, application_name, tenant_key, operator_id,
                source_ip, source_system, user_agent,
                http_method, request_path, request_route, request_params,
                target_system, target_endpoint, operation_name, object_api_name,
                request_headers, response_headers,
                request_payload_preview, request_payload_sha256, request_payload_bytes, request_payload_truncated,
                response_payload_preview, response_payload_sha256, response_payload_bytes, response_payload_truncated,
                payload_masked, status_code, success, error_code, error_message,
                started_at, finished_at, elapsed_ms, expire_at
            ) VALUES (
                ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                CAST(? AS inet), ?, ?,
                ?, ?, ?, CAST(? AS jsonb),
                ?, ?, ?, ?,
                CAST(? AS jsonb), CAST(? AS jsonb),
                ?, ?, ?, ?,
                ?, ?, ?, ?,
                ?, ?, ?, ?, ?,
                ?, ?, ?, ?
            )
            """;

    private static final String INSERT_PAYLOAD = """
            INSERT INTO audit.api_call_payload (
                log_id, started_at, payload_type, content_type,
                payload_json, payload_text, payload_sha256, payload_bytes, payload_masked
            ) VALUES (
                ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?
            )
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcApiCallAuditRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void save(ApiCallAuditRecord record) {
        jdbcTemplate.update(
                INSERT_LOG,
                record.id(),
                record.requestId(),
                record.traceId(),
                record.parentRequestId(),
                enumName(record.callDirection()),
                enumName(record.callCategory()),
                record.applicationName(),
                record.tenantKey(),
                record.operatorId(),
                record.sourceIp(),
                record.sourceSystem(),
                record.userAgent(),
                record.httpMethod(),
                record.requestPath(),
                record.requestRoute(),
                record.requestParamsJson(),
                record.targetSystem(),
                record.targetEndpoint(),
                record.operationName(),
                record.objectApiName(),
                record.requestHeadersJson(),
                record.responseHeadersJson(),
                preview(record.requestPayload()),
                sha256(record.requestPayload()),
                bytes(record.requestPayload()),
                truncated(record.requestPayload()),
                preview(record.responsePayload()),
                sha256(record.responsePayload()),
                bytes(record.responsePayload()),
                truncated(record.responsePayload()),
                payloadMasked(record),
                record.statusCode(),
                record.success(),
                record.errorCode(),
                record.errorMessage(),
                timestamp(record.startedAt()),
                timestamp(record.finishedAt()),
                record.elapsedMs(),
                timestamp(record.expireAt()));
        savePayload(record, "REQUEST", record.requestPayload());
        savePayload(record, "RESPONSE", record.responsePayload());
    }

    private void savePayload(ApiCallAuditRecord record, String payloadType, ApiCallAuditRecord.Payload payload) {
        if (payload == null || payload.json() == null) {
            return;
        }
        jdbcTemplate.update(
                INSERT_PAYLOAD,
                record.id(),
                timestamp(record.startedAt()),
                payloadType,
                payload.contentType(),
                payload.json(),
                null,
                payload.sha256(),
                payload.bytes(),
                payload.masked());
    }

    private boolean payloadMasked(ApiCallAuditRecord record) {
        return payloadMasked(record.requestPayload()) && payloadMasked(record.responsePayload());
    }

    private boolean payloadMasked(ApiCallAuditRecord.Payload payload) {
        return payload == null || payload.masked();
    }

    private String enumName(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private String preview(ApiCallAuditRecord.Payload payload) {
        return payload == null ? null : payload.preview();
    }

    private String sha256(ApiCallAuditRecord.Payload payload) {
        return payload == null ? null : payload.sha256();
    }

    private Integer bytes(ApiCallAuditRecord.Payload payload) {
        return payload == null ? null : payload.bytes();
    }

    private Boolean truncated(ApiCallAuditRecord.Payload payload) {
        return payload == null ? Boolean.FALSE : payload.truncated();
    }

    private Timestamp timestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }
}
