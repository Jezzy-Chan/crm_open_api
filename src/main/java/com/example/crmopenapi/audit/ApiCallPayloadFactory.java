package com.example.crmopenapi.audit;

import com.example.crmopenapi.fxiaoke.common.Texts;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class ApiCallPayloadFactory {

    private static final Pattern SENSITIVE_FIELD = Pattern.compile(
            "(?i).*(authorization|password|passwd|secret|token|permanentCode|api[-_]?key|signature).*");
    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)(authorization|password|passwd|secret|token|permanentCode|api[-_]?key|signature)\\s*[:=]\\s*[^,\\s}]+");
    private static final Pattern LONG_HEX_OR_BASE64 = Pattern.compile(
            "\\b[A-Za-z0-9+/=_-]{32,}\\b");

    private final ObjectMapper objectMapper;
    private final ApiCallAuditProperties properties;

    public ApiCallPayloadFactory(ObjectMapper objectMapper, ApiCallAuditProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public ApiCallAuditRecord.Payload jsonPayload(Object value) {
        return payload(value, "application/json");
    }

    public ApiCallAuditRecord.Payload httpPayload(byte[] body, String contentType) {
        if (body == null || body.length == 0) {
            return null;
        }
        String text = new String(body, StandardCharsets.UTF_8);
        if (isJson(contentType)) {
            try {
                return payload(objectMapper.readValue(text, Object.class), contentType);
            } catch (JsonProcessingException ignored) {
                return payload(Map.of("body", sanitizeText(text)), contentType);
            }
        }
        return payload(Map.of("body", sanitizeText(text)), contentType);
    }

    public String jsonValue(Object value) {
        return jsonPayload(value).json();
    }

    private ApiCallAuditRecord.Payload payload(Object value, String contentType) {
        Object sanitized = sanitize(value);
        String json = toJson(sanitized);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        int maxPreviewChars = Math.max(0, properties.getMaxPreviewChars());
        boolean truncated = maxPreviewChars > 0 && json.length() > maxPreviewChars;
        String preview = truncated ? json.substring(0, maxPreviewChars) : json;
        return new ApiCallAuditRecord.Payload(
                Texts.trimToDefault(contentType, "application/json"),
                json,
                preview,
                sha256(bytes),
                bytes.length,
                truncated,
                true);
    }

    public String sanitizeText(String value) {
        String text = Texts.trimToNull(value);
        if (text == null) {
            return null;
        }
        String sanitized = SECRET_ASSIGNMENT.matcher(text).replaceAll("$1=<redacted>");
        return LONG_HEX_OR_BASE64.matcher(sanitized).replaceAll("<redacted>");
    }

    @SuppressWarnings("unchecked")
    private Object sanitize(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> sanitized = new LinkedHashMap<>();
            map.forEach((key, item) -> {
                String fieldName = String.valueOf(key);
                sanitized.put(fieldName, sensitiveField(fieldName) ? "<redacted>" : sanitize(item));
            });
            return sanitized;
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(this::sanitize).toList();
        }
        if (value.getClass().isArray()) {
            return objectMapper.convertValue(value, Object[].class);
        }
        if (value instanceof CharSequence text) {
            return sanitizeText(text.toString());
        }
        if (simpleValue(value)) {
            return value;
        }
        return sanitize(objectMapper.convertValue(value, Map.class));
    }

    private boolean sensitiveField(String fieldName) {
        return fieldName != null && SENSITIVE_FIELD.matcher(fieldName).matches();
    }

    private boolean simpleValue(Object value) {
        return value instanceof Number || value instanceof Boolean || value instanceof Enum<?>;
    }

    private boolean isJson(String contentType) {
        return contentType != null && contentType.toLowerCase(java.util.Locale.ROOT).contains("json");
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return objectMapper.createObjectNode()
                    .put("serializationError", ex.getClass().getSimpleName())
                    .toString();
        }
    }

    private String sha256(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte item : digest) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
