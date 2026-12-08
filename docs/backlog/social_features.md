# Backlog: Características Sociales y Colaborativas

Este documento concentra mejoras pendientes, reglas de negocio y casos borde detectados en [UserManagementUseCase.java](../../src/main/java/org/efrenjm/investingtracker/application/port/in/UserManagementUseCase.java) y [UserManagementService.java](../../src/main/java/org/efrenjm/investingtracker/application/service/UserManagementService.java) relacionados con interacciones sociales (amigos) y membresías compartidas en organizaciones.

## 1. Gestión de Amigos (`friends`)

- **Validación de estado activo al agregar amigos**:
  - Actualmente `addFriend(userId, friendId)` solo verifica que el documento exista en MongoDB, permitiendo agregar cuentas con `active == false` (registros aún no verificados por OTP).
  - **Pendiente**: Restringir `addFriend` únicamente a usuarios activos y verificados (`friend.isActive()`), devolviendo `ResourceNotFoundException` o `DomainValidationException` en caso contrario.
- **Descubrimiento y privacidad de perfil público (`PublicProfile`)**:
  - Definir cómo un usuario busca o invita a otro amigo (por ejemplo, búsqueda exacta por `email` o enlace/código de invitación en lugar de conocer el `id` interno) y qué datos deben exponerse en `PublicProfile` (evitar filtrar correos de terceros sin consentimiento si la relación no es mutua).
- **Modelo de amistad (unidireccional vs. solicitud/aceptación)**:
  - Actualmente `friendIds` funciona como una lista unidireccional (similar a "contactos" o "seguidos"). Evaluar si se requiere flujo de solicitud pendiente (`PENDING` / `ACCEPTED`) y limpieza de referencias (`friendIds` de terceros) cuando un usuario elimina su cuenta (`deleteUser`).

## 2. Membresías y Propiedad en Organizaciones Compartidas (`organizations`)

- **Control de acceso en `joinOrganization`**:
  - Actualmente cualquier usuario autenticado que conozca un `organizationId` puede unirse directamente con rol `MEMBER` mediante `POST /user/organizations`.
  - **Pendiente**: Reemplazar la unión abierta por un flujo de invitación o autorización explícita emitida por un `OWNER` / administrador de la organización.
- **Protección de organizaciones sin `OWNER` (`quitOrganization` y `deleteUser`)**:
  - En `quitOrganization`: impedir que el único `OWNER` abandone una organización sin antes transferir la propiedad a otro miembro (o eliminar la organización si es el último miembro, protegiendo además su organización `"Personal"` base si aplica).
  - En `deleteUser`: definir la política cuando el usuario eliminado es el único `OWNER` de una organización que aún tiene otros miembros (transferencia automática de rol `OWNER` o bloqueo previo), así como la limpieza en cascada de transacciones (`TransactionRepositoryPort`) cuando una organización queda vacía y es eliminada.
