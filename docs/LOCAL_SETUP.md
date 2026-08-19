# NCJIS — Local setup

Three processes: PostgreSQL, the Spring Boot backend, and the Vite dev server.
**No Docker** — everything runs against services installed directly on the machine.

## Prerequisites

| Tool | Version used | Check |
|---|---|---|
| Java | 21 (JDK 21.0.11) | `java -version` |
| Maven | 3.9+ (or the bundled wrapper) | `mvn -version` |
| PostgreSQL | 17 | `psql --version` |
| Node.js | 22+ (24.14 used) | `node --version` |

## 1. Create the databases

Two databases: one for development, one the test suite is free to wipe.

```bash
export PGPASSWORD=12345
psql -U postgres -h localhost -c "CREATE DATABASE ncjis;"
psql -U postgres -h localhost -c "CREATE DATABASE ncjis_test;"
```

On Windows PowerShell:

```powershell
$env:PGPASSWORD = "12345"
psql -U postgres -h localhost -c "CREATE DATABASE ncjis;"
psql -U postgres -h localhost -c "CREATE DATABASE ncjis_test;"
```

Credentials are `postgres` / `12345`, as configured in
`backend/src/main/resources/application.properties`. Change both if your local
server differs.

Nothing else is needed: Flyway creates every table, type, index and the demo data
on first start.

## 2. Run the backend

```bash
cd backend
./mvnw spring-boot:run
```

The first run downloads dependencies and takes a few minutes; afterwards startup is
around 20 seconds. You should see:

```
Successfully applied 10 migrations to schema "public", now at version v999
Started NcjisApplication in 22.812 seconds
```

The API is then on <http://localhost:8080>.

### Port 8080 may already be taken

On this machine Apache (XAMPP) listens on 8080. Either stop it, or start the
backend elsewhere:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

To find what holds the port on Windows:

```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen |
  ForEach-Object { Get-Process -Id $_.OwningProcess }
```

### The `local` profile

`application-local.properties` adds SQL and security logging:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

## 3. Check it is alive

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

Swagger UI: <http://localhost:8080/swagger-ui.html>
OpenAPI document: <http://localhost:8080/v3/api-docs>

## 4. Log in

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@ncjis.local","password":"Admin@2024"}'
```

All demo accounts:

| Email | Password | Role |
|---|---|---|
| `admin@ncjis.local` | `Admin@2024` | SUPER_ADMIN |
| `citizen@ncjis.local` | `Citizen@2024` | CITIZEN |
| `citizen2@ncjis.local` | `Citizen@2024` | CITIZEN |
| `police@ncjis.local` | `Police@2024` | POLICE_OFFICER |
| `police2@ncjis.local` | `Police@2024` | POLICE_OFFICER |
| `investigator@ncjis.local` | `Investigator@2024` | INVESTIGATOR |
| `investigator2@ncjis.local` | `Investigator@2024` | INVESTIGATOR |
| `judge@ncjis.local` | `Judge@2024` | JUDGE |
| `judge2@ncjis.local` | `Judge@2024` | JUDGE |
| `prosecutor@ncjis.local` | `Prosecutor@2024` | PROSECUTOR |
| `prosecutor2@ncjis.local` | `Prosecutor@2024` | PROSECUTOR |
| `prison@ncjis.local` | `Prison@2024` | PRISON_ADMIN |
| `prison2@ncjis.local` | `Prison@2024` | PRISON_ADMIN |
| `prisonofficer@ncjis.local` | `Prison@2024` | PRISON_OFFICER |

These are demonstration credentials. They must never reach a production database.

## 5. Run the frontend

In a second terminal:

```bash
cd frontend
npm install      # first time only
npm run dev
```

Then open <http://localhost:5173>.

The dev server proxies `/api` to the backend, so the browser only ever makes
same-origin requests. The target comes from `VITE_BACKEND_ORIGIN`:

```bash
# frontend/.env — committed default
VITE_BACKEND_ORIGIN=http://localhost:8080

# frontend/.env.local — machine-local override, git-ignored
VITE_BACKEND_ORIGIN=http://localhost:8081
```

> **This machine ships with `.env.local` pointing at 8081**, because Apache (XAMPP)
> holds port 8080. Delete that file once 8080 is free, or keep it and start the
> backend with `--server.port=8081`.

## 6. Run the tests

```bash
cd backend  && ./mvnw test     # 54 tests
cd frontend && npm run test    # 39 tests
```

The backend suite runs against `ncjis_test`, which it **wipes and re-migrates on
every run** — `TestDatabaseConfig` refuses to clean any database whose URL is not
`ncjis_test`, so the development data is safe. The demo seed is not applied to the
test database: each test builds the fixtures it needs. See
[TESTING.md](TESTING.md).

## Resetting the development database

```bash
export PGPASSWORD=12345
psql -U postgres -h localhost -c "DROP DATABASE IF EXISTS ncjis WITH (FORCE);"
psql -U postgres -h localhost -c "CREATE DATABASE ncjis;"
cd backend && ./mvnw spring-boot:run
```

`WITH (FORCE)` matters: PostgreSQL refuses to drop a database that still has a
connection, and a running backend holds a pool open.

## Choosing a language

The API answers in French or English depending on `Accept-Language`:

```bash
curl http://localhost:8080/api/auth/me -H 'Accept-Language: fr'
# {"status":401,"message":"Une authentification est requise pour accéder à cette ressource",...}

curl http://localhost:8080/api/auth/me -H 'Accept-Language: en'
# {"status":401,"message":"Authentication is required to access this resource",...}
```

Anything other than `fr` falls back to English.

## Troubleshooting

| Symptom | Cause |
|---|---|
| `Port 8080 was already in use` | another server (Apache/XAMPP) holds it — see above |
| `Connection to localhost:5432 refused` | PostgreSQL is not running |
| `password authentication failed for user "postgres"` | credentials differ from `application.properties` |
| `Schema-validation: missing column …` | a migration was edited after being applied; drop and recreate the database |
| `database "ncjis" is being accessed by other users` | stop the backend, or drop `WITH (FORCE)` |
| `Validation failed for query …` at startup | a repository method no longer matches the schema |
| Frontend shows *Cannot reach the server* | the backend is not running, or `VITE_BACKEND_ORIGIN` points at the wrong port |
| `Port 5173 is already in use` | another Vite server is running; stop it, the port is pinned on purpose |
| Vitest: *Timeout waiting for worker* | already handled — the config uses the `threads` pool because `forks` breaks on paths containing spaces |

## Project layout

```
NCJIS/
├── backend/                     Spring Boot application
│   ├── pom.xml
│   ├── mvnw, mvnw.cmd
│   └── src/{main,test}
├── frontend/                    React + TypeScript (Vite)
│   ├── package.json
│   ├── .env, .env.local
│   └── src/
├── database/migrations/         Flyway sources (V001–V009, V999 seed)
└── docs/                        this documentation
```

## The three terminals

```bash
# 1 — PostgreSQL: usually already running as a Windows service.
psql -U postgres -d ncjis -c "SELECT count(*) FROM users;"

# 2 — backend
cd backend && ./mvnw spring-boot:run
#   → http://localhost:8080  (or --server.port=8081)

# 3 — frontend
cd frontend && npm run dev
#   → http://localhost:5173
```

Then sign in at <http://localhost:5173> with any account from the table above. The
login screen lists them and fills the form when you pick one.
