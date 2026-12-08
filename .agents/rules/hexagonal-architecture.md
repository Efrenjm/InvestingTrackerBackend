---
trigger: always_on
description: Hexagonal Architecture (Ports & Adapters) invariants, simplicity, and reactive best practices in Spring Boot 4.1.2
---

# Rule: Hexagonal Architecture & Reactive Standards (`backend/`)

## 1. Strict Layer Separation (verified by `ArchitectureDependencyTest`)

- **`domain`**: 100% pure Java (`java.*` and `lombok.*`). **Forbidden** to import `org.springframework.*`, `org.bson.*`, `jakarta.*`, `com.fasterxml.*`, or `reactor.*`.
  - All IDs are `String` and all timestamps are `java.time.Instant`.
  - Entity-specific business rules and invariants live as methods on the domain model (`User`, `Organization`, `Transaction`).
- **`application`**: May only import `domain.*`, `reactor.core.publisher.*`, `java.*`, and `lombok.*`. **Forbidden** to import `org.springframework.*` (no `@Service`, `ServerWebExchange`, or `PasswordEncoder`), `org.bson.*`, or `jakarta.*`.
  - Inbound ports in `application.port.in.*`, outbound ports in `application.port.out.*`, commands/summaries as `record`s in `application.dto.*`, use cases in `application.service.*`.
  - Use cases are registered as `@Bean` exclusively in `infrastructure.config.UseCaseConfig`.
- **`infrastructure`**: Implements `application.port.out.*`. `org.bson.types.ObjectId` lives strictly in `infrastructure.persistence.mongodb.*`; always validate `ObjectId.isValid(id)` before constructing an `ObjectId` and return `Mono.empty()` if invalid.
- **`interfaces.rest`**: Consumes only `application.port.in.*`. **Forbidden** to import `infrastructure.persistence.*` or `org.bson.*`, return `domain.model.User` directly to the HTTP client, or return `null` from reactive methods.

## 2. Simplicity Over Over-Abstraction

- **No double service layer**: Do not create redundant `DomainService` + `ApplicationService` pairs.
- **No magic mapping frameworks**: Use explicit static mappers (`toDomain` / `toDocument`) or `from(...)` factory methods on `record`s (avoid MapStruct).
- **Flat exception hierarchy**: Every business exception must extend one of the 5 base classes in `domain.exception` (`DomainValidationException`, `AuthenticationDomainException`, `AuthorizationDomainException`, `ResourceNotFoundException`, `ResourceConflictException`) handled by a single `GlobalExceptionHandler`.
- **No unnecessary manual `Aggregation` pipelines**: Prefer simple port queries (`findAllByIds`) and typed projections in Java.

## 3. Spring Boot 4.1.2 & WebFlux Guardrails

- **`WebFilter` in Security**:
  - **Never** chain `.switchIfEmpty(Mono.defer(() -> chain.filter(exchange)))` after `.flatMap(... -> chain.filter(exchange))`; because `chain.filter(...)` returns `Mono<Void>` (always empty), it would execute the filter chain twice and trigger `UnsupportedOperationException` on `ReadOnlyHttpHeaders`. Resolve first with `Optional` + `.defaultIfEmpty(Optional.empty())` and invoke `chain.filter(exchange)` only once.
  - **Do not** expose a security filter as a global `@Bean WebFilter` if it is already registered via `addFilterAt(...)` in `SecurityWebFilterChain`.
- **Blocking operations**: Any blocking call (e.g., `JavaMailSender.send`) must be wrapped in `Mono.fromRunnable(...).subscribeOn(Schedulers.boundedElastic())`.
- **MongoDB in Spring Boot 4**: Use `spring.mongodb.*` properties and do not extend `AbstractReactiveMongoConfiguration` in `MongoConfig` (declare only `@Bean ReactiveMongoTransactionManager`).
- **HTTP Cookies**: Cookie management (`ResponseCookie`) belongs exclusively to `interfaces.rest`, never to `application.service` or `TokenProviderPort`.
