# AuditFlow Enterprise API

API REST para gestionar auditorías internas y de cumplimiento operativo: planificación, checklist de criterios, hallazgos con su solventación y revisión, escalamiento (manual y automático), comentarios y bitácora de trazabilidad.

## Stack tecnológico

| Área | Tecnología |
|---|---|
| Lenguaje y framework | Java 17, Spring Boot 3.4.5 |
| Persistencia | Spring Data JPA (Hibernate), PostgreSQL 16, migraciones con Flyway |
| Seguridad | Spring Security 6, JWT (jjwt 0.12.6), BCrypt |
| Mapeo y código repetitivo | MapStruct 1.6.3, Lombok |
| Validación y errores | Jakarta Validation (con validador propio), `ProblemDetail` |
| Documentación y monitoreo | springdoc OpenAPI 2.8.6 (Swagger UI), Spring Boot Actuator |
| Pruebas | JUnit 5, Mockito, Spring Security Test, H2 en memoria |
| Infraestructura local | Docker Compose |

## Arquitectura en capas

```mermaid
flowchart TD
    C[Cliente HTTP] --> F[JwtAuthenticationFilter]
    F --> CT["controller<br/>DTOs, @Valid, @PreAuthorize"]
    CT --> S["service<br/>reglas de negocio, @Transactional"]
    S --> M["mapper<br/>MapStruct: entidad a DTO"]
    S --> R["repository<br/>Spring Data JPA"]
    R --> DB[(PostgreSQL)]
    SCH[AuditEscalationScheduler] --> R
    S --> T[AuditTrailService]
    SCH --> T
    T --> R
```

Los controladores reciben y devuelven DTOs (`record`); las entidades JPA no salen de la capa de servicio. Las dependencias se inyectan por constructor.

```text
src/main/java/com/tecnologico/auditflow
├── config/        SecurityConfig, OpenApiConfig, JpaAuditingConfig
├── controller/    AuthController, AuditController, FindingController
├── dto/           request/ y response/
├── entity/        Audit, ChecklistItem, Finding, AuditTrail, User, enums/
├── exception/     GlobalExceptionHandler y excepciones de negocio
├── mapper/        AuditMapper, FindingMapper, ChecklistItemMapper
├── repository/    interfaces Spring Data, consultas JPQL y AuditSpecification
├── security/      JwtService, JwtAuthenticationFilter, manejadores 401/403
├── service/       AuditService, FindingService, AuditTrailService, AuditEscalationScheduler
└── validation/    @ValidAuditCode y AuditCodeValidator
src/main/resources/db/migration   V1 esquema, V2 datos semilla, V3 contraseñas semilla, V4 hallazgo y checklist
```

## Trazabilidad y componentes clave

| Componente | Responsabilidad |
|---|---|
| [`AuditTrailService`](src/main/java/com/tecnologico/auditflow/service/AuditTrailService.java) | Registra quién hizo qué y cuándo en `audit_trail`. Toma el usuario autenticado (`SYSTEM` si no hay sesión) y recorta el detalle a 500 caracteres. |
| [`AuditEscalationScheduler`](src/main/java/com/tecnologico/auditflow/service/AuditEscalationScheduler.java) | Tarea `@Scheduled` que escala las auditorías vencidas y las que tienen hallazgos `CRITICA` vencidos. Actor: `SYSTEM_SCHEDULER`. |
| [`SecurityConfig`](src/main/java/com/tecnologico/auditflow/config/SecurityConfig.java) | Cadena de filtros sin estado (`STATELESS`), rutas públicas, seguridad por método y respuestas 401/403 propias. |
| [`JwtService`](src/main/java/com/tecnologico/auditflow/security/JwtService.java) | Firma y valida los tokens (correo como `subject`, claim `role`, expiración configurable). |

La bitácora es de solo inserción a nivel de aplicación: la entidad `AuditTrail` es `@Immutable` y su repositorio solo expone guardar y consultar.

### Flujo de una petición autenticada

1. `JwtAuthenticationFilter` lee la cabecera `Authorization: Bearer <token>`.
2. `JwtService` comprueba la firma y la expiración.
3. `CustomUserDetailsService` vuelve a cargar el usuario desde la base de datos, así que un usuario desactivado queda fuera aunque su token siga vigente.
4. `@PreAuthorize` verifica el rol antes de ejecutar el método del controlador.

## Máquina de estados de auditorías

```mermaid
stateDiagram-v2
    [*] --> PLANEADA : crear
    PLANEADA --> EN_CURSO : start
    EN_CURSO --> EN_REVISION : submit-review
    EN_REVISION --> CERRADA : close (sin hallazgos pendientes)
    PLANEADA --> ESCALADA : escalate / automático
    EN_CURSO --> ESCALADA : escalate / automático
    EN_REVISION --> ESCALADA : escalate / automático
    ESCALADA --> EN_CURSO : resolve-escalation
    CERRADA --> [*]
```

Reglas principales:

- Solo se cierra desde `EN_REVISION` y con todos los hallazgos en `SOLVENTADO`.
- El checklist se evalúa en `EN_CURSO` o `EN_REVISION`.
- En `ESCALADA` se bloquean el checklist, el registro de hallazgos nuevos y el cierre. La solventación de hallazgos existentes sigue permitida.
- En `CERRADA` no se permite ninguna modificación ni comentario. Una auditoría `ESCALADA` sí admite comentarios.
- Resolver un escalamiento exige nueva fecha compromiso y nota; además reprograma los hallazgos vencidos sin solventar a esa fecha y lo registra en la bitácora.

## Máquina de estados de hallazgos

```mermaid
stateDiagram-v2
    [*] --> ABIERTO : registrar
    ABIERTO --> EN_SOLVENTACION : start-remediation
    RECHAZADO --> EN_SOLVENTACION : start-remediation
    ABIERTO --> EN_REVISION : remediate
    EN_SOLVENTACION --> EN_REVISION : remediate
    RECHAZADO --> EN_REVISION : remediate
    EN_REVISION --> SOLVENTADO : approve
    EN_REVISION --> RECHAZADO : reject (con motivo)
    SOLVENTADO --> [*]
```

Los hallazgos se registran solo con la auditoría en `EN_CURSO` o `EN_REVISION`. `remediate` requiere evidencia de solventación. Criticidad: `BAJA`, `MEDIA`, `ALTA`, `CRITICA`.

Un hallazgo puede ligarse, de forma opcional, a un criterio del checklist de su misma auditoría (`checklistItemId`). Un criterio de otra auditoría responde 422 y uno inexistente, 404.

## Control de acceso por roles

| Acción | `ROLE_ADMIN` | `ROLE_LEAD_AUDITOR` | `ROLE_JUNIOR_AUDITOR` | `ROLE_AUDITED_AREA` |
|---|:-:|:-:|:-:|:-:|
| Consultar auditorías, métricas, hallazgos e historial | ✅ | ✅ | ✅ | ✅ |
| Comentar en la bitácora | ✅ | ✅ | ✅ | ✅ |
| Crear auditoría | ✅ | ✅ | ❌ | ❌ |
| Iniciar, enviar a revisión y cerrar | ✅ | ✅ | ❌ | ❌ |
| Escalar y resolver escalamiento | ✅ | ✅ | ❌ | ❌ |
| Evaluar checklist | ✅ | ✅ | ✅ | ❌ |
| Registrar hallazgo | ✅ | ✅ | ✅ | ❌ |
| Iniciar solventación y enviar evidencia | ✅ | ❌ | ❌ | ✅ |
| Aprobar o rechazar hallazgo | ✅ | ✅ | ❌ | ❌ |

## Endpoints principales

Base local: `http://localhost:8080`

### Autenticación

| Método | Ruta | Descripción | Éxito |
|---|---|---|---|
| POST | `/api/v1/auth/login` | Devuelve el token JWT (pública) | 200 |
| GET | `/api/v1/auth/me` | Correo y rol del usuario autenticado | 200 |

### Auditorías

| Método | Ruta | Descripción | Éxito |
|---|---|---|---|
| POST | `/api/v1/audits` | Crear auditoría con checklist inicial | 201 |
| GET | `/api/v1/audits` | Listado paginado con filtros (ver abajo) | 200 |
| GET | `/api/v1/audits/metrics` | Resumen de auditorías no cerradas con hallazgos abiertos y críticos | 200 |
| GET | `/api/v1/audits/{id}` | Detalle | 200 |
| GET | `/api/v1/audits/{id}/history` | Bitácora de la auditoría | 200 |
| POST | `/api/v1/audits/{id}/comments` | Comentario manual (`COMMENT_ADDED`, máximo 500 caracteres) | 201 |
| PATCH | `/api/v1/audits/{id}/start` | Iniciar | 200 |
| PATCH | `/api/v1/audits/{id}/submit-review` | Enviar a revisión | 200 |
| PATCH | `/api/v1/audits/{auditId}/checklist/{itemId}` | Evaluar un criterio | 200 |
| PATCH | `/api/v1/audits/{id}/escalate` | Escalar manualmente | 200 |
| PATCH | `/api/v1/audits/{id}/resolve-escalation` | Resolver escalamiento | 200 |
| PATCH | `/api/v1/audits/{id}/close` | Cerrar | 200 |

#### Filtros del listado

Todos son opcionales y se combinan con AND.

| Parámetro | Coincidencia |
|---|---|
| `status` | Estado exacto |
| `projectCode` | Parte del código de la auditoría, sin distinguir mayúsculas |
| `area` | Parte del área auditada, sin distinguir mayúsculas |
| `page`, `size`, `sort` | Paginación (10 por página, más recientes primero) |

Ejemplo: `/api/v1/audits?status=EN_CURSO&projectCode=OPE&area=core`

### Hallazgos

| Método | Ruta | Descripción | Éxito |
|---|---|---|---|
| POST | `/api/v1/audits/{auditId}/findings` | Registrar hallazgo (`checklistItemId` opcional) | 201 |
| GET | `/api/v1/audits/{auditId}/findings` | Hallazgos de una auditoría | 200 |
| PATCH | `/api/v1/findings/{findingId}/start-remediation` | Iniciar solventación | 200 |
| PATCH | `/api/v1/findings/{findingId}/remediate` | Enviar evidencia | 200 |
| PATCH | `/api/v1/findings/{findingId}/approve` | Aprobar | 200 |
| PATCH | `/api/v1/findings/{findingId}/reject` | Rechazar | 200 |

### Documentación y monitoreo (públicas)

| Ruta | Contenido |
|---|---|
| `/swagger-ui/index.html` | Swagger UI. Pega el token en **Authorize** |
| `/v3/api-docs` | Especificación OpenAPI en JSON |
| `/actuator/health` | Estado de la aplicación |
| `/actuator/info` | Nombre, descripción y versión |

### Códigos de error

Los errores se devuelven como `ProblemDetail`.

| Código | Cuándo |
|---|---|
| 400 | Datos o parámetros inválidos (incluye el detalle por campo) |
| 401 | Sin token, token inválido, credenciales incorrectas o usuario inactivo |
| 403 | Rol sin permiso |
| 404 | Recurso inexistente |
| 409 | Código de auditoría duplicado o conflicto de integridad |
| 422 | Regla de negocio incumplida (por ejemplo, una transición no permitida) |

## Arranque local

**Requisitos:** JDK 17 y Docker Desktop. No hace falta instalar Maven (se usa el wrapper). Los comandos son para PowerShell; en Linux o macOS usa `./mvnw` y `cp`.

### 1. Configurar variables (opcional)

La aplicación arranca con valores de desarrollo por defecto. Para cambiarlos:

```powershell
Copy-Item .env.example .env
```

`.env` está ignorado por Git y lo leen tanto Spring como Docker Compose.

| Variable | Uso |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión a PostgreSQL |
| `JWT_SECRET` | Clave de firma de los tokens |
| `JWT_EXPIRATION_MS` | Vigencia del token (24 h por defecto) |
| `AUDITFLOW_ESCALATION_CRON` | Frecuencia del escalamiento (cada día a las 00:00 por defecto) |

El secreto de `.env.example` y los valores por defecto son públicos: úsalos solo en tu máquina.

### 2. Levantar PostgreSQL

```powershell
docker compose up -d
```

### 3. Ejecutar la API

```powershell
.\mvnw spring-boot:run
```

Flyway crea el esquema y carga los datos semilla en el primer arranque.

### 4. Usuarios semilla

| Correo | Rol |
|---|---|
| `admin@auditflow.com` | `ROLE_ADMIN` |
| `carlos.lead@auditflow.com` | `ROLE_LEAD_AUDITOR` |
| `junior@auditflow.com` | `ROLE_JUNIOR_AUDITOR` |
| `ti.area@auditflow.com` | `ROLE_AUDITED_AREA` |

Contraseña de los cuatro: `AuditFlow2026*` (solo para desarrollo local).

También se cargan dos auditorías de ejemplo, `OPE20` (`EN_CURSO`) y `QUIKEX` (`EN_REVISION`), cada una con un hallazgo. Sus fechas son fijas, de diciembre de 2026: una vez vencidas, la tarea programada las pasa a `ESCALADA`.

### 5. Probar el inicio de sesión

Abre `http://localhost:8080/swagger-ui/index.html`, ejecuta `POST /api/v1/auth/login` y pega el `token` recibido en **Authorize**. Desde PowerShell:

```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/auth/login -ContentType 'application/json' -Body '{"email":"carlos.lead@auditflow.com","password":"AuditFlow2026*"}'
```

```powershell
Invoke-RestMethod -Uri http://localhost:8080/api/v1/audits -Headers @{ Authorization = "Bearer $($login.token)" }
```

## Pruebas

```powershell
.\mvnw clean test
```

No requieren PostgreSQL ni Docker: el perfil `test` usa H2 en memoria con Flyway desactivado (por lo tanto, no validan las migraciones). Son 156 ejecuciones.

| Clase | Qué cubre | Ejecuciones |
|---|---|---|
| `AuditServiceTest` | Transiciones, cierre, escalamiento, comentarios y bloqueos | 23 |
| `FindingServiceTest` | Ciclo de vida de los hallazgos y vínculo con el checklist | 16 |
| `AuditEscalationSchedulerTest` | Escalamiento automático | 3 |
| `AuditTrailServiceTest` | Actor registrado y recorte del detalle | 2 |
| `AuditSpecificationTest` | Filtros dinámicos sobre H2 | 6 |
| `JpqlQueriesTest` | Consultas `@Query` sobre H2 | 3 |
| `AuditCommentFlowTest` | Comentario de extremo a extremo con JWT | 2 |
| `SecurityRbacTest` | Matriz de roles, 401/403 e inicio de sesión | 96 |
| `PublicRoutesTest` | Rutas públicas | 4 |
| `AuditflowEnterpriseApiApplicationTests` | Arranque del contexto | 1 |

## Mapa de la bitácora teórico-práctica

Dónde mirar en el código para cada tema de la defensa.

| # | Tema | Dónde está |
|:-:|---|---|
| 1 | IoC e inyección por constructor | `AuditService`, `FindingService` (`@RequiredArgsConstructor`), constructor de `JwtService` |
| 2 | `@OneToMany`, `@ManyToOne` y `mappedBy` | `Audit.checklistItems` y `Audit.findings`; lado dueño en `ChecklistItem.audit` y `Finding.audit` |
| 3 | `@Data` frente a carga `LAZY` | Paquete `entity`: `@Getter`/`@Setter` sin `@Data`, relaciones `LAZY` |
| 4 | Flyway frente a `ddl-auto` | `application.yaml` (`ddl-auto: validate`) y `db/migration` V1 a V4 |
| 5 | DTO frente a entidad | Paquetes `dto` y `controller` |
| 6 | Código generado por MapStruct | Paquete `mapper`; implementaciones en `target/generated-sources/annotations` tras compilar |
| 7 | `@RestControllerAdvice` ante `@Valid` | `GlobalExceptionHandler.handleMethodArgumentNotValid`; prueba `AuditCommentFlowTest.blankComment_isBadRequest` |
| 8 | Estados de entidad JPA y *dirty checking* | `AuditService.resolveEscalation` cambia la fecha de los hallazgos sin llamar a `save` |
| 9 | `@Transactional`: *rollback* y `readOnly = true` | Capa `service`; `BusinessRuleException` es `RuntimeException` y revierte la transacción |
| 10 | Problema N+1 | `@EntityGraph` en `AuditRepository` y `FindingRepository`, `JOIN FETCH` en `findOverdue`, `default_batch_fetch_size` |
| 11 | `List`, `Slice`, `Page` y `Specification` | `Page` con `AuditSpecification` en el listado; `List` en historial y hallazgos. `Slice` no se usa |
| 12 | Flujo de `JwtAuthenticationFilter` | `security/JwtAuthenticationFilter` |
| 13 | `STATELESS` y usuario desactivado | `SecurityConfig`, `CustomUserDetailsService`; prueba `SecurityRbacTest.tokenOfDeactivatedUser_isUnauthorized` |
| 14 | 401 frente a 403 | `RestAuthenticationEntryPoint` y `RestAccessDeniedHandler` |
| 15 | `@ExtendWith(MockitoExtension)` frente a `@SpringBootTest` | `AuditServiceTest` frente a `AuditCommentFlowTest`; además `@WebMvcTest` y `@DataJpaTest` |
| 16 | Patrón AAA, `assertThrows` y `verify` | `AuditServiceTest.createAudit_duplicateCode_throwsConflict` |

## Limitaciones conocidas

- El cierre de una auditoría no exige que todos los criterios del checklist estén evaluados. Un criterio sin evaluar se guarda como "no cumple".
