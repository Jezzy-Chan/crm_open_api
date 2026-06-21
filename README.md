# CRM OpenAPI

基于 Spring Boot 3.2 的纷享销客（Fxiaoke）OpenAPI V2 网关与集成服务。本项目包含两个 Maven 模块：一个面向外部调用者的 **API 网关**（`crm-open-api`），以及一个开箱即用的 **纷享销客集成示例**（`fxiaoke-integration`）。

## 模块结构

```
.
├── pom.xml                          # 根 POM（crm-open-api）
├── fxiaoke-integration/             # 独立的纷享销客集成示例模块
│   ├── pom.xml
│   └── src/main/java/com/example/fxiaoke/
│       ├── config/                  # RestClient、重试、属性配置
│       ├── interceptor/             # 认证拦截器 & Mock 服务器
│       ├── service/                 # 认证、审批、产品三类服务
│       └── model/                   # 请求/响应 DTO
├── src/                             # crm-open-api 主模块
│   └── main/java/com/example/crmopenapi/
│       ├── gateway/                 # 网关层：签名、鉴权、限流
│       ├── security/                # 安全过滤器（旧版入口）
│       ├── audit/                   # API 调用审计：记录、持久化、HTTP 过滤
│       ├── logging/                 # 操作日志 AOP 切面
│       └── fxiaoke/                 # 纷享销客 OpenAPI 客户端 SDK
│           ├── client/              # HTTP 执行器 & API 客户端
│           ├── token/               # Token 获取与缓存（Caffeine + Redis）
│           ├── tenant/              # 多租户凭证解析
│           ├── object/              # 对象 CRUD（创建/更新/查询/删除/转交）
│           ├── approval/            # 审批流程（同意/拒绝/退回）
│           ├── async/               # 异步事件（RabbitMQ 发布/消费）
│           ├── application/         # 事件处理器
│           ├── config/              # Resilience4j、RestClient、RabbitMQ
│           ├── model/               # 产品对象模型
│           └── common/              # 工具类（TraceId、文本处理、不可变拷贝）
└── docs/
    ├── logging-standard.md          # 日志规范
    └── sql/001_create_api_call_audit_log_postgresql.sql  # 审计表 DDL
```

## 技术栈

| 类别 | 技术 |
|------|------|
| 框架 | Spring Boot 3.2.12、Spring Web MVC、Spring AOP、Spring AMQP、Spring Data JPA |
| 弹性 | Resilience4j 2.2.0（限流、重试、断路器） |
| 缓存 | Caffeine（本地）+ Redisson 3.27.2（Redis 分布式） |
| 数据库 | PostgreSQL 13+（JPA / 分区表审计） |
| 消息 | RabbitMQ（异步事件总线） |
| 追踪 | Micrometer Tracing（Brave bridge） |
| 语言 | Java 17 |

## 核心功能

### 1. API 网关（`gateway`）

为外部调用者提供统一的安全入口，请求处理链路如下：

```
MdcTraceFilter → RateLimitInterceptor → ApiAuthInterceptor → Controller
```

- **签名验证** — HMAC-SHA256 对 `METHOD\nPATH\nQUERY\nTIMESTAMP\nNONCE\nBODY` 进行规范字符串计算，支持 `sha256=` 前缀签名，使用常量时间比较防侧信道攻击
- **防重放** — 基于 Redis 的 Nonce 唯一性守卫，防止请求被重放
- **时间窗口** — 请求时间戳可配置容差（默认 ±5 分钟），抵御时钟偏移
- **限流** — Redis 滑动窗口限流器，支持按 Partner AppKey + 路由维度的并发桶；无 AppKey 请求落入 anonymous 桶
- **全局异常处理** — `GlobalExceptionHandler` 统一返回 `ApiErrorResponse` 结构

### 2. 纷享销客客户端（`fxiaoke`）

#### Token 管理
- **三级缓存**：本地 Caffeine → Redis → 分布式锁保护下远程刷新
- **被动容错**：业务层捕获 `errorCode=4000x` 时触发 `forceRefresh()`，先清理缓存再串行刷新，避免多实例拿到不同版本 Token
- **倾斜时间**：提前 N 分钟刷新（默认 PT2M），避免服务端与时钟偏差导致 Token 过期

#### 对象操作（Object）
`FxiaokeObjectClient<T>` 提供完整的对象生命周期：
- `add` / `update` — 创建/更新，带字段校验（`FxiaokeMutationFieldValidator`）
- `get` / `query` — 单条获取和条件查询（`FxiaokeQueryFilter`、`FxiaokeQueryOperator`）
- `invalid` / `recover` / `delete` — 失效/恢复/删除
- `changeOwner` — 批量转交

支持 **自定义对象**（`FxiaokeCustomObjectClient`）和 **预设对象**（`FxiaokePresetObjectClient`）。

#### 审批流程（Approval）
`FxiaokeApprovalClient` 封装审批实例与任务的操作：
- `queryInstance` / `queryTask` — 查询
- `agree` / `reject` / `rejectToNode` — 审批动作（同意、拒绝、退回节点）

#### 异步事件（Async）
基于 RabbitMQ 的事件驱动模型：
- `FxiaokeEventPublisher` — 发布到主交换器、重试交换器、死信队列（DLQ）
- `FxiaokeMessageListener` — 消费事件并委托给处理器
- `FxiaokeAsyncEventHandler` — 异步事件处理入口

#### 多租户（Tenant）
- `FxiaokeTenantContext` — ThreadLocal 保存当前租户 Key
- `FxiaokeTenantCredentialResolver` — 按租户 Key 解析 appId/appSecret/permanentCode

### 3. API 调用审计（`audit`）

记录所有入站/出站 API 调用，支持按 PostgreSQL 按月分区：

| 字段 | 说明 |
|------|------|
| `call_direction` | INBOUND / OUTBOUND / INTERNAL |
| `call_category` | HTTP / OPENAPI / CACHE / DATABASE / MESSAGE / SCHEDULED / OTHER |
| `request_payload_sha256` | 请求体哈希（非明文存储） |
| `response_payload_sha256` | 响应体哈希 |
| `request_payload_preview` | 截断后的预览文本 |

- 独立 `audit.api_call_payload` 表存储完整脱敏 payload，与热元数据表分离
- `ApiCallHttpAuditFilter` 自动拦截 HTTP 请求/响应
- `FxiaokeApiClientAuditAspect` 通过 AOP 审计 `FxiaokeApiClient` 调用
- 自动生成分区（`audit.create_api_call_log_monthly_partitions`）

### 4. 操作日志（`logging`）

`OperationLoggingAspect` 通过 AOP 自动为 Spring 组件记录结构化生命周期日志：

| 事件 | 触发时机 |
|------|----------|
| `operation.begin` | 方法进入 |
| `operation.end` | 方法正常返回，含 `elapsedMs` 和结果摘要 |
| `operation.error` | 方法异常退出，含 `elapsedMs` 和已消毒的错误信息 |

类别自动推断：`inbound`（Controller）、`service`、`external`（Client/Gateway）、`messaging`（Publisher/Listener）、`database`（Repository）。

敏感数据严格脱敏：不记录请求体/响应体/密钥/Token，仅记录类型、大小等摘要。

## 快速开始

### 主模块（crm-open-api）

```bash
# 编译
mvn clean package

# 运行（需要本地 PostgreSQL 和 Redis）
mvn spring-boot:run
```

配置项位于 [`src/main/resources/application.yml`](src/main/resources/application.yml)，建议通过环境变量覆盖敏感值：

```yaml
crm:
  gateway:
    enabled: true
    max-body-bytes: 1048576          # 1MB 请求体上限
    security:
      timestamp-tolerance: 5m
      nonce-ttl: 10m
      redis-fail-closed: true        # Redis 不可用时拒绝鉴权
    rate-limit:
      default-permits: 50
      window: 1s
      redis-fail-open: true          # Redis 不可用时放行限流
    # partners:                       # 生产环境通过配置中心注入
    #   partner-app-key:
    #     app-secret: ${CRM_GATEWAY_PARTNER_SECRET}
    #     tenant-id: tenant-a
```

### 集成示例（fxiaoke-integration）

独立可运行的 Spring Boot 应用，默认开启 Mock 模式：

```bash
cd fxiaoke-integration
mvn spring-boot:run
```

配置项位于 [`fxiaoke-integration/src/main/resources/application.yml`](fxiaoke-integration/src/main/resources/application.yml)：

```yaml
fxiaoke:
  host: ${FXIAOKE_HOST:https://open.fxiaoke.com}
  app-id: ${FXIAOKE_APP_ID:mock-app-id}
  app-secret: ${FXIAOKE_APP_SECRET:mock-app-secret}
  permanent-code: ${FXIAOKE_PERMANENT_CODE:mock-permanent-code}
  mock-enabled: ${FXIAOKE_MOCK_ENABLED:true}   # 接真实 API 时改为 false
  retry:
    max-attempts: 3
    multiplier: 2.0
```

## 测试

```bash
# 运行全部测试
mvn test

# 运行网关测试
mvn test -pl . -Dtest="com.example.crmopenapi.gateway.*"

# 运行审计集成测试
mvn test -pl . -Dtest="ApiCallAuditPostgresIntegrationTest"
```

测试覆盖 27 个测试类，包括：
- 网关签名验证、限流拦截、异常处理
- Token 服务与缓存行为
- 对象客户端 API 调用
- 异步事件发布/消费
- 操作日志 AOP
- 本地压力测试（`FxiaokeLocalPressureTest`）

## 日志规范

详见 [`docs/logging-standard.md`](docs/logging-standard.md)：
- 所有 Spring 组件公共方法自动记录 `operation.begin` / `operation.end` / `operation.error`
- 缓存操作记录 `cache.hit` / `cache.miss` / `cache.put` / `cache.invalidate`
- 禁止在日志中输出请求体、响应体、API 密钥、Token、密码等敏感数据

## 安全注意

- 不要把明文密钥、`appSecret`、`permanentCode` 提交到代码仓库
- 生产环境请通过配置中心、环境变量或 `settings.local.json` 注入
- Redis 不可用时的故障策略：鉴权 **fail-closed**（拒绝），限流 **fail-open**（放行）

## License

示例代码，仅供学习和参考使用。
