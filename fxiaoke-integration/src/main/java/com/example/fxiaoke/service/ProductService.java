package com.example.fxiaoke.service;

import com.example.fxiaoke.model.FxiaokeResponse;
import com.example.fxiaoke.model.ProductCreateRequest;
import com.example.fxiaoke.model.ProductCreateResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
public class ProductService {

    private static final String CREATE_PRODUCT_PATH = "/cgi/crm/v2/data/create";
    private static final ParameterizedTypeReference<FxiaokeResponse<ProductCreateResult>> RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public ProductService(@Qualifier("fxiaokeApiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Retryable(
            retryFor = {
                    ResourceAccessException.class,
                    HttpServerErrorException.BadGateway.class,
                    HttpServerErrorException.GatewayTimeout.class
            },
            maxAttemptsExpression = "${fxiaoke.retry.max-attempts:3}",
            backoff = @Backoff(
                    delayExpression = "${fxiaoke.retry.initial-interval:500}",
                    multiplierExpression = "${fxiaoke.retry.multiplier:2.0}",
                    maxDelayExpression = "${fxiaoke.retry.max-interval:3000}"
            )
    )
    public FxiaokeResponse<ProductCreateResult> createProduct(String name, String productCode) {
        ProductCreateRequest request = ProductCreateRequest.of(name, productCode);
        FxiaokeResponse<ProductCreateResult> response = restClient.post()
                .uri(CREATE_PRODUCT_PATH)
                .body(request)
                .retrieve()
                .body(RESPONSE_TYPE);
        if (response == null) {
            throw new IllegalStateException("Fxiaoke create product response is empty");
        }
        response.requireSuccess("createProduct");
        log.info("Created Fxiaoke product, traceId={}, dataId={}",
                response.traceId(),
                response.data() == null ? null : response.data().dataId());
        return response;
    }
}
