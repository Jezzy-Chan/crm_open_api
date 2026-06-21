package com.example.crmopenapi.logging;

import java.util.regex.Pattern;

final class OperationLogSanitizer {

    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)(appSecret|secret|token|authorization|password|permanentCode|api[-_]?key)\\s*[=:]\\s*[^,\\s}]+");
    private static final Pattern LONG_HEX_OR_BASE64 = Pattern.compile("(?i)\\b[A-Za-z0-9+/=_-]{24,}\\b");

    private OperationLogSanitizer() {
    }

    static String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String sanitized = SECRET_ASSIGNMENT.matcher(value).replaceAll("$1=<redacted>");
        return LONG_HEX_OR_BASE64.matcher(sanitized).replaceAll("<redacted>");
    }
}
