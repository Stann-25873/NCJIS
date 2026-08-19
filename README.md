# NCJIS — National Criminal Justice Information System

A case-management platform that follows a criminal matter end to end: a citizen's
report becomes a police investigation, the investigation is transferred to the
judiciary, the court rules, and a custodial sentence becomes a prison record — with
an audit trail over the whole chain.

The platform is bilingual: every message it produces, on both sides, exists in
**French and English** and is chosen per request.

## Stack

| | |
|---|---|
| Backend | Java 21, Spring Boot 3.5.6 |
| Database | PostgreSQL 17, schema owned by Flyway |
| Security | Spring Security, JWT (HS256), BCrypt cost 12 |
| Frontend | React 19, TypeScript, Vite 8, Tailwind CSS 4, React Router 7 |
| Charts | Recharts |
| Tests | JUnit 5 + MockMvc (54), Vitest + Testing Library (39) |

No Docker anywhere: everything runs against services installed on the machine.

## Quick start

```bash
# once
export PGPASSWORD=12345
psql -U postgres -h localhost -c "CREATE DATABASE ncjis;"
psql -U postgres -h localhost -c "CREATE DATABASE ncjis_test;"
cd frontend && npm install && cd ..
```

Then two terminals:

```bash
# terminal 1 — backend on :8080
cd backend && ./mvnw spring-boot:run

# terminal 2 — frontend on :5173
cd frontend && npm run dev
```

Flyway builds the entire schema and the demo data on first start. Open
<http://localhost:5173> and sign in — the login screen lists the demo accounts and
fills the form when you pick one.

> **Port 8080 may be taken.** XAMPP's Apache uses it by default. Either stop
> Apache, or run the backend with
> `-Dspring-boot.run.arguments=--server.port=8081` and point
> `frontend/.env.local` at 8081 (a file doing exactly that is already in place on
> this machine).

## Commands

| | Backend | Frontend |
|---|---|---|
| run | `./mvnw spring-boot:run` | `npm run dev` |
| test | `./mvnw test` | `npm run test` |
| build | `./mvnw package` | `npm run build` |
| types | — | `npm run typecheck` |

Swagger UI: <http://localhost:8080/swagger-ui.html>

## Documentation

| Document | Contents |
|---|---|
| [docs/LOCAL_SETUP.md](docs/LOCAL_SETUP.md) | prerequisites, the three processes, resetting, troubleshooting |
| [docs/WORKFLOWS.md](docs/WORKFLOWS.md) | how a case travels the system, step by step, with the verified end-to-end run |
| [docs/FRONTEND.md](docs/FRONTEND.md) | React structure, routing, state, the bilingual layer |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | backend layers, transactions, design decisions |
| [docs/DATABASE.md](docs/DATABASE.md) | schema, ERD, enums, indexes, migrations |
| [docs/API.md](docs/API.md) | all 61 endpoints with request and response examples |
| [docs/SECURITY.md](docs/SECURITY.md) | JWT, BCrypt, the RBAC matrix, known limits |
| [docs/TESTING.md](docs/TESTING.md) | what is tested and how to run it |

## Layout

```
NCJIS/
├── backend/              Spring Boot application
├── frontend/             React + TypeScript (Vite)
├── database/migrations/  Flyway sources (V001–V009 schema, V999 demo seed)
└── docs/                 documentation
```

## Roles

Eight, each with its own dashboard and its own slice of the system:

`SUPER_ADMIN` · `CITIZEN` · `POLICE_OFFICER` · `INVESTIGATOR` · `JUDGE` ·
`PROSECUTOR` · `PRISON_ADMIN` · `PRISON_OFFICER`

Access is enforced in three places — the sidebar hides what a role cannot use, the
router refuses a typed URL, and the backend rejects the request. Only the last one
is security; see [docs/SECURITY.md](docs/SECURITY.md).

## Demo accounts

Fourteen accounts cover all eight roles; the full list is in
[docs/LOCAL_SETUP.md](docs/LOCAL_SETUP.md). The main ones:

| Email | Password | Role |
|---|---|---|
| `admin@ncjis.local` | `Admin@2024` | SUPER_ADMIN |
| `citizen@ncjis.local` | `Citizen@2024` | CITIZEN |
| `police@ncjis.local` | `Police@2024` | POLICE_OFFICER |
| `investigator@ncjis.local` | `Investigator@2024` | INVESTIGATOR |
| `judge@ncjis.local` | `Judge@2024` | JUDGE |
| `prosecutor@ncjis.local` | `Prosecutor@2024` | PROSECUTOR |
| `prison@ncjis.local` | `Prison@2024` | PRISON_ADMIN |

These are demonstration credentials with published passwords. They must never reach
a production database.
