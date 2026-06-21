package com.example.fxiaoke.interceptor;

import com.example.fxiaoke.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.support.HttpRequestWrapper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class FxiaokeAuthInterceptor implements ClientHttpRequestInterceptor {

    public static final String THIRD_TRACE_ID_PARAM = "thirdTraceId";

    private final AuthService authService;

    @Override
    public ClientHttpResponse intercept(HttpRequest request,
                                        byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        String accessToken = authService.getAccessToken();
        URI uriWithTraceId = UriComponentsBuilder.fromUri(request.getURI())
                /*
                 * 每个外部请求都注入唯一 thirdTraceId，方便纷享销客侧和我方日志按单次调用串联。
                 * 这里由拦截器统一处理，业务 Service 不需要关心 trace 参数拼接。
                 */
                .queryParam(THIRD_TRACE_ID_PARAM, UUID.randomUUID())
                .build(true)
                .toUri();

        HttpRequest wrappedRequest = new HttpRequestWrapper(request) {
            @Override
            public URI getURI() {
                return uriWithTraceId;
            }

            @Override
            public HttpHeaders getHeaders() {
                HttpHeaders headers = new HttpHeaders();
                headers.putAll(super.getHeaders());
                headers.setBearerAuth(accessToken);
                headers.set("X-Fxiaoke-Access-Token", accessToken);
                return headers;
            }
        };
        return execution.execute(wrappedRequest, body);
    }
}
