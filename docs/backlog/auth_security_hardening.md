# Backlog: Hardening de Seguridad en Autenticación (Backend)

Este documento registra el estado del hardening de seguridad en [AuthenticationController.java](../../src/main/java/org/efrenjm/investingtracker/interfaces/rest/controller/AuthenticationController.java), [AuthenticationService.java](../../src/main/java/org/efrenjm/investingtracker/application/service/AuthenticationService.java), [SecurityConfig.java](../../src/main/java/org/efrenjm/investingtracker/infrastructure/security/SecurityConfig.java) y [JwtTokenAdapter.java](../../src/main/java/org/efrenjm/investingtracker/infrastructure/security/JwtTokenAdapter.java).

---

## Completado

- **Cookies, CSRF y CORS**:
  - Cookie `jwt` endurecida con `HttpOnly=true`, `Secure=${COOKIE_SECURE}`, `SameSite=${COOKIE_SAME_SITE}` y `maxAge` sincronizado con `${JWT_EXPIRATION_MS}`.
  - CSRF habilitado con `CookieServerCsrfTokenRepository.withHttpOnlyFalse()` (`XSRF-TOKEN` / `X-XSRF-TOKEN`) y `ServerCsrfTokenRequestAttributeHandler` + endpoint `GET /auth/csrf` para bootstrap en Angular.
  - CORS restringido a `app.base-url` con `allowCredentials(true)` y cabeceras `Content-Security-Policy` + `Referrer-Policy`.
- **Revocación de sesiones JWT**:
  - Claim `tv` (`tokenVersion`) en JWT y validación de `issuer` en un único parseo.
  - Incremento de `tokenVersion` en `logout`, `updatePassword` y `verifyEmailUpdateCode`, invalidando sesiones activas previas inmediatamente.
- **Hardening de OTP y reenvío**:
  - Cambio de `GET /auth/refresh-code?userId=...` a `POST /auth/refresh-code` con `{ email }` en el body.
  - Códigos OTP almacenados como hash HMAC-SHA256 (derivado de `app.jwt.secret`) y comparados en tiempo constante (`MessageDigest.isEqual`).
  - Límite de 5 intentos fallidos (`verificationAttempts`) con invalidación automática del OTP y cooldown de 60 segundos (`lastCodeSentAt`) para reenvíos.
  - Eliminado el reenvío automático de OTP al validar un código expirado y la mutación en BD para estados sin `updateEmailRequest`.
  - Separada la verificación de cambio de email al endpoint autenticado `POST /auth/email/verify`.
- **Anti-enumeración y sanitización**:
  - Respuestas genéricas `202 Accepted` en `register`, `refresh-code` y `PUT /auth/email` (sin `userId` ni `409 Conflict`), con correo informativo al titular cuando ya existe cuenta en `register`.
  - Errores unificados en `verify-code` y `login` (`401 Invalid credentials` también para cuentas inactivas) + mitigación de timing attack con verificación dummy de BCrypt.
  - `GlobalExceptionHandler` oculta detalles internos en errores `500`.
  - Validación de contraseñas ampliada a 8–72 caracteres (con límite máximo de 72 en `LoginRequestDTO`).

---

## Pendiente en Backlog

### 1. Rate Limiting (protección contra fuerza bruta y abuso de endpoints públicos)
- **Estado actual**: Existe cooldown de 60 s por usuario en reenvío de OTP y límite de 5 intentos por código, pero no hay rate limiting por IP ni por cuenta en `POST /auth/login`, `POST /auth/register`, `POST /auth/verify-code` y `POST /auth/refresh-code`.
- **Pendiente**:
  - Definir un puerto `RateLimiterPort` en `application.port.out` para mantener independencia de infraestructura.
  - Evaluar estrategia de implementación:
    - Adaptador en MongoDB con colección de contadores e índice TTL (compartido entre réplicas sin agregar Redis), o
    - Librería `Bucket4j` / Redis, o delegación al API Gateway / reverse proxy en producción.
  - Implementar bloqueo progresivo / backoff exponencial tras múltiples fallos consecutivos en `login`.

### 2. Limpieza automática de cuentas pendientes no verificadas (TTL en MongoDB)
- **Estado actual**: Los usuarios con `active: false` solo se eliminan cuando otro registro solicita exactamente el mismo correo tras expirar el código.
- **Pendiente**:
  - Crear un índice TTL parcial en MongoDB sobre la colección `users` (`partialFilterExpression: { active: false }`, ej. expiración a las 24 h sobre `created_at`) para evitar crecimiento ilimitado por registros masivos abandonados.
  - Documentar/asegurar en migraciones/setup de MongoDB el índice único parcial sobre `email` (`email != null`) y el índice sobre `update_email_request`.

### 3. Flujo de recuperación de contraseña (`forgot-password` / `reset-password`)
- **Pendiente**:
  - Cuando se implemente, debe reutilizar el mismo diseño de seguridad: respuestas genéricas anti-enumeración, código/token hasheado con HMAC, TTL corto, uso único, límite de intentos y revocación de `tokenVersion` al restablecer la contraseña.
