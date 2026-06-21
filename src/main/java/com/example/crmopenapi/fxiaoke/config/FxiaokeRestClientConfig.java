package com.example.crmopenapi.fxiaoke.config;

import com.example.crmopenapi.fxiaoke.client.FxiaokeRequestInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class FxiaokeRestClientConfig {

    @Bean
    RestClient fxiaokeRestClient(RestClient.Builder builder,
                                 FxiaokeOpenApiProperties properties,
                                 FxiaokeRequestInterceptor requestInterceptor,
                                 @Qualifier("fxiaokeClientHttpRequestFactory") ClientHttpRequestFactory requestFactory) {
        return builder.clone()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .requestInterceptor(requestInterceptor)
                .build();
    }

    @Bean
    RestClient fxiaokeAuthRestClient(RestClient.Builder builder,
                                     FxiaokeOpenApiProperties properties,
                                     @Qualifier("fxiaokeClientHttpRequestFactory") ClientHttpRequestFactory requestFactory) {
        return builder.clone()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Bean
    ClientHttpRequestFactory fxiaokeClientHttpRequestFactory() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(8));
        return requestFactory;
    }

    @Bean
    RestClientCustomizer fxiaokeRestClientObservationCustomizer() {
        return restClientBuilder -> {
            // Keep this extension point for future Observation, shared headers, or audit interceptors.
        };
    }
}
