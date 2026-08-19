# NCJIS — API reference

Base URL `http://localhost:8080` (see [LOCAL_SETUP.md](LOCAL_SETUP.md) if port 8080
is taken). 61 operations across 41 paths. A live, browsable version is at
`/swagger-ui.html`.

## Conventions

**Authentication.** Everything except `POST /api/auth/register`,
`POST /api/auth/login`, the OpenAPI documents and `/actuator/health` requires:

```
Authorization: Bearer <token>
```

**Language.** Every message the API produces is French or English, chosen from
`Accept-Language`; anything other than `fr` falls back to English.

**Pagination.** List endpoints accept `page`, `size` and `sort` and return:

```json
{
  "content": [ ... ],
  "page": 0, "size": 20,
  "totalElements": 5, "totalPages": 1,
  "first": true, "last": true
}
```

**Errors.** One envelope for every failure:

```json
{
  "timestamp": "2026-08-19T00:24:14.612Z",
  "status": 403,
  "error": "FORBIDDEN",
  "message": "You are not allowed to perform this action",
  "path": "/api/investigations"
}
```

Validation failures add a `details` array:

```json
{
  "status": 400, "error": "BAD_REQUEST",
  "message": "Request validation failed",
  "path": "/api/auth/register",
  "details": [
    { "field": "email",    "message": "This is not a valid email address" },
    { "field": "password", "message": "The password must be 8 to 72 characters long and contain a lower-case letter, an upper-case letter, a digit and a special character" }
  ]
}
```

| Status | When |
|---|---|
| 400 | validation failure or a violated business rule |
| 401 | missing, invalid, expired or revoked token; bad credentials |
| 403 | authenticated but not entitled |
| 404 | no such resource, or no such route |
| 405 | route exists, not for that verb |
| 409 | duplicate or conflicting data |
| 500 | unexpected; message is generic, cause is logged |

---

## Authentication — `/api/auth`

| Method | Path | Access |
|---|---|---|
| POST | `/api/auth/register` | public |
| POST | `/api/auth/login` | public |
| GET | `/api/auth/me` | authenticated |
| POST | `/api/auth/logout` | authenticated |
| PUT | `/api/auth/change-password` | authenticated |

### `POST /api/auth/register`

Creates a `CITIZEN` account and returns a token. Staff accounts are created by an
administrator through `POST /api/users`.

```json
{
  "email": "ada@example.com",
  "password": "Str0ng!Pass",
  "firstName": "Ada",
  "lastName": "Lovelace",
  "phone": "+237600000099"
}
```

`201 Created`:

```json
{
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": {
    "id": "…", "email": "ada@example.com",
    "firstName": "Ada", "lastName": "Lovelace", "fullName": "Ada Lovelace",
    "enabled": true, "roles": ["CITIZEN"],
    "createdAt": "…", "updatedAt": "…"
  }
}
```

`409` if the email is taken. `400` if the password fails the complexity rule.

### `POST /api/auth/login`

```json
{ "email": "admin@ncjis.local", "password": "Admin@2024" }
```

`200` with the same envelope as register. `401` on bad credentials — deliberately
without saying which half was wrong.

### `POST /api/auth/logout`

Revokes the presented token until its own expiry. `200 {"message":"Logged out"}`.

### `PUT /api/auth/change-password`

```json
{ "currentPassword": "Admin@2024", "newPassword": "N3w!Password" }
```

`401` if the current password is wrong, `400` if the new one is identical.

---

## Users — `/api/users`

| Method | Path | Access |
|---|---|---|
| GET | `/api/users` | SUPER_ADMIN |
| POST | `/api/users` | SUPER_ADMIN |
| GET | `/api/users/by-role?role=JUDGE` | any staff role — populates assignment pickers |
| GET | `/api/users/{id}` | SUPER_ADMIN, or the user themselves |
| PUT | `/api/users/{id}` | SUPER_ADMIN, or the user themselves |
| PUT | `/api/users/{id}/roles` | SUPER_ADMIN |
| DELETE | `/api/users/{id}` | SUPER_ADMIN — deactivates, does not delete |

`GET /api/users` accepts `?search=` across email, first and last name.

### `POST /api/users`

```json
{
  "email": "new.officer@ncjis.local",
  "password": "Str0ng!Pass",
  "firstName": "Alice", "lastName": "Nkeng",
  "badgeNumber": "POL-110",
  "roles": ["POLICE_OFFICER"]
}
```

Roles are changed only through `PUT /api/users/{id}/roles`, so a privilege
escalation cannot ride along with a profile edit. An administrator cannot remove
their own `SUPER_ADMIN` role (`400`), nor deactivate their own account.

---

## Reports — `/api/reports`

| Method | Path | Access |
|---|---|---|
| POST | `/api/reports` | CITIZEN, SUPER_ADMIN |
| GET | `/api/reports` | any authenticated — citizens see only their own |
| GET | `/api/reports/search` | as above |
| GET | `/api/reports/{id}` | as above |
| PUT | `/api/reports/{id}` | the author, while still `SUBMITTED`/`UNDER_REVIEW` |
| PUT | `/api/reports/{id}/status` | POLICE_OFFICER, INVESTIGATOR, SUPER_ADMIN |

### `POST /api/reports`

```json
{
  "category": "THEFT",
  "title": "Motorcycle stolen outside the market",
  "description": "Parked in front of the central market; gone twenty minutes later.",
  "location": "Central Market, Douala",
  "dateIncident": "2026-08-01T14:05:00Z"
}
```

There is **no** `citizenId` field: the author is the authenticated caller, which is
what makes filing in someone else's name impossible.

`201`:

```json
{
  "id": "…", "reference": "RPT-2026-001000",
  "citizenId": "…", "citizenName": "Jean Mbarga",
  "category": "THEFT", "status": "SUBMITTED",
  "investigationId": null,
  "createdAt": "…", "updatedAt": "…"
}
```

### `GET /api/reports/search`

| Parameter | Notes |
|---|---|
| `q` | free text over title, description, location, reference |
| `status` | one of `report_status` |
| `category` | one of `report_category` |

All optional and combinable. A citizen's search is silently confined to their own
submissions.

```
GET /api/reports/search?q=motorcycle&status=IN_INVESTIGATION
```

### `PUT /api/reports/{id}/status`

```json
{ "status": "UNDER_REVIEW", "reviewNote": "Assigned to triage" }
```

Records the reviewer and notifies the citizen. Refuses a no-op transition, and
refuses to reject a report already under investigation.

---

## Investigations — `/api/investigations`

| Method | Path | Access |
|---|---|---|
| POST | `/api/investigations` | POLICE_OFFICER, SUPER_ADMIN |
| GET | `/api/investigations` | police, investigators, magistrates, admin |
| GET/PUT | `/api/investigations/{id}` | casework roles |
| PUT | `/api/investigations/{id}/assign` | POLICE_OFFICER, SUPER_ADMIN |
| GET/POST | `/api/investigations/{id}/participants` | GET casework, POST police/admin |
| GET/POST | `/api/investigations/{id}/suspects` | casework roles |
| GET/POST | `/api/investigations/{id}/victims` | casework roles |
| GET/POST | `/api/investigations/{id}/witnesses` | casework roles |
| GET/POST | `/api/investigations/{id}/evidence` | casework roles |
| GET/POST | `/api/investigations/{id}/interrogations` | casework roles |
| PUT | `/api/investigations/{id}/transfer` | POLICE_OFFICER, SUPER_ADMIN |

An investigator sees only investigations they lead or participate in. `GET` accepts
`?status=`.

### `POST /api/investigations`

```json
{
  "reportId": "22222222-0000-4000-a000-000000000004",
  "title": "School vandalism enquiry",
  "summary": "Weekend break-in, no property taken",
  "leadInvestigatorId": "11111111-0000-4000-a000-000000000006"
}
```

Moves the report to `IN_INVESTIGATION`. `409` if an investigation already exists on
that report; `400` if the report was rejected.

### `PUT /api/investigations/{id}/assign`

```json
{ "leadInvestigatorId": "11111111-0000-4000-a000-000000000006" }
```

Adds the assignee to the team, moves an `OPEN` investigation to `IN_PROGRESS`, and
notifies them. `400` if the user does not hold a field role or is deactivated.

### `POST /api/investigations/{id}/evidence`

```json
{
  "label": "Market CCTV footage",
  "description": "Camera 3, 14:05–14:40",
  "type": "VIDEO",
  "filePath": "/evidence/inv-000001/cctv-cam3.mp4"
}
```

File upload itself is out of scope for phase 1; `filePath` records where the
artefact lives.

### `PUT /api/investigations/{id}/transfer`

The one-way door between the police and judicial halves. Creates the case and
returns it.

```json
{
  "caseTitle": "Ministère public c. Ebode",
  "summary": "Ready for prosecution",
  "prosecutorId": "11111111-0000-4000-a000-00000000000a",
  "judgeId": "11111111-0000-4000-a000-000000000008"
}
```

`201` with a `JudicialCaseDTO`. Refused (`400`) when the investigation is not
`IN_PROGRESS`/`PENDING_REVIEW`, when it has already been transferred, or when no
evidence is on file.

---

## Judicial cases — `/api/cases`

| Method | Path | Access |
|---|---|---|
| GET/POST | `/api/cases` | JUDGE, PROSECUTOR, SUPER_ADMIN |
| GET/PUT | `/api/cases/{id}` | as above, and only if assigned |
| GET/POST | `/api/cases/{id}/decisions` | GET as above; POST **judge only** |
| GET/POST | `/api/cases/{id}/audiences` | as above |

A magistrate reads only cases where they are the judge or the prosecutor;
`SUPER_ADMIN` sees the whole docket. `GET` accepts `?status=`.

### `POST /api/cases/{id}/audiences`

```json
{ "type": "TRIAL", "scheduledAt": "2026-10-01T09:00:00Z", "courtroom": "Salle 3" }
```

Moves a `FILED`/`UNDER_REVIEW` case to `SCHEDULED`.

### `POST /api/cases/{id}/decisions`

```json
{
  "sentenceType": "IMPRISONMENT",
  "sentenceLengthMonths": 12,
  "fineAmount": 150000.00,
  "notes": "Guilty on all counts."
}
```

Closes the case — `DISMISSED` for a dismissal, `DECIDED` otherwise. A custodial
sentence must state its length (`400`). A prosecutor may read the case but gets
`403` here.

---

## Prisoners — `/api/prisoners`

| Method | Path | Access |
|---|---|---|
| POST | `/api/prisoners` | PRISON_ADMIN, SUPER_ADMIN |
| GET | `/api/prisoners` | prison roles + admin |
| GET | `/api/prisoners/{id}` | prison roles + admin |
| PUT | `/api/prisoners/{id}` | PRISON_ADMIN, SUPER_ADMIN |
| GET/POST | `/api/prisoners/{id}/movements` | prison roles + admin |
| PUT | `/api/prisoners/{id}/release` | PRISON_ADMIN, SUPER_ADMIN |

`GET` accepts `?status=`, `?facility=` and `?q=` (name or reference).

### `POST /api/prisoners`

```json
{
  "caseId": "aaaaaaaa-0000-4000-a000-000000000001",
  "firstName": "Alain", "lastName": "Kemajou",
  "dateOfBirth": "1996-03-14",
  "sentenceStart": "2026-08-18", "sentenceEnd": "2028-02-18",
  "facility": "Prison Centrale de New-Bell", "cell": "B-14"
}
```

Intake also writes the `ADMISSION` movement, so the custody history is complete
from the first row.

### `POST /api/prisoners/{id}/movements`

```json
{ "movementType": "TRANSFER", "toFacility": "Prison de Buea", "notes": "Capacity" }
```

The movement updates the prisoner: `TRANSFER` changes the facility, `PAROLE` and
`RELEASE` change the status, `COURT_APPEARANCE` and `MEDICAL` are recorded without
moving them. A transfer must name its destination (`400`).

### `PUT /api/prisoners/{id}/release`

```json
{ "releasedAt": "2026-08-19T08:00:00Z", "notes": "End of sentence" }
```

Kept separate from the generic update so a release always leaves a movement and an
audit entry, and can never be applied twice (`400`).

---

## Notifications — `/api/notifications`

| Method | Path |
|---|---|
| GET | `/api/notifications` (`?unreadOnly=true`) |
| GET | `/api/notifications/unread-count` |
| PUT | `/api/notifications/{id}/read` |
| PUT | `/api/notifications/read-all` |

Strictly the caller's own inbox — an administrator cannot read or clear anyone
else's (`403`). Text is rendered in the reader's language, so the same row reads
differently for two recipients:

```
Accept-Language: en → "Your report RPT-2026-000001 is now IN_INVESTIGATION"
Accept-Language: fr → "Votre signalement RPT-2026-000001 est désormais au statut IN_INVESTIGATION"
```

---

## Audit logs — `/api/audit-logs`

`SUPER_ADMIN` only, read-only.

| Method | Path |
|---|---|
| GET | `/api/audit-logs` |
| GET | `/api/audit-logs/entity/{entityType}/{entityId}` |

Filters: `userId`, `action`, `entityType`, `from`, `to` (ISO-8601), all optional.

```json
{
  "id": 42,
  "userId": "…", "userEmail": "police@ncjis.local",
  "action": "REPORT_STATUS_CHANGED",
  "entityType": "Report", "entityId": "…",
  "description": "Report RPT-2026-000001 moved to IN_INVESTIGATION",
  "oldValue": "SUBMITTED", "newValue": "IN_INVESTIGATION",
  "ipAddress": "127.0.0.1",
  "occurredAt": "2026-08-19T00:24:14Z"
}
```

Action codes stay in English in both languages: they are a data contract for
operators, not interface copy.

---

## Dashboards — `/api/dashboard`

| Path | Access |
|---|---|
| `/api/dashboard/super-admin` | SUPER_ADMIN |
| `/api/dashboard/police` | POLICE_OFFICER, INVESTIGATOR, SUPER_ADMIN |
| `/api/dashboard/judicial` | JUDGE, PROSECUTOR, SUPER_ADMIN |
| `/api/dashboard/prison` | PRISON_ADMIN, PRISON_OFFICER, SUPER_ADMIN |

`counters` holds headline numbers, `breakdowns` the per-enum distributions. The
shape is intentionally open so a new statistic needs no new endpoint:

```json
{
  "scope": "SUPER_ADMIN",
  "generatedAt": "2026-08-19T00:24:53Z",
  "counters": { "users": 14, "reports": 5, "investigations": 4, "cases": 2, "prisoners": 2, "auditEventsLast7Days": 11 },
  "breakdowns": {
    "reportsByStatus": { "IN_INVESTIGATION": 4, "SUBMITTED": 1 },
    "casesByStatus":   { "SCHEDULED": 1, "DECIDED": 1 },
    "usersByRole":     { "SUPER_ADMIN": 1, "CITIZEN": 2, "…": 0 }
  }
}
```

---

## A full walkthrough

```bash
B=http://localhost:8080
tok() { curl -s -X POST $B/api/auth/login -H 'Content-Type: application/json' \
  -d "{\"email\":\"$1\",\"password\":\"$2\"}" | jq -r .token; }

CITIZEN=$(tok citizen@ncjis.local 'Citizen@2024')
POLICE=$(tok  police@ncjis.local  'Police@2024')
JUDGE=$(tok   judge@ncjis.local   'Judge@2024')

# 1. a citizen files a report
RID=$(curl -s -X POST $B/api/reports -H "Authorization: Bearer $CITIZEN" \
  -H 'Content-Type: application/json' -d '{
    "category":"THEFT","title":"Stolen laptop",
    "description":"Taken from a locked office.","location":"Akwa, Douala",
    "dateIncident":"2026-08-15T09:00:00Z"}' | jq -r .id)

# 2. the police open an investigation
IID=$(curl -s -X POST $B/api/investigations -H "Authorization: Bearer $POLICE" \
  -H 'Content-Type: application/json' \
  -d "{\"reportId\":\"$RID\",\"title\":\"Office theft\"}" | jq -r .id)

# 3. record evidence and move it forward
curl -s -X POST $B/api/investigations/$IID/evidence -H "Authorization: Bearer $POLICE" \
  -H 'Content-Type: application/json' \
  -d '{"label":"Door lock","type":"PHYSICAL","description":"Forced"}' > /dev/null
curl -s -X PUT $B/api/investigations/$IID -H "Authorization: Bearer $POLICE" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Office theft","status":"IN_PROGRESS"}' > /dev/null

# 4. transfer to the judiciary
CID=$(curl -s -X PUT $B/api/investigations/$IID/transfer -H "Authorization: Bearer $POLICE" \
  -H 'Content-Type: application/json' \
  -d '{"caseTitle":"Ministère public c. X",
       "judgeId":"11111111-0000-4000-a000-000000000008",
       "prosecutorId":"11111111-0000-4000-a000-00000000000a"}' | jq -r .id)

# 5. the judge rules
curl -s -X POST $B/api/cases/$CID/decisions -H "Authorization: Bearer $JUDGE" \
  -H 'Content-Type: application/json' \
  -d '{"sentenceType":"FINE","fineAmount":50000,"notes":"Guilty."}' | jq
```
