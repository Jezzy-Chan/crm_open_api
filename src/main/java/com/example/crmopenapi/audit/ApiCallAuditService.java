package com.example.crmopenapi.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class ApiCallAuditService {

    private static final Logger log = LoggerFactory.getLogger(ApiCallAuditService.class);

    private final ApiCallAuditProperties properties;
    private final ObjectProvider<ApiCallAuditRepository> repositoryProvider;

    public ApiCallAuditService(ApiCallAuditProperties properties,
                               ObjectProvider<ApiCallAuditRepository> repositoryProvider) {
        this.properties = properties;
        this.repositoryProvider = repositoryProvider;
    }

    public void record(ApiCallAuditRecord record) {
        if (!properties.isEnabled()) {
            return;
        }
        ApiCallAuditRepository repository = repositoryProvider.getIfAvailable();
        if (repository == null) {
            log.warn("api call audit skipped reason=no-repository requestId={}", record.requestId());
            return;
        }
        try {
            repository.save(record);
        } catch (RuntimeException ex) {
            log.warn("api call audit persistence failed requestId={} targetEndpoint={} cause={}",
                    record.requestId(), record.targetEndpoint(), ex.toString(), ex);
        }
    }
}
