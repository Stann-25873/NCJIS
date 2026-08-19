# NCJIS — Workflows

How a case travels through the system, who may do what at each step, and what the
software does on its own along the way.

## The chain

```
CITIZEN            POLICE                    JUDICIARY              PRISON
   │                  │                          │                     │
files a          opens an                  receives the           admits the
report ─────────▶ investigation ──────────▶ case ────────────────▶ prisoner
                      │                          │                     │
                 team, suspects,           hearings,              movements,
                 evidence,                 decision               release
                 interrogations
```

Each arrow is a one-way door enforced by the backend:

* one investigation per report (`uk_investigations_report`);
* one case per investigation (`uk_cases_investigation`);
* a transferred investigation can never be reopened by the police.

## 1. The citizen files a report

**Who** `CITIZEN` (an administrator may also file on the system's behalf).

1. Sign in, or *Create an account* — self-registration always produces a `CITIZEN`.
2. **File a report**: category, title (≥ 10 characters), description (≥ 30), place,
   and date of the incident, which cannot be in the future.
3. The report is saved as `SUBMITTED` with a reference like `RPT-2026-001000`.

The form has **no author field**. The filing citizen is taken from the token, which
is what makes filing in someone else's name impossible rather than merely
discouraged.

**Automatic**: every enabled police officer receives an `ALERT` notification; an
audit entry `REPORT_CREATED` is written.

**Afterwards** the citizen sees the report in *My reports* and can follow its
status. They may still correct it while it is `SUBMITTED` or `UNDER_REVIEW`; once
the police have acted, it is locked.

## 2. The police triage and investigate

**Who** `POLICE_OFFICER`, `SUPER_ADMIN`. Investigators join once assigned.

1. *Reports* lists the whole intake queue — the same page the citizen sees, but the
   backend returns every row rather than only their own.
2. Filter by status or category, or search by title, place or reference.
3. Open a report and either **Change status** (e.g. to `REJECTED`, with a note the
   citizen will read) or **Open an investigation**.

Opening an investigation moves the report to `IN_INVESTIGATION`, creates
`INV-2026-…`, and notifies the citizen — from their side this is the first sign
that anything is happening.

### Building the file

The investigation page has seven tabs:

| Tab | Contents |
|---|---|
| Overview | status, lead investigator, link back to the report |
| Team | who is assigned, and in what role |
| Suspects | name, age, national ID, whether in custody |
| Victims | name, age, contact |
| Witnesses | name, contact, statement |
| Evidence | label, type, description, storage path |
| Interrogations | suspect, interviewer, duration, notes |

**Assign** names the lead investigator. Only police officers and investigators are
eligible — the picker offers exactly those, and the backend re-checks, so a judge
cannot be assigned by a crafted request. Assigning an `OPEN` investigation moves it
to `IN_PROGRESS` and notifies the assignee.

An interrogation needs a suspect on file; the dialog says so rather than offering an
empty dropdown.

## 3. Transfer to the judiciary

**Who** `POLICE_OFFICER`, `SUPER_ADMIN`.

**Transfer to the judiciary** hands the file over and creates the case in one
transaction. The dialog warns that this cannot be undone, and lets the officer name
the judge and the prosecutor.

Refused, with a readable message, when:

* the investigation is not `IN_PROGRESS` or `PENDING_REVIEW`;
* it has already been transferred;
* **no evidence is on file** — a case cannot be built on nothing.

Afterwards the investigation is `TRANSFERRED` and every editing control disappears
from the page rather than failing on submit. A banner links to the new case.

## 4. The judiciary hears and decides

**Who** `JUDGE`, `PROSECUTOR`, `SUPER_ADMIN` — and only for the cases they are
attached to. A magistrate's *Cases* list contains their own docket; an
administrator sees all of it.

### Hearings

**Schedule a hearing** with a type (arraignment, preliminary, trial, sentencing,
appeal, motion), a date, and a courtroom. Scheduling the first hearing moves a
`FILED` case to `SCHEDULED`.

### Decisions

**Issue a decision** is reserved to judges. A prosecutor can read the case and its
decisions but gets a 403 on this endpoint, and the interface says so instead of
offering a button that would fail.

A custodial sentence must state its length in months — enforced in the form, in the
service, and by a CHECK constraint in the database.

Issuing a decision **closes the case**: `DISMISSED` for a dismissal, `DECIDED`
otherwise. Both magistrates are notified.

When the sentence is custodial, prison staff see a *Create the custody record*
button on the case, carrying the case forward.

## 5. Prison records custody

**Who** `PRISON_ADMIN` admits and releases; `PRISON_OFFICER` records movements;
both read the roll.

**Admit a prisoner** — reached from the decided case, the sentence length is read
off the decision and the end date pre-computed, so the officer confirms a date
rather than calculating one. Everything stays editable: the record must reflect
reality, not only what the arithmetic suggests.

Intake also writes the `ADMISSION` movement, so the history is complete from the
first row.

### Movements

Each movement type does something different to the record:

| Movement | Effect |
|---|---|
| `TRANSFER` | changes the facility (destination required), clears the cell |
| `PAROLE` | status → `ON_PAROLE` |
| `RETURN` | status → `INCARCERATED` |
| `RELEASE` | status → `RELEASED` |
| `ADMISSION`, `COURT_APPEARANCE`, `MEDICAL` | recorded, prisoner stays put |

**Release** is a separate action from a general edit, so it always leaves a movement
and an audit entry behind and can never be applied twice. A released or deceased
record accepts no further movement.

## 6. Oversight

**Notifications** — every user has an inbox, readable only by them. Not even an
administrator can clear someone else's. The bell polls every thirty seconds. Text is
rendered in the **reader's** language, so the same row reads differently for two
recipients — notifications are stored as a message key plus arguments precisely so
this is possible.

**Audit logs** — `SUPER_ADMIN` only, read-only. Every state change is recorded with
the actor, the entity, the client IP and, for transitions, the before and after
value. Filter by action, entity, or date window, and export the current page to CSV.
Action codes stay English in both languages: they are a data contract for operators,
not interface copy.

**Dashboards** — one per role family, all fed by aggregate queries so they cost a
fixed handful of queries no matter how large the database grows.

## The end-to-end scenario, verified

This is the run used to accept phase 2. Every step was executed against the running
stack through the Vite proxy.

| # | Actor | Action | Result |
|---|---|---|---|
| 1 | citizen | registers | account created, role `CITIZEN` |
| 2 | citizen | files a report | `RPT-2026-001001` · `SUBMITTED` |
| 3 | police | searches the queue | 1 report found |
| 4 | police | opens an investigation | `INV-2026-001001` · `OPEN` |
| 5 | police | assigns an investigator | lead set · `IN_PROGRESS` |
| 6 | police | records suspect, victim, witness, evidence, interrogation | all `201` |
| 7 | investigator | opens their assigned file | visible, 1 suspect, 1 evidence |
| 8 | police | transfers to the judiciary | `CAS-2026-001001` · `FILED` |
| 9 | judge | schedules a hearing | `TRIAL` · `SCHEDULED` |
| 10 | judge | issues 18 months' imprisonment | case → `DECIDED` |
| 11 | prison | admits the prisoner | `PRS-2026-001001` · `INCARCERATED` |
| 12 | prison | records a transfer | facility → Prison de Buea |
| 13 | prison | releases | status → `RELEASED` |
| 14 | — | movement history | `RELEASE, TRANSFER, ADMISSION` |
| 15 | admin | audit trail | see below |
| 16 | admin | dashboard | counters updated |

The audit trail for that one case:

```
Report          REPORT_CREATED
Investigation   INVESTIGATION_CREATED, INVESTIGATION_ASSIGNED, SUSPECT_ADDED,
                EVIDENCE_ADDED, INTERROGATION_RECORDED, INVESTIGATION_TRANSFERRED
JudicialCase    CASE_OPENED, HEARING_SCHEDULED, DECISION_ISSUED
Prisoner        PRISONER_ADMITTED, PRISONER_MOVEMENT, PRISONER_RELEASED
```

And the access rules held throughout:

```
citizen → GET /api/audit-logs   403
citizen → GET /api/cases        403
citizen → PUT another user's notification/read   403
judge   → GET a case assigned to a different judge   403
```

## Statuses at a glance

**Report** `SUBMITTED → UNDER_REVIEW → ACCEPTED / REJECTED`, and
`→ IN_INVESTIGATION → CLOSED`. A report under investigation cannot be rejected.

**Investigation** `OPEN → IN_PROGRESS → PENDING_REVIEW → TRANSFERRED`, or
`→ SUSPENDED / CLOSED`. `TRANSFERRED` is terminal for the police.

**Case** `FILED → UNDER_REVIEW → SCHEDULED → IN_TRIAL → DECIDED`, or `DISMISSED`.
A closed case reopens only through `APPEALED`.

**Prisoner** `INCARCERATED ⇄ ON_PAROLE / TRANSFERRED → RELEASED`. `RELEASED` and
`DECEASED` are terminal.
