package com.example.fxiaoke.service;

import com.example.fxiaoke.model.ApprovalActionRequest;
import com.example.fxiaoke.model.FxiaokeResponse;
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
public class ApprovalService {

    private static final String APPROVAL_ACTION_PATH = "/cgi/crm/approvalTask/action";
    private static final ParameterizedTypeReference<FxiaokeResponse<Void>> RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public ApprovalService(@Qualifier("fxiaokeApiRestClient") RestClient restClient) {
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
    public FxiaokeResponse<Void> completeApprovalTask(ApprovalActionRequest request) {
        FxiaokeResponse<Void> response = restClient.post()
                .uri(APPROVAL_ACTION_PATH)
                .body(request)
                .retrieve()
                .body(RESPONSE_TYPE);
        if (response == null) {
            throw new IllegalStateException("Fxiaoke approval response is empty");
        }
        response.requireSuccess("completeApprovalTask");
        log.info("Completed Fxiaoke approval task, traceId={}, taskId={}", response.traceId(), request.taskId());
        return response;
    }
}
