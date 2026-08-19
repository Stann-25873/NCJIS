# NCJIS — Testing

93 automated tests: 54 on the backend, 39 on the frontend.

## Backend — 54 tests

```bash
cd backend
./mvnw test
```

They run against the PostgreSQL installed on the machine, in a database of their
own. **No Docker and no Testcontainers**: the suite uses `ncjis_test`, which it
wipes and re-migrates before every run.

`TestDatabaseConfig` refuses to clean any database whose JDBC URL does not contain
`ncjis_test`, and the bean is only active under the `test` profile — two guards, so
a misconfiguration cannot take the development data with it.

The demo seed (`V999`) is **not** applied to the test database. It sits on a
separate Flyway location that the test profile does not list, so every test builds
exactly the fixtures it needs and no assertion about counts or about "who can see
what" depends on rows the test never created.

| Suite | Tests | Covers |
|---|---:|---|
| `AuthControllerTest` | 11 | register, login, wrong credentials, missing / expired / forged token, change password, logout revocation |
| `RbacAccessControlTest` | 7 | the access matrix over real HTTP with real tokens |
| `LocalisationTest` | 8 | French/English parity, `Accept-Language`, translated 404s, MessageFormat apostrophe trap |
| `ReportServiceTest` | 7 | filing, citizen scoping, cross-citizen refusal, police visibility, status transitions |
| `InvestigationServiceTest` | 8 | opening, one-per-report, assignment eligibility, status changes, team-only reads, citizen notification |
| `JudicialCaseServiceTest` | 9 | transfer, evidence precondition, one-way door, magistrate scoping, verdicts |
| `AuditLogServiceTest` | 4 | what is recorded, before/after values, filtering, survival of a rollback |

Why a real PostgreSQL rather than H2: the schema depends on native enum types,
functional indexes, `gen_random_uuid()` and the Flyway migrations themselves. A
suite that passed against H2 would prove nothing about whether the application
starts.

### Running a subset

```bash
./mvnw test -Dtest=AuthControllerTest
./mvnw test -Dtest='*ServiceTest'
./mvnw test -Dtest=ReportServiceTest#citizenCreatesReport
```

## Frontend — 39 tests

```bash
cd frontend
npm run test            # vitest run
npm run test:watch
npm run test:coverage
```

Vitest + React Testing Library + jsdom. Components render through the same
providers as the real application, so a test exercises the paths a user hits rather
than an artificial bare-component variant.

| Suite | Tests | Covers |
|---|---:|---|
| `Login.test.tsx` | 7 | form rendering, client validation, submission, session storage, server error, demo accounts, French rendering |
| `AppLayout.test.tsx` | 8 | `RequireAuth` redirect and pass-through, stale-token teardown, `RequireRole`, sidebar contents per role |
| `Dashboard.test.tsx` | 6 | the right dashboard per role, counters, citizen report table, network failure |
| `ReportForm.test.tsx` | 6 | field presence, required fields, minimum lengths, future date, payload shape, server field errors |
| `InvestigationDetail.test.tsx` | 7 | tabs, adding a suspect as police, read-only for a judge, transfer visibility, locked after transfer, load failure |
| `translations.test.ts` | 5 | key parity, no empty strings, placeholder parity, every domain enum labelled |

### What the assertions are actually checking

Several tests assert a **negative**, which is the point:

```tsx
// A citizen's sidebar must not offer the police, judicial or admin modules.
expect(screen.queryByText('Investigations')).not.toBeInTheDocument();
expect(screen.queryByText('Audit logs')).not.toBeInTheDocument();

// The report form has no author field, so filing as someone else is not expressible.
expect(payload).not.toHaveProperty('citizenId');

// A judge may read a police file but is offered nothing that would change it.
expect(screen.queryByRole('button', { name: /record a suspect/i })).not.toBeInTheDocument();
```

The API is mocked at the service module, not at axios. Tests therefore exercise the
components, the contexts and the routing, while the real request shapes are covered
by the backend suite.

### The threads pool

`vite.config.ts` sets `pool: 'threads'`. Vitest's default `forks` pool fails to
hand off to its workers when the project path contains spaces — as
`Real Construction Projets` does — and the run dies with *Timeout waiting for
worker to respond*. Threads are unaffected.

`testTimeout` is raised to 20 s because these tests render whole pages through
providers under jsdom, and 5 s is not enough when several files run in parallel on a
cold cache.

## Type checking

```bash
cd frontend && npm run typecheck    # tsc -b, strict
```

Strict mode is on. The French dictionary is typed against the English one, so a
missing translation fails the type check rather than surfacing as a raw key on
screen.

## The end-to-end run

The automated suites do not cross the network. The full
citizen → police → judiciary → prison chain was exercised by hand against the
running stack through the Vite proxy; the steps and results are recorded in
[WORKFLOWS.md](WORKFLOWS.md).

To repeat it, start both services (see [LOCAL_SETUP.md](LOCAL_SETUP.md)) and drive
the interface, or the API through the proxy:

```bash
curl -X POST http://localhost:5173/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"citizen@ncjis.local","password":"Citizen@2024"}'
```

## Everything at once

```bash
cd backend  && ./mvnw clean test    # 54
cd frontend && npm run typecheck && npm run test    # 39
```
