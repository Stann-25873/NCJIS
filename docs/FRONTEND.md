# NCJIS — Frontend

React 19 + TypeScript on Vite 8, Tailwind CSS 4, React Router 7. The application
lives in [`frontend/`](../frontend/) and runs on <http://localhost:5173>.

## How it reaches the backend

The frontend never hard-codes the backend's address. Every call goes to the
relative path `/api/…`, and the Vite dev server proxies that to the Spring Boot
application:

```
browser ──/api/reports──> vite:5173 ──proxy──> spring:8080
```

Two things follow. Moving the backend to another port is a one-line change in
`.env.local` rather than an edit across the service layer, and the browser only
ever makes same-origin requests, so CORS never comes into it during development.

```bash
# frontend/.env — the committed default
VITE_BACKEND_ORIGIN=http://localhost:8080

# frontend/.env.local — machine-local override (git-ignored)
VITE_BACKEND_ORIGIN=http://localhost:8081
```

## Layout

```
frontend/src/
├── components/
│   ├── ui/index.tsx        the design system: Button, Input, Select, Table,
│   │                       Modal, Card, Badge, Alert, Tabs, Pagination, …
│   ├── layout/             AppLayout, Sidebar, Topbar, NotificationBell,
│   │                       navigation.ts (the sidebar, declared once)
│   └── Charts.tsx          Recharts wrappers with a shared palette
├── context/AuthContext.tsx session state and role checks
├── hooks/useAsync.ts       load / loading / error, with stale-response guarding
├── i18n/                   translations.ts (fr + en), LanguageContext.tsx
├── pages/                  one folder per module
├── services/               api.ts (axios + interceptors) and one function per endpoint
├── types/index.ts          the API contract, as TypeScript
└── utils/                  constants.ts (tones, palette), helpers.ts (dates, CSV)
```

## Routing

`App.tsx` holds the whole route table. Three nested guards:

| Wrapper | Purpose |
|---|---|
| `RequireAuth` | everything behind the login |
| `AppLayout` | sidebar + top bar + `<Outlet/>` |
| `RequireRole` | narrows a section to particular roles |

```
/login, /register          public
/                          dashboard (varies by role)
/reports                   list · /reports/new · /reports/:id
/investigations            list · /investigations/:id  (police, investigator, magistrates)
/cases                     list · /cases/:id           (judge, prosecutor, admin)
/prisoners                 list · /prisoners/new · /prisoners/:id  (prison roles, admin)
/notifications             the caller's own inbox
/users, /audit-logs        SUPER_ADMIN only
/profile                   everyone
```

### Access control is three layers, and only one of them is security

1. **The sidebar** hides links a role cannot use — an interface that offers
   nothing it will then refuse.
2. **`RequireRole`** catches a typed URL and shows a refusal instead of the page.
3. **The backend** enforces the real rule on every request.

The first two are courtesy. A user who defeats both still gets a 403 from the API,
because that is the layer that actually protects the data. See
[SECURITY.md](SECURITY.md).

## State

No Redux, no React Query. Two contexts and one hook cover what this application
needs:

* **`AuthContext`** — the session. Holds the user, exposes `login`, `logout`,
  `hasRole`, and persists to `localStorage` so a refresh does not sign you out.
  On mount it re-validates the stored token against `/api/auth/me` rather than
  trusting it, because a token can expire while the tab is closed.
* **`LanguageContext`** — the chosen language, `t()` for copy and `label()` for
  enum values.
* **`useAsync`** — the load/loading/error triple that nearly every page needs. It
  discards the result of a superseded request: filters and pagination fire on
  every keystroke, and without that an earlier, slower response can land after a
  later one and repaint the table with stale rows.

`zustand` is installed and unused — a deliberate placeholder for phase 3 rather
than a dependency introduced for its own sake.

## Session storage

The token lives in `localStorage`. That is a real trade: it survives a page reload,
which is what makes the application usable, but it is readable by any script that
runs on the page. Acceptable for a local development build; a production
deployment should move to an httpOnly cookie.

An axios response interceptor watches for a 401 on anything other than the login
call and dispatches a `ncjis:unauthorized` event. `AuthContext` listens and tears
the session down. The event exists because the interceptor is plain TypeScript and
cannot reach React state directly.

## Bilingual interface

Every user-facing string is a key in `i18n/translations.ts`. The French dictionary
is typed as `Record<TranslationKey, string>` against the English one, so a missing
translation is a **compile error**, not something a user discovers.

```tsx
const { t, label } = useI18n();

t('reports.new')                       // "Déposer un signalement" / "File a report"
t('reports.created.success', 'RPT-1')  // "{0}" is substituted
label('reportStatus', 'SUBMITTED')     // "Déposé" / "Submitted"
```

Domain enums stay English on the wire — they are the data contract — and are
translated only for display. The language switch is in the top bar; the choice is
stored and also sent as `Accept-Language` on every request, so the backend's own
error messages come back in the same language.

## Design system

`components/ui/index.tsx` holds every shared primitive. The palette is deliberately
sober: this is a record-keeping tool for public institutions, so colour carries
meaning rather than decoration. Status tones are declared once in
`utils/constants.ts`, which is why an `IN_INVESTIGATION` badge looks the same on a
dashboard, a list and a detail page.

## Responsive behaviour

Three breakpoints, Tailwind defaults:

| | Behaviour |
|---|---|
| `< 640px` | sidebar becomes a drawer; forms stack; tables drop their `hideOnMobile` columns and scroll inside their own container |
| `640–1024px` | two-column forms, sidebar still a drawer |
| `> 1024px` | permanent sidebar rail, multi-column dashboards |

Tables never push the page sideways: wide content scrolls inside `.scroll-x`.

## Loading, empty and error states

Every list goes through the same three states, which is why they are properties of
the shared `Table` rather than re-implemented per page:

* **loading** — a spinner with a label, not a blank screen;
* **empty** — an `EmptyState` that says what would fill it, and offers the action
  that would ("You have not filed any report yet" + a *File a report* button);
* **error** — an `Alert` carrying the backend's own translated message, plus a
  *Retry* that re-runs exactly the failed request.

Buttons disable themselves while submitting, so a double click cannot file two
reports.

## Build

```bash
npm run dev         # dev server on 5173
npm run build       # type-check then production build
npm run preview     # serve the production build
npm run test        # vitest
npm run typecheck   # tsc -b
```

The production build splits into three chunks so the login screen — the first
thing anyone loads — does not carry the charting library:

```
index    162 kB │ gzip  35 kB   application code
vendor   342 kB │ gzip 108 kB   react, router, axios
charts   399 kB │ gzip 114 kB   recharts, loaded for dashboards
```

## Known limits

| Limit | Note |
|---|---|
| Token in `localStorage` | see above; move to an httpOnly cookie for production |
| Notifications are polled every 30 s | a WebSocket would be the answer at scale; polling is a fraction of the code and indistinguishable here |
| Evidence upload records a path, not a file | the backend has no upload endpoint yet |
| No dark mode | phase 3 |
| Tests run on the `threads` pool | vitest's default `forks` pool fails to start workers when the project path contains spaces, as this one does |
