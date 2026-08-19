# NCJIS — Database

PostgreSQL 17. The schema is owned by Flyway; Hibernate runs with
`ddl-auto=validate` and never alters a table.

## Migration layout

Migration sources live in [`database/migrations/`](../database/migrations/) at the
repository root. The Maven build copies them onto the classpath at
`generate-resources` time, splitting them in two:

| Source file | Classpath location | Applied in |
|---|---|---|
| `V001`–`V009` | `classpath:db/migration` | every environment, tests included |
| `V999__init_seed_data.sql` | `classpath:db/seed` | development only |

The split is what lets the test profile apply the full schema while skipping the
demo data — the alternative, pinning Flyway to a version number, silently breaks
the moment a new schema migration is added.

| Migration | Contents |
|---|---|
| `V001__create_enum_types.sql` | 13 native PostgreSQL `ENUM` types |
| `V002__create_identity_tables.sql` | `users`, `roles`, `user_roles` + the 8-role catalogue |
| `V003__create_report_tables.sql` | `reports` |
| `V004__create_investigation_tables.sql` | `investigations`, `investigation_participants`, `suspects`, `victims`, `witnesses`, `evidence`, `interrogations` |
| `V005__create_judicial_tables.sql` | `judicial_cases`, `court_decisions`, `court_hearings` |
| `V006__create_prison_tables.sql` | `prisoners`, `prisoner_movements` |
| `V007__create_notification_and_audit_tables.sql` | `notifications`, `audit_logs` |
| `V008__create_reference_sequences.sql` | 4 sequences behind the public reference numbers |
| `V009__localise_notifications.sql` | `message_key` / `message_args` on `notifications` |
| `V999__init_seed_data.sql` | 14 accounts and a worked example of the full pipeline |

## Entity–relationship diagram

```mermaid
erDiagram
    users ||--o{ user_roles : "holds"
    roles ||--o{ user_roles : "granted as"

    users ||--o{ reports : "files"
    reports ||--o| investigations : "opens"

    users ||--o{ investigations : "leads"
    investigations ||--o{ investigation_participants : "staffed by"
    users ||--o{ investigation_participants : "works on"
    investigations ||--o{ suspects : "names"
    investigations ||--o{ victims : "records"
    investigations ||--o{ witnesses : "records"
    investigations ||--o{ evidence : "holds"
    investigations ||--o{ interrogations : "conducts"
    suspects ||--o{ interrogations : "questioned in"

    investigations ||--o| judicial_cases : "transferred to"
    users ||--o{ judicial_cases : "judges / prosecutes"
    judicial_cases ||--o{ court_hearings : "scheduled as"
    judicial_cases ||--o{ court_decisions : "resolved by"

    judicial_cases ||--o| prisoners : "results in"
    prisoners ||--o{ prisoner_movements : "tracked by"

    users ||--o{ notifications : "receives"
    users ||--o{ audit_logs : "acts in"
```

## The case chain

The whole domain is one chain, and each link is enforced by a unique constraint so
it can never fork:

```
report ──1:1──> investigation ──1:1──> judicial_case ──1:1──> prisoner
```

* `uk_investigations_report` — one investigation per report.
* `uk_cases_investigation` — one case per investigation.
* `prisoners.case_id` is unique in practice (checked in `PrisonerService`) and
  nullable, because a person can be held on remand before any case exists.

## Tables

### `users`

| Column | Type | Notes |
|---|---|---|
| `id` | `UUID` PK | `gen_random_uuid()` |
| `email` | `VARCHAR(180)` | `UNIQUE`, forced lower-case by `ck_users_email_shape` |
| `password_hash` | `VARCHAR(120)` | BCrypt, cost 12 |
| `first_name`, `last_name` | `VARCHAR(80)` | |
| `phone` | `VARCHAR(40)` | |
| `badge_number` | `VARCHAR(40)` | `UNIQUE`; `NULL` for citizens |
| `enabled` | `BOOLEAN` | accounts are deactivated, never deleted |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | |

### `roles` / `user_roles`

`roles` is reference data seeded by `V002`, not runtime data: the eight rows are
part of the schema contract and are mirrored by the `RoleCode` enum, which carries
the same identifiers so the two cannot drift.

`user_roles` cascades on user deletion and restricts on role deletion — losing a
person's role assignments with the person is fine; losing a role that other rows
still point at is not.

### `reports`

| Column | Type | Notes |
|---|---|---|
| `reference` | `VARCHAR(24)` | `UNIQUE`, e.g. `RPT-2026-000042` |
| `citizen_id` | `UUID` | → `users`, `ON DELETE RESTRICT` |
| `category` | `report_category` | |
| `status` | `report_status` | defaults to `SUBMITTED` |
| `date_incident` | `TIMESTAMPTZ` | `ck_reports_incident_past` |
| `reviewed_by_id` | `UUID` | → `users`, `ON DELETE SET NULL` |

### Investigation tables

`investigations` restricts deletion of its report and its opener. Everything
hanging off an investigation — participants, suspects, victims, witnesses,
evidence, interrogations — is `ON DELETE CASCADE`, because none of those rows mean
anything without the file they belong to.

### Judicial tables

`court_decisions` carries `ck_decisions_custodial_length`: an `IMPRISONMENT`
sentence must state `sentence_length_months`. The same rule is enforced in
`JudicialCaseService`, so a bad payload fails with a readable 400 rather than a
constraint violation.

`court_hearings` backs the `/api/cases/{id}/audiences` endpoints.

### Prison tables

`prisoners.case_id` is `ON DELETE SET NULL`: a case can be dismissed on appeal
without the custody record disappearing from history.
`ck_prisoners_sentence_window` keeps `sentence_end >= sentence_start`.

### `notifications`

Stores a message **key** plus JSON **arguments**, not a finished sentence — a
notification is written by one user and read by another, possibly in the other
language. `message` keeps the English rendering as a fallback and as something
readable in ad-hoc SQL. See [SECURITY.md](SECURITY.md) and
[ARCHITECTURE.md](ARCHITECTURE.md).

### `audit_logs`

Append-only. `id` is a `BIGSERIAL` rather than a UUID — a monotonic key suits a log
better than a random one. `user_id` is `ON DELETE SET NULL`: the trail outlives the
account it refers to.

## Enumerated types

Statuses are native PostgreSQL `ENUM`s, so the database itself rejects an illegal
value rather than trusting the application to check. The JPA side maps them with
`@JdbcTypeCode(SqlTypes.NAMED_ENUM)` and an explicit `columnDefinition`, which is
what makes Hibernate's schema validation and its JDBC binding agree with the type.

| Type | Values |
|---|---|
| `report_category` | THEFT, ASSAULT, HOMICIDE, FRAUD, CYBERCRIME, DRUG_OFFENSE, TRAFFIC_OFFENSE, VANDALISM, DOMESTIC_VIOLENCE, KIDNAPPING, CORRUPTION, OTHER |
| `report_status` | SUBMITTED, UNDER_REVIEW, ACCEPTED, REJECTED, IN_INVESTIGATION, CLOSED |
| `investigation_status` | OPEN, IN_PROGRESS, PENDING_REVIEW, SUSPENDED, TRANSFERRED, CLOSED |
| `participant_role` | LEAD_INVESTIGATOR, INVESTIGATOR, FORENSIC_ANALYST, SUPPORT_OFFICER, OBSERVER |
| `evidence_type` | PHYSICAL, DIGITAL, DOCUMENT, PHOTO, VIDEO, AUDIO, BIOLOGICAL, TESTIMONY, OTHER |
| `case_status` | FILED, UNDER_REVIEW, SCHEDULED, IN_TRIAL, DECIDED, APPEALED, DISMISSED, CLOSED |
| `sentence_type` | ACQUITTAL, DISMISSAL, FINE, PROBATION, COMMUNITY_SERVICE, SUSPENDED_SENTENCE, IMPRISONMENT, LIFE_IMPRISONMENT |
| `hearing_type` | ARRAIGNMENT, PRELIMINARY, TRIAL, SENTENCING, APPEAL, MOTION |
| `hearing_status` | SCHEDULED, HELD, ADJOURNED, CANCELLED |
| `prisoner_status` | INCARCERATED, ON_PAROLE, TRANSFERRED, RELEASED, DECEASED, ESCAPED |
| `movement_type` | ADMISSION, TRANSFER, COURT_APPEARANCE, MEDICAL, PAROLE, RELEASE, RETURN |
| `notification_type` | INFO, ASSIGNMENT, STATUS_CHANGE, DECISION, ALERT |

## Indexes

Beyond the primary and unique keys:

* every foreign key used for filtering (`reports.citizen_id`,
  `investigations.lead_investigator_id`, `judicial_cases.judge_id`, …);
* every enum column that a list endpoint filters on (`status`, `category`);
* `created_at DESC` / `filed_at DESC` / `occurred_at DESC`, matching the default
  sort of the list endpoints;
* functional indexes `lower(title)`, `lower(last_name)`, `lower(facility)` for the
  case-insensitive search endpoints;
* `idx_notifications_user_unread (user_id, is_read, created_at DESC)`, which is the
  inbox query exactly.

## Reference numbers

Public references come from the sequences in `V008`, formatted as
`PREFIX-YEAR-NNNNNN` (`RPT-`, `INV-`, `CAS-`, `PRS-`). A sequence is used rather
than `COUNT(*) + 1` because only a sequence stays unique under concurrency. The
sequences start at 1000, above the numbers the seed hard-codes.
