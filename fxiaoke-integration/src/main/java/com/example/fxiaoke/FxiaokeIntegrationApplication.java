package com.example.fxiaoke;

import com.example.fxiaoke.config.FxiaokeProperties;
import com.example.fxiaoke.exception.FxiaokeAPIException;
import com.example.fxiaoke.model.ApprovalActionRequest;
import com.example.fxiaoke.model.FxiaokeResponse;
import com.example.fxiaoke.model.ProductCreateResult;
import com.example.fxiaoke.service.ApprovalService;
import com.example.fxiaoke.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
@RequiredArgsConstructor
public class FxiaokeIntegrationApplication implements CommandLineRunner {

    private final FxiaokeProperties properties;
    private final ProductService productService;
    private final ApprovalService approvalService;

    public static void main(String[] args) {
        SpringApplication.run(FxiaokeIntegrationApplication.class, args);
    }

    @Override
    public void run(String... args) {
        log.info("Fxiaoke configuration loaded, host={}, appId={}, mockEnabled={}",
                properties.getHost(),
                properties.getAppId(),
                properties.isMockEnabled());

        FxiaokeResponse<ProductCreateResult> productResponse = productService.createProduct(
                "测试企业级SaaS产品",
                "PRD-20260101");
        log.info("Product created successfully, traceId={}, dataId={}",
                productResponse.traceId(),
                productResponse.data() == null ? null : productResponse.data().dataId());

        try {
            approvalService.completeApprovalTask(ApprovalActionRequest.agree("bad-task-id", "同意"));
        } catch (FxiaokeAPIException ex) {
            log.warn("Expected exception captured, errorCode={}, traceId={}, message={}",
                    ex.getErrorCode(),
                    ex.getTraceId(),
                    ex.getMessage());
        }

        FxiaokeResponse<Void> approvalResponse = approvalService.completeApprovalTask(
                ApprovalActionRequest.agree("taskId", "同意"));
        log.info("Approval task completed successfully, traceId={}", approvalResponse.traceId());
    }
}
