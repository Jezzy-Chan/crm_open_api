package com.example.crmopenapi.audit;

public interface ApiCallAuditRepository {

    void save(ApiCallAuditRecord record);
}
