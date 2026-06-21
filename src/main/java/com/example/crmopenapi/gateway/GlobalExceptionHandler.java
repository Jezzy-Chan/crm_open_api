package com.example.crmopenapi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(OpenApiGatewayException.class)
    public ResponseEntity<ApiErrorResponse> handleGatewayException(OpenApiGatewayException ex,
                                                                   HttpServletRequest request) {
        String traceId = traceId(request);
        HttpStatus status = ex.getStatus();
        if (status.is4xxClientError()) {
            log.warn("openapi rejected status={} traceId={} path={} msg={}",
                    status.value(), traceId, request.getRequestURI(), ex.getPublicMessage());
        } else {
            log.error("openapi gateway unavailable status={} traceId={} path={} msg={}",
                    status.value(), traceId, request.getRequestURI(), ex.getPublicMessage(), ex);
        }
        HttpHeaders headers = commonHeaders(traceId);
        if (ex instanceof RateLimitException rateLimitException) {
            headers.set("Retry-After", String.valueOf(rateLimitException.getRetryAfterSeconds()));
        }
        return new ResponseEntity<>(body(status, ex.getPublicMessage(), traceId, request), headers, status);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(MethodArgumentNotValidException ex,
                                                                     HttpServletRequest request) {
        String traceId = traceId(request);
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(this::fieldError)
                .collect(Collectors.joining("; "));
        if (message.isBlank()) {
            message = "Bad Request";
        }
        log.warn("openapi validation failed traceId={} path={} msg={}", traceId, request.getRequestURI(), message);
        return new ResponseEntity<>(
                body(HttpStatus.BAD_REQUEST, message, traceId, request),
                commonHeaders(traceId),
                HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex,
                                                                HttpServletRequest request) {
        String traceId = traceId(request);
        log.warn("openapi body unreadable traceId={} path={} cause={}",
                traceId, request.getRequestURI(), ex.toString());
        return new ResponseEntity<>(
                body(HttpStatus.BAD_REQUEST, "Bad Request", traceId, request),
                commonHeaders(traceId),
                HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleThrowable(Exception ex, HttpServletRequest request) {
        String traceId = traceId(request);
        log.error("openapi internal error traceId={} path={} cause={}",
                traceId, request.getRequestURI(), ex.toString(), ex);
        return new ResponseEntity<>(
                body(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", traceId, request),
                commonHeaders(traceId),
                HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private String fieldError(FieldError error) {
        return error.getField() + " " + error.getDefaultMessage();
    }

    private ApiErrorResponse body(HttpStatus status, String message, String traceId, HttpServletRequest request) {
        return new ApiErrorResponse(
                status.value(),
                message,
                traceId,
                request.getRequestURI(),
                Instant.now());
    }

    private HttpHeaders commonHeaders(String traceId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(MdcTraceFilter.TRACE_ID_HEADER, traceId);
        headers.setCacheControl("no-store");
        return headers;
    }

    private String traceId(HttpServletRequest request) {
        String traceId = MdcTraceFilter.currentTraceId(request);
        if (traceId != null) {
            return traceId;
        }
        traceId = MDC.get(MdcTraceFilter.TRACE_ID_MDC_KEY);
        return traceId == null ? UUID.randomUUID().toString() : traceId;
    }
}
