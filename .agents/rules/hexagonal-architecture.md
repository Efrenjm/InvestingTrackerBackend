---
trigger: glob
glob: "backend/**"
description: Invariantes de Arquitectura Hexagonal (Puertos y Adaptadores), simplicidad y buenas prácticas reactivas en Spring Boot 4.1.2 para backend/
---

# Regla: Arquitectura Hexagonal y Estándares Reactivos (`backend/`)

## 1. Separación estricta de capas (verificada por `ArchitectureDependencyTest`)

- **`domain`**: 100% Java puro (`java.*` y `lombok.*`). **Prohibido** importar `org.springframework.*`, `org.bson.*`, `jakarta.*`, `com.fasterxml.*` o `reactor.*`.
  - Todos los IDs son `String` y todas las marcas de tiempo son `java.time.Instant`.
  - Las reglas e invariantes propias de cada entidad viven como métodos en el modelo (`User`, `Organization`, `Transaction`).
- **`application`**: Solo puede importar `domain.*`, `reactor.core.publisher.*`, `java.*` y `lombok.*`. **Prohibido** importar `org.springframework.*` (ni `@Service`, ni `ServerWebExchange`, ni `PasswordEncoder`), `org.bson.*` o `jakarta.*`.
  - Puertos de entrada en `application.port.in.*`, puertos de salida en `application.port.out.*`, comandos/resúmenes como `record` en `application.dto.*`, casos de uso en `application.service.*`.
  - Los casos de uso se registran como `@Bean` exclusivamente en `infrastructure.config.UseCaseConfig`.
- **`infrastructure`**: Implementa `application.port.out.*`. `org.bson.types.ObjectId` vive únicamente en `infrastructure.persistence.mongodb.*`; siempre validar `ObjectId.isValid(id)` antes de construir un `ObjectId` y devolver `Mono.empty()` si es inválido.
- **`interfaces.rest`**: Solo consume `application.port.in.*`. **Prohibido** importar `infrastructure.persistence.*` o `org.bson.*`, devolver `domain.model.User` directamente al cliente HTTP o retornar `null` en métodos reactivos.

## 2. Simplicidad sobre sobre-abstracción

- **Sin doble capa de servicios**: no crear `DomainService` + `ApplicationService` redundantes.
- **Sin frameworks mágicos de mapeo**: usar mappers estáticos explícitos (`toDomain` / `toDocument`) o métodos `from(...)` en `record`s (evitar MapStruct).
- **Excepciones planas**: toda excepción de negocio debe extender una de las 5 clases base en `domain.exception` (`DomainValidationException`, `AuthenticationDomainException`, `AuthorizationDomainException`, `ResourceNotFoundException`, `ResourceConflictException`) manejadas por un único `GlobalExceptionHandler`.
- **Sin pipelines `Aggregation` manuales innecesarios**: preferir consultas simples en puertos (`findAllByIds`) y proyecciones tipadas en Java.

## 3. Guardrails de Spring Boot 4.1.2 y WebFlux

- **`WebFilter` en Security**:
  - **Nunca** encadenar `.switchIfEmpty(Mono.defer(() -> chain.filter(exchange)))` después de `.flatMap(... -> chain.filter(exchange))`; como `chain.filter(...)` devuelve `Mono<Void>` (siempre vacío), ejecutaría la cadena dos veces provocando `UnsupportedOperationException` en `ReadOnlyHttpHeaders`. Resolver primero con `Optional` + `.defaultIfEmpty(Optional.empty())` y llamar `chain.filter(exchange)` una sola vez.
  - **No** exponer un filtro de seguridad como `@Bean WebFilter` global si ya se registra con `addFilterAt(...)` dentro de `SecurityWebFilterChain`.
- **Operaciones bloqueantes**: cualquier llamada bloqueante (ej. `JavaMailSender.send`) debe envolverse en `Mono.fromRunnable(...).subscribeOn(Schedulers.boundedElastic())`.
- **MongoDB en Spring Boot 4**: usar propiedades `spring.mongodb.*` y no extender `AbstractReactiveMongoConfiguration` en `MongoConfig` (declarar solo `@Bean ReactiveMongoTransactionManager`).
- **Cookies HTTP**: la gestión de cookies (`ResponseCookie`) pertenece exclusivamente a `interfaces.rest`, nunca a `application.service` ni a `TokenProviderPort`.
