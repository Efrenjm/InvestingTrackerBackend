# Project Memory — InvestingTracker Backend

## 1. Current Actual Stack
- **Language / Build**: Java 25, Gradle 9.9.3 (`./backend/gradlew -p backend ...`).
- **Framework**: Spring Boot 4.1.2 (Reactive WebFlux, Spring Security WebFlux, Spring Data MongoDB Reactive, JavaMail SMTP, Jakarta Validation).
- **JWT**: JJWT 0.13.0 (`app.jwt.secret` via `${JWT_SECRET}` with no hardcoded default, and `app.jwt.expiration-ms` via `${JWT_EXPIRATION_MS}`). Never add hardcoded fallbacks for secrets in `application.yml` or source code; always ask the user before introducing new environment variables or default values.
- **Current Scope**: No Redis or Twilio in `build.gradle`. Do not assume they exist or create adapters for them unless explicitly installed.

## 2. Current Architecture Map (`org.efrenjm.investingtracker`)
- **`domain`**:
  - `domain.model.{user, organization, transaction}`: Pure POJOs (`User`, `Organization`, `Account`, `AccountType`, `AccountConfig`, `Role`, `UserRole`, `Permissions`, `Rule`, `RuleConfig`, `Periodicity`, `TransactionCategory`, `Transaction`, `AccountAllocation`).
  - `domain.exception`: `DomainException` + 5 subtypes (`DomainValidationException` 400, `AuthenticationDomainException` 401, `AuthorizationDomainException` 403, `ResourceNotFoundException` 404, `ResourceConflictException` 409).
- **`application`**:
  - `application.port.in`: `AuthUseCase`, `UserManagementUseCase`, `AccountManagementUseCase`.
  - `application.port.out`: `UserRepositoryPort`, `OrganizationRepositoryPort`, `TransactionRepositoryPort`, `PasswordEncoderPort`, `TokenProviderPort`, `EmailSenderPort`, `TransactionalPort`.
  - `application.dto`: `AccountSummary`, `OrganizationSummary`, `PublicProfile`, `UserProfileResult`, `UpdateProfileCommand`, `CreateAccountCommand`.
  - `application.service`: `AuthenticationService`, `UserManagementService`, `AccountManagementService`.
- **`infrastructure`**:
  - `persistence.mongodb.{document, mapper, repository, adapter}`: Documents with snake_case `@Field` annotations compatible with existing collections (`users`, `organizations`, `transactions`), static mappers, and port adapters.
  - `security`: `JwtTokenAdapter`, `BCryptPasswordEncoderAdapter`, `JwtAuthenticationFilter`, `AuthenticatedPrincipal`, `@AuthenticatedUser`, `AuthenticatedUserResolver`, `SecurityConfig`.
  - `mail`: `SmtpEmailSenderAdapter` (on `Schedulers.boundedElastic()`).
  - `config`: `MongoConfig`, `WebFluxConfig`, `UseCaseConfig`.
- **`interfaces.rest`**:
  - `controller`: `AuthenticationController` (`/auth`), `UserManagementController` (`/user`), `AccountManagementController` (`/account`).
  - `dto.{auth, user, account}`: Request/response DTOs validated with Jakarta Validation.
  - `advice`: `GlobalExceptionHandler` + `ApiErrorResponse`.

## 3. Key Architectural Decisions
1. **Keeping `Organization`**: `Organization` is kept (not renamed to `Wallet`) to preserve direct compatibility with MongoDB and domain simplicity.
2. **Unified IDs and Timestamps**: `String` and `Instant` across `domain`, `application`, and `interfaces.rest`; `ObjectId` and `Date` encapsulated inside `infrastructure.persistence.mongodb`.
3. **No manual MongoDB aggregations**: `getFriends`, `getOrganizations`, and `getAllUserAccounts` use `findAllByIds` on ports and typed projections in Java.
4. **Decoupled security**: `@AuthenticatedUser` injects `AuthenticatedPrincipal(String userId)` (or `String`), never the `User` entity. No controller serializes `User` directly.

## 4. Lessons Learned & Known Pitfalls (Spring Boot 4.1.2 / WebFlux)
- **Testing in Spring Boot 4**: `@WebFluxTest` lives in `org.springframework.boot.webflux.test.autoconfigure.WebFluxTest` (requires `spring-boot-starter-webflux-test`) and `@MockBean` was replaced by `@MockitoBean` (`org.springframework.test.context.bean.override.mockito.MockitoBean`).
- **Test configuration**: `src/test/resources/application.yml` provides safe local properties (`spring.mongodb.ssl.enabled=false`, `spring.mail.host=localhost`, `app.jwt.secret`) so `@SpringBootTest` loads without external variables or an SSL bundle.
- **Double execution in `WebFilter`**: Never chain `.switchIfEmpty(chain.filter(exchange))` after `.flatMap(... -> chain.filter(exchange))` because `Mono<Void>` always completes empty and triggers `ReadOnlyHttpHeaders` (`UnsupportedOperationException`). Also do not register `JwtAuthenticationFilter` as a global `@Bean WebFilter` in addition to `addFilterAt(...)`.
- **Architecture verification**: `ArchitectureDependencyTest` automatically validates on every `./backend/gradlew -p backend test` run that no forbidden cross-layer imports exist.
- **No `@SuppressWarnings` or `java.util.Date`**: Never add `@SuppressWarnings` or `// NOSONAR` without consulting the user first. Use `java.time.Instant` across the entire backend (including MongoDB documents and JWT claims `Claims.ISSUED_AT` / `Claims.EXPIRATION` via `Instant.getEpochSecond()`).

## 5. Backlog & Supporting Documentation (`docs/backlog/`)
- Backend backlog folder: [docs/backlog/](../docs/backlog/).
- [social_features.md](../docs/backlog/social_features.md): tracks the social features backlog (e.g., adding friends, active user validation, profile privacy/discovery) and pending collaborative rules for shared organizations (invitations and `OWNER` role succession).
