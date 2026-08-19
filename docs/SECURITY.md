# NCJIS — Security

## Passwords

BCrypt, cost factor 12 (`SecurityConfig.passwordEncoder`). Roughly 250 ms per hash
on current hardware — deliberately slow, so that a leaked table is expensive to
crack offline.

Registration and password changes enforce 8–72 characters with a lower-case letter,
an upper-case letter, a digit and a symbol. The upper bound is BCrypt's own limit:
bytes past 72 are silently ignored by the algorithm, so accepting a longer password
would promise strength the hash does not deliver.

`password_hash` is never mapped into any DTO — `UserDTO` has no such field, so it
cannot leak by accident.

## JWT

HS256, signed with `jwt.secret`. `JwtProvider` refuses to start if the key is
shorter than 32 bytes.

```json
{
  "sub":   "11111111-0000-4000-a000-000000000001",
  "email": "admin@ncjis.local",
  "roles": ["ROLE_SUPER_ADMIN"],
  "iss":   "ncjis",
  "iat":   1787091833,
  "exp":   1787178233
}
```

Lifetime is 24 h in development (`jwt.expiration=86400000`). Verification requires
a valid signature, an unexpired `exp`, **and** `iss = ncjis`.

`JwtAuthenticationFilter` reads `Authorization: Bearer <token>` on every request. A
valid token is turned straight into a `UserPrincipal` from its own claims, so an
authenticated request costs no database round-trip. An absent or invalid token is
not an error at the filter: the context simply stays empty and the authorization
rules decide, which is what keeps the public endpoints working.

### Logout

JWTs cannot be recalled, so a logout is only meaningful if the server remembers the
token it must refuse. `TokenBlacklist` holds revoked tokens until their own `exp`
passes, which bounds the map by the number of logouts within one token lifetime.

It lives in the JVM heap: it does not survive a restart and is not shared across
instances. That is acceptable for a single-node development deployment and should
move to Redis in phase 2, alongside refresh tokens.

## Account enumeration

A failed login always answers *Invalid email or password*, whether the address is
unknown or the password wrong. Distinguishing the two would let an attacker
enumerate accounts. The one deliberate exception is a deactivated account, which
says so — the user needs to know to contact an administrator, and they have already
proved they know the password.

## Roles

Eight roles, seeded in `V002` and mirrored by the `RoleCode` enum, which carries the
same identifiers so the enum and the table cannot drift.

| Role | Purpose |
|---|---|
| `SUPER_ADMIN` | unrestricted access, including the audit trail |
| `CITIZEN` | files reports, follows up on their own |
| `POLICE_OFFICER` | triages reports, opens and assigns investigations |
| `INVESTIGATOR` | conducts investigations, records evidence and interrogations |
| `JUDGE` | presides over cases, issues decisions |
| `PROSECUTOR` | reviews transferred investigations, prosecutes |
| `PRISON_ADMIN` | prisoner intake, release, facility management |
| `PRISON_OFFICER` | records movements and day-to-day custody |

Self-service registration always produces a `CITIZEN`. Staff accounts carry
authority over other people's records, so they are created deliberately by an
administrator through `POST /api/users`.

## Access matrix

`✓` = allowed; `✓*` = allowed but restricted to the caller's own rows.

| Endpoint | CITIZEN | POLICE | INVEST | JUDGE | PROS | PRISON_ADMIN | PRISON_OFF | ADMIN |
|---|:--:|:--:|:--:|:--:|:--:|:--:|:--:|:--:|
| `POST /api/reports` | ✓ | | | | | | | ✓ |
| `GET /api/reports` | ✓* | ✓ | ✓ | ✓ | ✓ | | | ✓ |
| `PUT /api/reports/{id}` | ✓* | | | | | | | ✓ |
| `PUT /api/reports/{id}/status` | | ✓ | ✓ | | | | | ✓ |
| `POST /api/investigations` | | ✓ | | | | | | ✓ |
| `GET /api/investigations` | | ✓ | ✓* | ✓ | ✓ | | | ✓ |
| `PUT /api/investigations/{id}/assign` | | ✓ | | | | | | ✓ |
| `POST /api/investigations/{id}/evidence` | | ✓ | ✓* | | | | | ✓ |
| `PUT /api/investigations/{id}/transfer` | | ✓ | | | | | | ✓ |
| `GET /api/cases` | | | | ✓* | ✓* | | | ✓ |
| `POST /api/cases/{id}/decisions` | | | | ✓* | | | | ✓ |
| `POST /api/cases/{id}/audiences` | | | | ✓* | ✓* | | | ✓ |
| `POST /api/prisoners` | | | | | | ✓ | | ✓ |
| `POST /api/prisoners/{id}/movements` | | | | | | ✓ | ✓ | ✓ |
| `PUT /api/prisoners/{id}/release` | | | | | | ✓ | | ✓ |
| `GET /api/notifications` | ✓* | ✓* | ✓* | ✓* | ✓* | ✓* | ✓* | ✓* |
| `GET /api/audit-logs` | | | | | | | | ✓ |
| `GET /api/users` | | | | | | | | ✓ |

### Two layers, two questions

Enforcement is split on purpose:

* `@PreAuthorize` on the controller answers **who may call this route**.
* The service answers **which rows they get**.

```java
@PostMapping
@PreAuthorize("hasAnyRole('POLICE_OFFICER','SUPER_ADMIN')")
public ResponseEntity<InvestigationDTO> create(...) { }
```

An annotation cannot express "your own reports only", and a service check alone
would leave the route open to roles with no business calling it. The `✓*` cells in
the matrix above are exactly the cases that need both.

The concrete scoping rules:

* **Reports** — a citizen reads and searches only what they filed, and may edit it
  only while it is still `SUBMITTED` or `UNDER_REVIEW`. The filing citizen is taken
  from the token; `CreateReportRequest` has no `citizenId` field at all, so filing
  in someone else's name is not expressible.
* **Investigations** — an investigator sees only files they lead or are a
  participant on. Writing is stricter than reading: a judge or prosecutor may
  consult a police file but must not alter it.
* **Assignment** — only `POLICE_OFFICER`, `INVESTIGATOR` and `SUPER_ADMIN` are
  eligible for an investigation team, validated against the role catalogue rather
  than trusting the submitted id. Deactivated users are refused.
* **Cases** — a magistrate reads only cases where they are the judge or the
  prosecutor. Only a judge may issue a decision, even though a prosecutor may read
  the same case.
* **Notifications** — read strictly by the addressee. Not even an administrator can
  clear someone else's inbox.
* **Audit trail** — `SUPER_ADMIN` only, and read-only: it is the record that makes
  every other role accountable. There is no write endpoint; entries are produced by
  the services themselves.

### Two guardrails against lockout and data loss

* An administrator cannot strip their own `SUPER_ADMIN` role — the one mistake the
  API could not undo, since nobody would be left able to grant it back.
* Users are **deactivated**, never deleted. They are referenced by reports,
  investigations and decisions whose integrity must survive, which is why several
  of those foreign keys are `ON DELETE RESTRICT`.

## Audit trail

Every state-changing action is recorded with the acting user, the entity, a
description, the client IP (honouring `X-Forwarded-For`), and — for transitions —
the old and new value:

```
REPORT_STATUS_CHANGED  Report  22222222-…  SUBMITTED → UNDER_REVIEW
```

Written in its own transaction, so an attempt that is ultimately rejected still
leaves a trace. Action codes stay in English: they are a data contract read by
operators, not user-interface copy.

## Transport and CORS

CORS is restricted to the origins in `ncjis.cors.allowed-origins`, which defaults to
the React dev server on `localhost:5173`. Credentials are allowed, so the origin
list must stay explicit — a wildcard is not permitted with credentials, and would
be wrong here regardless.

CSRF protection is disabled because the API is stateless and holds no cookie
session; authorization rides entirely on the bearer token.

The application speaks plain HTTP in development. **Deploying without TLS would put
every token on the wire in clear text**; a reverse proxy terminating HTTPS is a
prerequisite for anything beyond a developer machine.

## Development credentials

The accounts in `V999__init_seed_data.sql` are demonstration credentials with
published passwords. They exist to make the API testable out of the box and must
never be carried into a production database.

## Known limits of phase 1

| Limit | Consequence | Planned |
|---|---|---|
| Token revocation is in-memory | logout does not survive a restart, nor apply across instances | Redis, phase 2 |
| No refresh tokens | a 24 h token cannot be rotated | phase 2 |
| No rate limiting | login is open to brute force | phase 2 |
| `jwt.secret` is committed | fine for local development, unusable in production | environment variable |
| Evidence `file_path` is a string | no upload, no integrity check on the artefact | phase 2 |
