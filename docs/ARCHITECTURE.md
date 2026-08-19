# NCJIS — Backend architecture

Spring Boot 3.5.6 on Java 21, PostgreSQL 17, Flyway, Spring Security with JWT.
Phase 1 is backend only: there is no frontend, and the API is exercised with
Postman, `curl`, or the bundled Swagger UI.

## Layers

```
HTTP
 │
 ▼
api.controller ──── @PreAuthorize decides WHO may call the endpoint
 │        DTOs in, DTOs out; no entity ever crosses this line
 ▼
service ─────────── transactions, business rules, and WHICH ROWS the caller gets
 │
 ▼
repository ──────── Spring Data JPA + Specifications
 │
 ▼
PostgreSQL ──────── schema owned by Flyway, constraints enforced in the database
```

Two supporting packages cut across all of it:

* `security` — JWT issuing and verification, the request filter, the principal.
* `i18n` — message keys and their resolution into French or English.

## Package layout

```
com.ncjis
├── NcjisApplication.java
├── api.controller     8 REST controllers
├── config             SecurityConfig, LocaleConfig, ApplicationConfig
├── dto                request/response records, grouped per domain
├── entity             16 JPA entities + entity.enums
├── exception          ApiError, GlobalExceptionHandler, 5 domain exceptions
├── i18n               Messages, MessageKeys, MessageRef
├── mapper             6 MapStruct mappers
├── repository         15 repositories + repository.spec
├── security           JwtProvider, JwtAuthenticationFilter, UserPrincipal, …
└── service            10 services
```

## Where authorization lives

Access control is deliberately split across two layers, because they answer two
different questions:

* **Who may call this endpoint at all** — `@PreAuthorize` on the controller. Coarse,
  declarative, and visible next to the route.
* **Which rows that caller is entitled to** — the service. A citizen and a police
  officer may both call `GET /api/reports`; only the service can express that the
  citizen sees three rows and the officer sees five.

Neither layer is sufficient alone. An annotation cannot say "your own reports
only", and a service check alone would leave the route open to roles that have no
business touching it. See [SECURITY.md](SECURITY.md) for the matrix.

## Services

| Service | Responsibility |
|---|---|
| `AuthService` | register, login, logout, change password |
| `UserService` | user CRUD, role assignment, deactivation |
| `ReportService` | reports, status transitions, citizen scoping |
| `InvestigationService` | investigations and every sub-resource; transfer to the judiciary |
| `JudicialCaseService` | cases, hearings, decisions |
| `PrisonerService` | custody records, movements, release |
| `NotificationService` | per-user inbox, rendered in the reader's language |
| `AuditLogService` | append-only trail, written in its own transaction |
| `DashboardService` | aggregate statistics for the four dashboards |
| `ReferenceGenerator` | public reference numbers from database sequences |

### Two deliberate transaction choices

**The audit trail is written in `REQUIRES_NEW`.** Knowing that an action was
attempted and rejected is exactly what an audit trail is for, so the entry must
survive a rollback of the business transaction. For the same reason a failure to
write the trail is logged and swallowed: audit bookkeeping must never be able to
fail a legitimate request.

**`open-in-view` is off.** Lazy associations are therefore resolved inside the
service, where the transaction is, rather than accidentally during JSON
serialisation. Mapping to DTOs happens in the service for the same reason.

## Avoiding N+1 on list endpoints

`ReportDTO` carries the id of the investigation opened on it, and
`InvestigationDTO` the id of the case it became — neither of which the entity has a
back-reference to. Resolving those per row would fire one query per item in a page.
Both services instead batch the lookup:

```java
Map<UUID, UUID> caseIdByInvestigationId = judicialCaseRepository
        .findCaseIdsByInvestigationIds(investigationIds).stream()
        .collect(Collectors.toMap(row -> (UUID) row[0], row -> (UUID) row[1]));
```

One extra query per page, regardless of page size.

## Optional filters use Specifications, not JPQL

Search endpoints accept several independent, optional filters. The obvious JPQL
shape —

```sql
WHERE (:status IS NULL OR r.status = :status)
```

— does not work on PostgreSQL: a parameter that appears only in an `IS NULL` test
gives the planner nothing to infer a type from, and the statement is rejected with
*could not determine data type of parameter*. `repository.spec` builds the
predicate instead, so an absent filter contributes no SQL at all. That is both
correct and a better plan.

## DTOs and mapping

Entities never leave the service layer. Requests and responses are Java records,
grouped per domain (`ReportDtos`, `JudicialDtos`, …) so that related payloads stay
readable together. MapStruct generates the mappers at compile time; the derived
display fields (`citizenName`, `participantCount`) go through null-safe helpers in
`MapperSupport`, because most associations in this domain are optional.

Pagination is wrapped in `PageResponse` rather than returning Spring's `Page`,
whose serialised shape is an implementation detail rather than a promised contract.

## Errors

Every failure leaves through `GlobalExceptionHandler` as one `ApiError` envelope —
including failures raised inside the security filter chain, which
`RestAuthenticationEntryPoint` renders in the same shape. Clients therefore have
exactly one error format to parse.

Domain exceptions extend `LocalizedException` and carry a message *key*, not a
sentence; the key is resolved at the moment the response is written, when the
caller's language is known.

| Exception | Status |
|---|---|
| `ResourceNotFoundException` | 404 |
| `UnauthorizedException` | 401 |
| `ForbiddenException` / `AccessDeniedException` | 403 |
| `BusinessRuleException`, bean validation | 400 |
| `DuplicateResourceException`, constraint violation | 409 |
| anything else | 500, message replaced, cause logged |

## Bilingual by construction

The platform is French and English. No user-facing string is hard-coded in Java:

* `i18n/messages*.properties` — API error and notification text.
* `i18n/validation*.properties` — bean-validation messages, referenced from the
  DTOs as `{validation.email.invalid}`.

Language is negotiated per request from `Accept-Language`, with English as the
fallback — the API is stateless, so it cannot come from a session.

Notifications get special treatment. They are written by one user and read by
another, so storing a finished sentence would freeze them in the writer's language.
The row keeps the key and its arguments, and the sentence is produced when the
recipient reads it. `LocalisationTest` guards the contract, including that both
bundles define the same keys.

## Build

`maven-resources-plugin` copies `database/migrations/` onto the classpath at
`generate-resources`, splitting schema from seed so the test profile can apply one
without the other. Lombok and MapStruct run as annotation processors, ordered by
`lombok-mapstruct-binding`.

## Not in phase 1

Refresh tokens, real file upload for evidence, rate limiting, and a Redis-backed
token revocation list. `TokenBlacklist` is currently an in-memory map: it does not
survive a restart and is not shared across instances, which is acceptable for a
single-node development deployment and is the first thing to move in phase 2.
