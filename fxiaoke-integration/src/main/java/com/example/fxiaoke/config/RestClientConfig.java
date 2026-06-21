package com.example.fxiaoke.config;

import com.example.fxiaoke.interceptor.FxiaokeAuthInterceptor;
import com.example.fxiaoke.interceptor.MockFxiaokeServerInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(FxiaokeProperties.class)
public class RestClientConfig {

    @Bean
    @Qualifier("fxiaokeAuthRestClient")
    RestClient fxiaokeAuthRestClient(RestClient.Builder builder,
                                     FxiaokeProperties properties,
                                     ObjectProvider<MockFxiaokeServerInterceptor> mockInterceptor) {
        return builder.clone()
                .baseUrl(properties.getHost())
                /*
                 * 认证客户端不能挂 FxiaokeAuthInterceptor，否则获取 token 时又会递归获取 token。
                 * mock 拦截器只用于本地演示，生产关闭 mock-enabled 后不会进入链路。
                 */
                .requestInterceptors(interceptors -> mockInterceptor.ifAvailable(interceptors::add))
                .build();
    }

    @Bean
    @Qualifier("fxiaokeApiRestClient")
    RestClient fxiaokeApiRestClient(RestClient.Builder builder,
                                    FxiaokeProperties properties,
                                    FxiaokeAuthInterceptor authInterceptor,
                                    ObjectProvider<MockFxiaokeServerInterceptor> mockInterceptor) {
        return builder.clone()
                .baseUrl(properties.getHost())
                .requestInterceptors(interceptors -> {
                    interceptors.add(authInterceptor);
                    mockInterceptor.ifAvailable(interceptors::add);
                })
                .build();
    }
}
