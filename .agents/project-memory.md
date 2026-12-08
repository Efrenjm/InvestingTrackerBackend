# Project Memory — InvestingTracker Backend

## 1. Stack Real Actual
- **Lenguaje / Build**: Java 25, Gradle 9.9.3 (`./backend/gradlew -p backend ...`).
- **Framework**: Spring Boot 4.1.2 (WebFlux reactivo, Spring Security WebFlux, Spring Data MongoDB Reactive, JavaMail SMTP, Jakarta Validation).
- **JWT**: JJWT 0.13.0 (`app.jwt.secret` vía `${JWT_SECRET}` sin valor por defecto hardcodeado, y `app.jwt.expiration-ms` vía `${JWT_EXPIRATION_MS}`). Nunca agregar fallbacks hardcodeados para secretos en `application.yml` ni en código fuente; preguntar siempre al usuario antes de introducir nuevas variables de entorno o valores por defecto.
- **Alcance actual**: sin Redis ni Twilio en `build.gradle`. No asumir su existencia ni crear adaptadores para ellos salvo que se instalen explícitamente.

## 2. Mapa de Arquitectura Vigente (`org.efrenjm.investingtracker`)
- **`domain`**:
  - `domain.model.{user, organization, transaction}`: POJOs puros (`User`, `Organization`, `Account`, `AccountType`, `AccountConfig`, `Role`, `UserRole`, `Permissions`, `Rule`, `RuleConfig`, `Periodicity`, `TransactionCategory`, `Transaction`, `AccountAllocation`).
  - `domain.exception`: `DomainException` + 5 subtipos (`DomainValidationException` 400, `AuthenticationDomainException` 401, `AuthorizationDomainException` 403, `ResourceNotFoundException` 404, `ResourceConflictException` 409).
- **`application`**:
  - `application.port.in`: `AuthUseCase`, `UserManagementUseCase`, `AccountManagementUseCase`.
  - `application.port.out`: `UserRepositoryPort`, `OrganizationRepositoryPort`, `TransactionRepositoryPort`, `PasswordEncoderPort`, `TokenProviderPort`, `EmailSenderPort`, `TransactionalPort`.
  - `application.dto`: `AccountSummary`, `OrganizationSummary`, `PublicProfile`, `UserProfileResult`, `UpdateProfileCommand`, `CreateAccountCommand`.
  - `application.service`: `AuthenticationService`, `UserManagementService`, `AccountManagementService`.
- **`infrastructure`**:
  - `persistence.mongodb.{document, mapper, repository, adapter}`: Documentos con `@Field` snake_case compatibles con las colecciones existentes (`users`, `organizations`, `transactions`), mappers estáticos y adaptadores de puertos.
  - `security`: `JwtTokenAdapter`, `BCryptPasswordEncoderAdapter`, `JwtAuthenticationFilter`, `AuthenticatedPrincipal`, `@AuthenticatedUser`, `AuthenticatedUserResolver`, `SecurityConfig`.
  - `mail`: `SmtpEmailSenderAdapter` (en `Schedulers.boundedElastic()`).
  - `config`: `MongoConfig`, `WebFluxConfig`, `UseCaseConfig`.
- **`interfaces.rest`**:
  - `controller`: `AuthenticationController` (`/auth`), `UserManagementController` (`/user`), `AccountManagementController` (`/account`).
  - `dto.{auth, user, account}`: DTOs de entrada/salida validados con Jakarta Validation.
  - `advice`: `GlobalExceptionHandler` + `ApiErrorResponse`.

## 3. Decisiones Arquitectónicas Clave
1. **Conservación de `Organization`**: Se mantiene `Organization` (no renombrado a `Wallet`) para preservar compatibilidad directa con MongoDB y simplicidad de dominio.
2. **Unificación de IDs y fechas**: `String` e `Instant` en `domain`, `application` e `interfaces.rest`; `ObjectId` y `Date` encapsulados en `infrastructure.persistence.mongodb`.
3. **Sin agregaciones manuales de Mongo**: `getFriends`, `getOrganizations` y `getAllUserAccounts` usan `findAllByIds` en los puertos y proyección tipada en Java.
4. **Seguridad desacoplada**: `@AuthenticatedUser` inyecta `AuthenticatedPrincipal(String userId)` (o `String`), nunca la entidad `User`. Ningún controlador serializa `User` directamente.

## 4. Lecciones Aprendidas y Trampas Conocidas (Spring Boot 4.1.2 / WebFlux)
- **Testing en Spring Boot 4**: `@WebFluxTest` vive en `org.springframework.boot.webflux.test.autoconfigure.WebFluxTest` (requiere `spring-boot-starter-webflux-test`) y `@MockBean` fue reemplazado por `@MockitoBean` (`org.springframework.test.context.bean.override.mockito.MockitoBean`).
- **Configuración de test**: `src/test/resources/application.yml` provee propiedades locales seguras (`spring.mongodb.ssl.enabled=false`, `spring.mail.host=localhost`, `app.jwt.secret`) para que `@SpringBootTest` cargue sin variables externas ni SSL bundle.
- **Doble ejecución en `WebFilter`**: Nunca encadenar `.switchIfEmpty(chain.filter(exchange))` tras `.flatMap(... -> chain.filter(exchange))` porque `Mono<Void>` siempre completa vacío y dispara `ReadOnlyHttpHeaders` (`UnsupportedOperationException`). Tampoco registrar `JwtAuthenticationFilter` como `@Bean WebFilter` global además de `addFilterAt(...)`.
- **Verificación arquitectónica**: `ArchitectureDependencyTest` valida automáticamente en cada `./backend/gradlew -p backend test` que no existan imports prohibidos entre capas.
- **Sin `@SuppressWarnings` ni `java.util.Date`**: Nunca agregar `@SuppressWarnings` ni `// NOSONAR` sin consultar primero al usuario. Usar `java.time.Instant` en todo el backend (incluyendo documentos Mongo y claims JWT `Claims.ISSUED_AT` / `Claims.EXPIRATION` con `Instant.getEpochSecond()`).

## 5. Backlog y Documentación Complementaria (`docs/backlog/`)
- Carpeta de backlog del backend: [docs/backlog/](../docs/backlog/).
- [social_features.md](../docs/backlog/social_features.md): concentra el backlog de características sociales (como agregar amigos, validación de usuarios activos, privacidad/descubrimiento de perfiles) y reglas colaborativas pendientes en organizaciones compartidas (invitaciones y sucesión de rol `OWNER`).
