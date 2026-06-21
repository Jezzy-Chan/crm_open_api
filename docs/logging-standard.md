# Logging Standard

## Goals

- Every inbound endpoint, application service, external client, messaging handler, cache boundary, and database gateway should have structured lifecycle logs.
- Logs must be useful for troubleshooting latency and failure without leaking credentials, request bodies, tokens, or tenant payload data.
- Prefer AOP operation logs for method boundaries. Add explicit logs only for non-Spring-managed boundaries such as local cache hit/miss or third-party callbacks.

## Event Names

- `event=operation.begin`: public Spring component method entered.
- `event=operation.end`: public Spring component method completed successfully.
- `event=operation.error`: public Spring component method failed.
- `event=cache.hit`: cache lookup succeeded.
- `event=cache.miss`: cache lookup missed.
- `event=cache.put`: cache value written.
- `event=cache.invalidate`: cache value removed or invalidated.

## Required Fields

- `category`: `inbound`, `service`, `external`, `messaging`, or `database`.
- `component`: class or bean role.
- `method`: method name for AOP operation logs.
- `elapsedMs`: required for `operation.end` and `operation.error`.
- `cache`: logical cache name for cache events.
- `traceId`: include when available.
- Domain identifiers may be logged only when they are not credentials, for example `objectApiName`, `tenantKey`, `fieldCount`, `dataId` when needed.

## Sensitive Data Rules

- Do not log request bodies, full response bodies, API keys, app secrets, permanent codes, corp access tokens, bearer tokens, passwords, or authorization headers.
- Do not call `toString()` on request DTOs or arbitrary result DTOs in logs.
- AOP logs summarize results by type and size only.
- Exception messages are sanitized before operation error logging.

## Coverage

- Controllers are covered by `OperationLoggingAspect` as `category=inbound`.
- Services/components are covered as `category=service` unless classified as external or messaging.
- Clients/gateways/http executors are covered as `category=external`.
- Publishers/listeners are covered as `category=messaging`.
- Spring repositories and repository proxies are covered as `category=database`.
- Local Caffeine and Redis token caches use explicit cache event logs because direct cache operations are not Spring AOP join points.
