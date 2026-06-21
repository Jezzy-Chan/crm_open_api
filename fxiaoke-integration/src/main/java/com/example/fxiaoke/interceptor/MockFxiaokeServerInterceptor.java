package com.example.fxiaoke.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "fxiaoke", name = "mock-enabled", havingValue = "true")
public class MockFxiaokeServerInterceptor implements ClientHttpRequestInterceptor {

    private final ObjectMapper objectMapper;

    @Override
    public ClientHttpResponse intercept(org.springframework.http.HttpRequest request,
                                        byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        URI uri = request.getURI();
        String path = uri.getPath();
        String requestBody = new String(body, StandardCharsets.UTF_8);
        Map<String, Object> response = switch (path) {
            case "/oauth2.0/token" -> tokenResponse();
            case "/cgi/crm/v2/data/create" -> productCreateResponse();
            case "/cgi/crm/approvalTask/action" -> approvalActionResponse(requestBody);
            default -> successResponse();
        };
        return new JsonResponse(objectMapper.writeValueAsBytes(response));
    }

    private Map<String, Object> tokenResponse() {
        return Map.of(
                "traceId", "MOCK-TOKEN-TRACE",
                "errorDescription", "success",
                "errorMessage", "OK",
                "errorCode", 0,
                "accessToken", "mock-access-token",
                "expiresIn", 7200);
    }

    private Map<String, Object> productCreateResponse() {
        return Map.of(
                "traceId", "MOCK-PRODUCT-TRACE",
                "errorDescription", "success",
                "errorMessage", "OK",
                "errorCode", 0,
                "data", Map.of("dataId", "mock-product-id", "objectDataId", "mock-product-id"));
    }

    private Map<String, Object> approvalActionResponse(String body) {
        if (body.contains("bad-task-id")) {
            return Map.of(
                    "traceId", "MOCK-APPROVAL-ERROR-TRACE",
                    "errorDescription", "task not found",
                    "errorMessage", "Task not found",
                    "errorCode", 10001);
        }
        return successResponse("MOCK-APPROVAL-TRACE");
    }

    private Map<String, Object> successResponse() {
        return successResponse("MOCK-GENERIC-TRACE");
    }

    private Map<String, Object> successResponse(String traceId) {
        return Map.of(
                "traceId", traceId,
                "errorDescription", "success",
                "errorMessage", "OK",
                "errorCode", 0);
    }

    private static final class JsonResponse implements ClientHttpResponse {
        private final byte[] body;
        private final HttpHeaders headers = new HttpHeaders();

        private JsonResponse(byte[] body) {
            this.body = body;
            headers.set(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
        }

        @Override
        public HttpStatus getStatusCode() {
            return HttpStatus.OK;
        }

        @Override
        public int getRawStatusCode() {
            return HttpStatus.OK.value();
        }

        @Override
        public String getStatusText() {
            return HttpStatus.OK.getReasonPhrase();
        }

        @Override
        public void close() {
        }

        @Override
        public InputStream getBody() {
            return new ByteArrayInputStream(body);
        }

        @Override
        public HttpHeaders getHeaders() {
            return headers;
        }
    }
}
