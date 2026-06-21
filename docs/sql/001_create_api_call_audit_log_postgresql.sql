-- PostgreSQL 13+
-- Stores call audit records for inbound APIs, outbound OpenAPI calls, cache/db operations,
-- and message/scheduled jobs. Store redacted payloads only.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS audit;

CREATE TABLE IF NOT EXISTS audit.api_call_log (
    id uuid NOT NULL DEFAULT gen_random_uuid(),
    request_id varchar(128) NOT NULL,
    trace_id varchar(128),
    parent_request_id varchar(128),

    call_direction varchar(16) NOT NULL,
    call_category varchar(32) NOT NULL,
    application_name varchar(128) NOT NULL DEFAULT 'crm_open_api',
    tenant_key varchar(128),
    operator_id varchar(128),

    source_ip inet,
    source_system varchar(128),
    user_agent text,

    http_method varchar(16),
    request_path text,
    request_route varchar(512),
    request_params jsonb,

    target_system varchar(128),
    target_endpoint text,
    operation_name varchar(256),
    object_api_name varchar(128),

    request_headers jsonb,
    response_headers jsonb,
    request_payload_preview text,
    request_payload_sha256 char(64),
    request_payload_bytes integer,
    request_payload_truncated boolean NOT NULL DEFAULT false,
    response_payload_preview text,
    response_payload_sha256 char(64),
    response_payload_bytes integer,
    response_payload_truncated boolean NOT NULL DEFAULT false,
    payload_masked boolean NOT NULL DEFAULT true,

    status_code integer,
    success boolean,
    error_code varchar(128),
    error_message text,

    started_at timestamptz NOT NULL,
    finished_at timestamptz,
    elapsed_ms bigint,
    created_at timestamptz NOT NULL DEFAULT now(),
    expire_at timestamptz,

    CONSTRAINT pk_api_call_log PRIMARY KEY (id, started_at),
    CONSTRAINT ck_api_call_log_direction CHECK (
        call_direction IN ('INBOUND', 'OUTBOUND', 'INTERNAL')
    ),
    CONSTRAINT ck_api_call_log_category CHECK (
        call_category IN ('HTTP', 'OPENAPI', 'CACHE', 'DATABASE', 'MESSAGE', 'SCHEDULED', 'OTHER')
    ),
    CONSTRAINT ck_api_call_log_elapsed CHECK (elapsed_ms IS NULL OR elapsed_ms >= 0),
    CONSTRAINT ck_api_call_log_finished CHECK (finished_at IS NULL OR finished_at >= started_at),
    CONSTRAINT ck_api_call_log_status CHECK (status_code IS NULL OR status_code BETWEEN 100 AND 599),
    CONSTRAINT ck_api_call_log_request_payload_bytes CHECK (
        request_payload_bytes IS NULL OR request_payload_bytes >= 0
    ),
    CONSTRAINT ck_api_call_log_response_payload_bytes CHECK (
        response_payload_bytes IS NULL OR response_payload_bytes >= 0
    )
) PARTITION BY RANGE (started_at);

CREATE TABLE IF NOT EXISTS audit.api_call_payload (
    log_id uuid NOT NULL,
    started_at timestamptz NOT NULL,
    payload_type varchar(16) NOT NULL,
    content_type varchar(128),
    payload_json jsonb,
    payload_text text,
    payload_sha256 char(64),
    payload_bytes integer,
    payload_masked boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT pk_api_call_payload PRIMARY KEY (log_id, started_at, payload_type),
    CONSTRAINT ck_api_call_payload_type CHECK (payload_type IN ('REQUEST', 'RESPONSE')),
    CONSTRAINT ck_api_call_payload_one_body CHECK (num_nonnulls(payload_json, payload_text) = 1),
    CONSTRAINT ck_api_call_payload_bytes CHECK (payload_bytes IS NULL OR payload_bytes >= 0)
) PARTITION BY RANGE (started_at);

CREATE TABLE IF NOT EXISTS audit.api_call_log_default
    PARTITION OF audit.api_call_log DEFAULT;

CREATE TABLE IF NOT EXISTS audit.api_call_payload_default
    PARTITION OF audit.api_call_payload DEFAULT;

CREATE OR REPLACE FUNCTION audit.create_api_call_log_monthly_partitions(
    from_month date,
    to_month date
) RETURNS void
LANGUAGE plpgsql
AS $$
DECLARE
    partition_start date := date_trunc('month', from_month)::date;
    partition_end date;
    partition_suffix text;
BEGIN
    WHILE partition_start < date_trunc('month', to_month)::date LOOP
        partition_end := (partition_start + interval '1 month')::date;
        partition_suffix := to_char(partition_start, 'YYYYMM');

        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS audit.api_call_log_%s PARTITION OF audit.api_call_log FOR VALUES FROM (%L) TO (%L)',
            partition_suffix,
            partition_start,
            partition_end
        );

        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS audit.api_call_payload_%s PARTITION OF audit.api_call_payload FOR VALUES FROM (%L) TO (%L)',
            partition_suffix,
            partition_start,
            partition_end
        );

        partition_start := partition_end;
    END LOOP;
END;
$$;

SELECT audit.create_api_call_log_monthly_partitions(
    date_trunc('month', now())::date,
    (date_trunc('month', now()) + interval '13 months')::date
);

CREATE INDEX IF NOT EXISTS idx_api_call_log_started_at
    ON audit.api_call_log (started_at DESC);

CREATE INDEX IF NOT EXISTS idx_api_call_log_request_id
    ON audit.api_call_log (request_id, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_api_call_log_trace_id
    ON audit.api_call_log (trace_id, started_at DESC)
    WHERE trace_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_api_call_log_source_ip
    ON audit.api_call_log (source_ip, started_at DESC)
    WHERE source_ip IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_api_call_log_tenant
    ON audit.api_call_log (tenant_key, started_at DESC)
    WHERE tenant_key IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_api_call_log_direction_category
    ON audit.api_call_log (call_direction, call_category, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_api_call_log_operation
    ON audit.api_call_log (operation_name, started_at DESC)
    WHERE operation_name IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_api_call_log_object_api_name
    ON audit.api_call_log (object_api_name, started_at DESC)
    WHERE object_api_name IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_api_call_log_success_status
    ON audit.api_call_log (success, status_code, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_api_call_log_request_params_gin
    ON audit.api_call_log USING gin (request_params);

CREATE INDEX IF NOT EXISTS idx_api_call_payload_log
    ON audit.api_call_payload (log_id, started_at);

COMMENT ON TABLE audit.api_call_log IS
    'One row per call. Hot metadata and small redacted payload previews only.';
COMMENT ON TABLE audit.api_call_payload IS
    'Optional full redacted request/response payloads, split from hot query metadata.';
COMMENT ON COLUMN audit.api_call_log.request_id IS
    'Externally searchable request id. It should be propagated across inbound and outbound calls.';
COMMENT ON COLUMN audit.api_call_log.source_ip IS
    'Client IP for inbound calls. Use inet to support IPv4 and IPv6.';
COMMENT ON COLUMN audit.api_call_log.payload_masked IS
    'True means secrets and personal sensitive fields have been redacted before persistence.';
