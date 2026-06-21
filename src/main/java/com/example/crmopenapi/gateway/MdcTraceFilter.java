package com.example.crmopenapi.gateway;

import com.example.crmopenapi.fxiaoke.common.Texts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MdcTraceFilter extends OncePerRequestFilter {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String TRACE_ID_MDC_KEY = "traceId";
    public static final String TRACE_ID_ATTRIBUTE = MdcTraceFilter.class.getName() + ".TRACE_ID";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String traceId = firstText(
                request.getHeader(TRACE_ID_HEADER),
                request.getHeader("X-B3-TraceId"),
                request.getHeader("traceId"));
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
        }

        String previousTraceId = MDC.get(TRACE_ID_MDC_KEY);
        MDC.put(TRACE_ID_MDC_KEY, traceId);
        request.setAttribute(TRACE_ID_ATTRIBUTE, traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (previousTraceId == null) {
                MDC.remove(TRACE_ID_MDC_KEY);
            } else {
                MDC.put(TRACE_ID_MDC_KEY, previousTraceId);
            }
        }
    }

    static String currentTraceId(HttpServletRequest request) {
        Object traceId = request.getAttribute(TRACE_ID_ATTRIBUTE);
        if (traceId instanceof String text && Texts.hasText(text)) {
            return text;
        }
        return Texts.trimToNull(MDC.get(TRACE_ID_MDC_KEY));
    }

    private String firstText(String... values) {
        for (String value : values) {
            String text = Texts.trimToNull(value);
            if (text != null) {
                return text;
            }
        }
        return null;
    }
}
