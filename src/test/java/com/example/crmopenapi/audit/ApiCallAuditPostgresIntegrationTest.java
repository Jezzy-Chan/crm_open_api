package com.example.crmopenapi.audit;

import com.example.crmopenapi.fxiaoke.approval.DefaultFxiaokeApprovalClient;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalActionRequest;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalActionType;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalApiPaths;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeRejectToNodeRequest;
import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.client.FxiaokeHttpExecutor;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import com.example.crmopenapi.fxiaoke.common.TraceIdProvider;
import com.example.crmopenapi.fxiaoke.object.FxiaokeCreateOptions;
import com.example.crmopenapi.fxiaoke.object.FxiaokeCustomObjectClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeMapObject;
import com.example.crmopenapi.fxiaoke.object.FxiaokeMapObjectCodec;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectApiPaths;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectClientFactory;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectDescribeClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectGateway;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectMutation;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectQueryRequest;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectRef;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectPoolClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeOwnerChange;
import com.example.crmopenapi.fxiaoke.object.FxiaokePresetObjectApiName;
import com.example.crmopenapi.fxiaoke.object.FxiaokePresetObjectClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeSearchQueryInfo;
import com.example.crmopenapi.fxiaoke.token.FxiaokeTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mockito.stubbing.Answer;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfSystemProperty(named = "api.audit.integration.enabled", matches = "true")
class ApiCallAuditPostgresIntegrationTest {

    private static final String DEFAULT_JDBC_URL = "jdbc:postgresql://192.168.16.100:5432/postgres";
    private static final String DEFAULT_USERNAME = "postgres";
    private static final String DEFAULT_PASSWORD = "postgres_password";

    private JdbcTemplate jdbcTemplate;

    @BeforeAll
    void initializeDatabase() throws Exception {
        DataSource dataSource = dataSource();
        jdbcTemplate = new JdbcTemplate(dataSource);
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            statement.execute(Files.readString(Path.of("docs/sql/001_create_api_call_audit_log_postgresql.sql")));
        }
    }

    @Test
    void recordsAllMockedFxiaokeInterfacesToPostgres() {
        String requestId = "audit-it-" + UUID.randomUUID();
        String traceId = requestId.replace("-", "");
        cleanup(requestId);

        FxiaokeApiClient apiClient = auditedApiClient();
        FxiaokeObjectGateway gateway = new FxiaokeObjectGateway(apiClient);
        FxiaokePresetObjectClient presetClient = new FxiaokePresetObjectClient(gateway);
        FxiaokeCustomObjectClient customClient = new FxiaokeCustomObjectClient(gateway);
        FxiaokeObjectPoolClient poolClient = new FxiaokeObjectPoolClient(apiClient);
        DefaultFxiaokeApprovalClient approvalClient = new DefaultFxiaokeApprovalClient(gateway, apiClient);
        FxiaokeObjectDescribeClient describeClient = new FxiaokeObjectDescribeClient(apiClient);
        FxiaokeObjectClient<FxiaokeMapObject> typedProductClient =
                new FxiaokeObjectClientFactory(gateway, new FxiaokeMapObjectCodec())
                        .typed(FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT), new FxiaokeMapObjectCodec());

        try (ApiCallAuditContext.Scope ignored = ApiCallAuditContext.use(new ApiCallAuditContext(
                requestId,
                traceId,
                "192.168.16.77",
                "audit-integration-test",
                "JUnit",
                "tenant-audit",
                "operator-audit"))) {
            exercisePresetObjectInterfaces(presetClient);
            exerciseCustomObjectInterfaces(customClient);
            exerciseTypedObjectInterface(typedProductClient);
            exercisePoolInterfaces(poolClient);
            exerciseApprovalInterfaces(approvalClient);
            describeClient.describe(FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT));
            describeClient.listObjects(false);
        }

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                        SELECT target_endpoint, object_api_name, host(source_ip) AS source_ip, request_payload_preview
                        FROM audit.api_call_log
                        WHERE request_id = ?
                        ORDER BY started_at
                        """,
                requestId);
        assertThat(rows).hasSizeGreaterThanOrEqualTo(28);

        Set<String> endpoints = new LinkedHashSet<>(rows.stream()
                .map(row -> String.valueOf(row.get("target_endpoint")))
                .toList());
        assertThat(endpoints).contains(
                FxiaokeObjectApiPaths.PRESET_CREATE,
                FxiaokeObjectApiPaths.PRESET_UPDATE,
                FxiaokeObjectApiPaths.PRESET_GET,
                FxiaokeObjectApiPaths.PRESET_QUERY,
                FxiaokeObjectApiPaths.PRESET_INVALID,
                FxiaokeObjectApiPaths.PRESET_DELETE,
                FxiaokeObjectApiPaths.PRESET_RECOVER,
                FxiaokeObjectApiPaths.PRESET_CHANGE_OWNER,
                FxiaokeObjectApiPaths.CUSTOM_CREATE,
                FxiaokeObjectApiPaths.CUSTOM_UPDATE,
                FxiaokeObjectApiPaths.CUSTOM_GET,
                FxiaokeObjectApiPaths.CUSTOM_QUERY,
                FxiaokeObjectApiPaths.CUSTOM_INVALID,
                FxiaokeObjectApiPaths.CUSTOM_DELETE,
                FxiaokeObjectApiPaths.CUSTOM_RECOVER,
                FxiaokeObjectApiPaths.PRESET_POOL_REMOVE,
                FxiaokeObjectApiPaths.PRESET_POOL_CHOOSE,
                FxiaokeObjectApiPaths.PRESET_POOL_RETURN,
                FxiaokeObjectApiPaths.OBJECT_DESCRIBE,
                FxiaokeObjectApiPaths.OBJECT_LIST,
                FxiaokeApprovalApiPaths.ACTION,
                FxiaokeApprovalApiPaths.REJECT_TO_NODE);

        assertThat(rows).allSatisfy(row -> assertThat(row.get("source_ip")).isEqualTo("192.168.16.77"));
        assertThat(rows).extracting(row -> row.get("object_api_name"))
                .contains("ProductObj", "Customer__c", "AccountObj", "LeadsObj");

        Integer payloadRows = jdbcTemplate.queryForObject(
                """
                        SELECT count(*)::int
                        FROM audit.api_call_payload payload
                        JOIN audit.api_call_log log
                          ON log.id = payload.log_id
                         AND log.started_at = payload.started_at
                        WHERE log.request_id = ?
                        """,
                Integer.class,
                requestId);
        assertThat(payloadRows).isEqualTo(rows.size() * 2);

        String joinedPreview = rows.stream()
                .map(row -> String.valueOf(row.get("request_payload_preview")))
                .reduce("", (left, right) -> left + right);
        assertThat(joinedPreview)
                .contains("<redacted>")
                .doesNotContain("super-secret-token")
                .doesNotContain("perm-code-secret");
    }

    @Test
    void recordsInboundHttpRequestToPostgres() throws Exception {
        String requestId = "audit-http-" + UUID.randomUUID();
        cleanup(requestId);

        ApiCallAuditProperties properties = auditProperties();
        ApiCallAuditService auditService = auditService(properties);
        ApiCallPayloadFactory payloadFactory = new ApiCallPayloadFactory(new ObjectMapper(), properties);
        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new EchoController())
                .addFilters(
                        new ApiCallAuditContextFilter(),
                        new ApiCallHttpAuditFilter(properties, payloadFactory, auditService))
                .build();

        mockMvc.perform(post("/audit-test/echo")
                        .queryParam("keyword", "alpha")
                        .header("X-Request-Id", requestId)
                        .header("X-B3-TraceId", "trace-" + requestId)
                        .header("X-Forwarded-For", "203.0.113.10, 10.0.0.2")
                        .header("X-Source-System", "mock-client")
                        .header("X-Tenant-Key", "tenant-http")
                        .header("Authorization", "Bearer should-not-be-stored")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"alice","token":"plain-secret-token"}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", requestId))
                .andExpect(jsonPath("$.received.name").value("alice"));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                """
                        SELECT call_direction,
                               call_category,
                               host(source_ip) AS source_ip,
                               request_path,
                               request_route,
                               request_params::text AS request_params,
                               request_headers::text AS request_headers,
                               request_payload_preview,
                               response_payload_preview,
                               status_code,
                               success
                        FROM audit.api_call_log
                        WHERE request_id = ?
                          AND call_direction = 'INBOUND'
                        ORDER BY started_at DESC
                        LIMIT 1
                        """,
                requestId);

        assertThat(row)
                .containsEntry("call_direction", "INBOUND")
                .containsEntry("call_category", "HTTP")
                .containsEntry("source_ip", "203.0.113.10")
                .containsEntry("request_path", "/audit-test/echo")
                .containsEntry("request_route", "/audit-test/echo")
                .containsEntry("status_code", 200)
                .containsEntry("success", true);
        assertThat(String.valueOf(row.get("request_params"))).contains("keyword", "alpha");
        assertThat(String.valueOf(row.get("request_headers")))
                .contains("<redacted>")
                .doesNotContain("should-not-be-stored");
        assertThat(String.valueOf(row.get("request_payload_preview")))
                .contains("\"name\":\"alice\"")
                .contains("\"token\":\"<redacted>\"")
                .doesNotContain("plain-secret-token");
        assertThat(String.valueOf(row.get("response_payload_preview")))
                .contains("\"received\"")
                .contains("\"token\":\"<redacted>\"")
                .doesNotContain("plain-secret-token");

        Integer payloadRows = jdbcTemplate.queryForObject(
                """
                        SELECT count(*)::int
                        FROM audit.api_call_payload payload
                        JOIN audit.api_call_log log
                          ON log.id = payload.log_id
                         AND log.started_at = payload.started_at
                        WHERE log.request_id = ?
                          AND log.call_direction = 'INBOUND'
                        """,
                Integer.class,
                requestId);
        assertThat(payloadRows).isEqualTo(2);
    }

    private void exercisePresetObjectInterfaces(FxiaokePresetObjectClient presetClient) {
        FxiaokeObjectMutation mutation = FxiaokeObjectMutation.of(
                Map.of(
                        "name", "demo product",
                        "appSecret", "super-secret-token",
                        "permanentCode", "perm-code-secret"),
                Map.of("SalesOrderProductObj", FxiaokeObjectMutation.detailRows(List.of(Map.of("quantity", 2)))));
        presetClient.create(FxiaokePresetObjectApiName.PRODUCT, mutation, FxiaokeCreateOptions.defaults());
        presetClient.update(FxiaokePresetObjectApiName.PRODUCT, "product-1", mutation, null);
        presetClient.get(FxiaokePresetObjectApiName.PRODUCT, "product-1", true);
        presetClient.query(FxiaokePresetObjectApiName.PRODUCT, FxiaokeSearchQueryInfo.firstPage(2), false, true);
        presetClient.invalidate(FxiaokePresetObjectApiName.PRODUCT, "product-1");
        presetClient.delete(FxiaokePresetObjectApiName.PRODUCT, "product-1");
        presetClient.recover(FxiaokePresetObjectApiName.PRODUCT, "product-1");
        presetClient.changeOwner(FxiaokePresetObjectApiName.PRODUCT, "product-1", "owner-2");
    }

    private void exerciseCustomObjectInterfaces(FxiaokeCustomObjectClient customClient) {
        FxiaokeObjectMutation mutation = FxiaokeObjectMutation.of(
                Map.of("name", "demo customer", "mobile", "13800000000"),
                Map.of("CustomerDetail__c", FxiaokeObjectMutation.detailRows(List.of(Map.of("note", "detail")))));
        customClient.create("Customer__c", mutation, null);
        customClient.update("Customer__c", "custom-1", mutation, null);
        customClient.get("Customer__c", "custom-1", false);
        customClient.query("Customer__c", FxiaokeSearchQueryInfo.firstPage(2), false, true, true);
        customClient.invalidate("Customer__c", "custom-1");
        customClient.delete("Customer__c", "custom-1");
        customClient.recover("Customer__c", "custom-1");
    }

    private void exerciseTypedObjectInterface(FxiaokeObjectClient<FxiaokeMapObject> objectClient) {
        FxiaokeMapObject object = FxiaokeMapObject.of(Map.of("name", "typed product"));
        objectClient.add(new com.example.crmopenapi.fxiaoke.object.FxiaokeObjectAddRequest<>(object, null));
        objectClient.update(new com.example.crmopenapi.fxiaoke.object.FxiaokeObjectUpdateRequest<>(
                "typed-1",
                object,
                null));
        objectClient.get("typed-1", false);
        objectClient.query(FxiaokeObjectQueryRequest.firstPage(1));
        objectClient.invalid("typed-1");
        objectClient.delete("typed-1");
        objectClient.recover("typed-1");
        objectClient.changeOwner(List.of(new FxiaokeOwnerChange("typed-1", "owner-3")));
    }

    private void exercisePoolInterfaces(FxiaokeObjectPoolClient poolClient) {
        poolClient.removeAccountFromHighSea("pool-account", List.of("account-1"), "owner-1", false);
        poolClient.returnAccountToHighSea("pool-account", List.of("account-1"), "0", null);
        poolClient.chooseLeads(List.of("lead-1"));
        poolClient.returnLeadsToPool("pool-leads", List.of("lead-1"), "other", "bad lead");
    }

    private void exerciseApprovalInterfaces(DefaultFxiaokeApprovalClient approvalClient) {
        approvalClient.queryInstance("instance-1", false);
        approvalClient.queryTask("task-1", false);
        approvalClient.executeAction(new FxiaokeApprovalActionRequest(
                "task-1",
                FxiaokeApprovalActionType.AGREE,
                "ok"));
        approvalClient.rejectToNode(new FxiaokeRejectToNodeRequest("task-1", "node-1", "retry"));
    }

    private FxiaokeApiClient auditedApiClient() {
        FxiaokeHttpExecutor executor = mock(FxiaokeHttpExecutor.class);
        FxiaokeTokenService tokenService = mock(FxiaokeTokenService.class);
        TraceIdProvider traceIdProvider = mock(TraceIdProvider.class);
        when(traceIdProvider.currentTraceId()).thenAnswer(invocation -> ApiCallAuditContext.current().traceId());
        when(executor.post(
                anyString(),
                any(),
                any(ParameterizedTypeReference.class),
                anyString(),
                anyString()))
                .thenAnswer(mockFxiaokeResponse());

        ApiCallAuditProperties properties = auditProperties();
        ApiCallAuditService auditService = auditService(properties);
        ApiCallPayloadFactory payloadFactory = new ApiCallPayloadFactory(new ObjectMapper(), properties);
        FxiaokeApiClient target = new FxiaokeApiClient(executor, tokenService, traceIdProvider);
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(target);
        proxyFactory.addAspect(new FxiaokeApiClientAuditAspect(properties, payloadFactory, auditService));
        return proxyFactory.getProxy();
    }

    private ApiCallAuditProperties auditProperties() {
        ApiCallAuditProperties properties = new ApiCallAuditProperties();
        properties.setEnabled(true);
        properties.setApplicationName("crm_open_api_test");
        properties.setStorePayload(true);
        properties.setMaxPreviewChars(8_000);
        properties.setRetention(Duration.ofDays(7));
        return properties;
    }

    private ApiCallAuditService auditService(ApiCallAuditProperties properties) {
        JdbcApiCallAuditRepository repository = new JdbcApiCallAuditRepository(jdbcTemplate);
        return new ApiCallAuditService(properties, new SingleRepositoryProvider(repository));
    }

    @SuppressWarnings("unchecked")
    private Answer<FxiaokeResponse<Map<String, Object>>> mockFxiaokeResponse() {
        return invocation -> {
            String path = invocation.getArgument(0);
            ApiCallAuditContext context = ApiCallAuditContext.current();
            String objectApiName = objectApiName(invocation.getArgument(1));
            Map<String, Object> data = switch (path) {
                case FxiaokeObjectApiPaths.PRESET_QUERY, FxiaokeObjectApiPaths.CUSTOM_QUERY -> Map.of(
                        "dataList", List.of(Map.of("_id", idFor(objectApiName), "name", "list row")),
                        "total", 1);
                case FxiaokeObjectApiPaths.PRESET_GET, FxiaokeObjectApiPaths.CUSTOM_GET -> Map.of(
                        "object_data", Map.of("_id", idFor(objectApiName), "name", "detail row"),
                        "details", Map.of("DetailObj", List.of(Map.of("quantity", 1))));
                case FxiaokeObjectApiPaths.OBJECT_DESCRIBE -> Map.of(
                        "describe", Map.of(
                                "apiName", objectApiName == null ? "ProductObj" : objectApiName,
                                "displayName", "Mock Object",
                                "fields", Map.of(
                                        "name", Map.of(
                                                "apiName", "name",
                                                "label", "Name",
                                                "type", "text",
                                                "required", true))));
                case FxiaokeObjectApiPaths.OBJECT_LIST -> Map.of(
                        "objects", List.of(Map.of(
                                "apiName", "ProductObj",
                                "displayName", "Product",
                                "active", true)));
                default -> Map.of("ok", true, "path", path);
            };
            String dataId = path.endsWith("/create") ? idFor(objectApiName) : null;
            return new FxiaokeResponse<>(
                    context.traceId(),
                    0,
                    null,
                    null,
                    dataId,
                    data,
                    context.requestId());
        };
    }

    @SuppressWarnings("unchecked")
    private String objectApiName(Object payload) {
        Object value = findObjectApiName(payload);
        return value == null ? null : String.valueOf(value);
    }

    private Object findObjectApiName(Object value) {
        if (value instanceof Map<?, ?> map) {
            for (String key : List.of("dataObjectApiName", "apiName", "objectApiName")) {
                if (map.containsKey(key)) {
                    return map.get(key);
                }
            }
            for (Object item : map.values()) {
                Object found = findObjectApiName(item);
                if (found != null) {
                    return found;
                }
            }
        }
        if (value instanceof List<?> list) {
            for (Object item : list) {
                Object found = findObjectApiName(item);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private String idFor(String objectApiName) {
        return objectApiName == null ? "mock-id" : objectApiName + "-id";
    }

    private void cleanup(String requestId) {
        jdbcTemplate.update(
                """
                        DELETE FROM audit.api_call_payload payload
                        USING audit.api_call_log log
                        WHERE log.id = payload.log_id
                          AND log.started_at = payload.started_at
                          AND log.request_id = ?
                        """,
                requestId);
        jdbcTemplate.update("DELETE FROM audit.api_call_log WHERE request_id = ?", requestId);
    }

    private DataSource dataSource() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setUrl(System.getProperty("api.audit.pg.url", DEFAULT_JDBC_URL));
        dataSource.setUsername(System.getProperty("api.audit.pg.username", DEFAULT_USERNAME));
        dataSource.setPassword(System.getProperty("api.audit.pg.password", DEFAULT_PASSWORD));
        return dataSource;
    }

    @RestController
    private static final class EchoController {

        @PostMapping("/audit-test/echo")
        Map<String, Object> echo(@RequestBody Map<String, Object> body,
                                 @RequestParam String keyword) {
            return Map.of(
                    "received", body,
                    "keyword", keyword);
        }
    }

    private record SingleRepositoryProvider(ApiCallAuditRepository repository)
            implements org.springframework.beans.factory.ObjectProvider<ApiCallAuditRepository> {

        @Override
        public ApiCallAuditRepository getObject(Object... args) {
            return repository;
        }

        @Override
        public ApiCallAuditRepository getIfAvailable() {
            return repository;
        }

        @Override
        public ApiCallAuditRepository getIfUnique() {
            return repository;
        }

        @Override
        public ApiCallAuditRepository getObject() {
            return repository;
        }
    }
}
