import type {
  CaseStatus,
  InvestigationStatus,
  PrisonerStatus,
  ReportStatus,
  RoleCode,
} from '@/types';

/** Tailwind classes for a status badge, so a colour means the same thing everywhere. */
export type BadgeTone = 'neutral' | 'info' | 'progress' | 'success' | 'warning' | 'danger';

export const BADGE_TONES: Record<BadgeTone, string> = {
  neutral: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  info: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  progress: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20',
  success: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  warning: 'bg-amber-50 text-amber-800 ring-amber-600/20',
  danger: 'bg-rose-50 text-rose-700 ring-rose-600/20',
};

export const REPORT_STATUS_TONE: Record<ReportStatus, BadgeTone> = {
  SUBMITTED: 'info',
  UNDER_REVIEW: 'warning',
  ACCEPTED: 'progress',
  REJECTED: 'danger',
  IN_INVESTIGATION: 'progress',
  CLOSED: 'neutral',
};

export const INVESTIGATION_STATUS_TONE: Record<InvestigationStatus, BadgeTone> = {
  OPEN: 'info',
  IN_PROGRESS: 'progress',
  PENDING_REVIEW: 'warning',
  SUSPENDED: 'danger',
  TRANSFERRED: 'success',
  CLOSED: 'neutral',
};

export const CASE_STATUS_TONE: Record<CaseStatus, BadgeTone> = {
  FILED: 'info',
  UNDER_REVIEW: 'warning',
  SCHEDULED: 'progress',
  IN_TRIAL: 'progress',
  DECIDED: 'success',
  APPEALED: 'warning',
  DISMISSED: 'neutral',
  CLOSED: 'neutral',
};

export const PRISONER_STATUS_TONE: Record<PrisonerStatus, BadgeTone> = {
  INCARCERATED: 'progress',
  ON_PAROLE: 'warning',
  TRANSFERRED: 'info',
  RELEASED: 'success',
  DECEASED: 'neutral',
  ESCAPED: 'danger',
};

export const ROLE_TONE: Record<RoleCode, BadgeTone> = {
  SUPER_ADMIN: 'danger',
  CITIZEN: 'neutral',
  POLICE_OFFICER: 'info',
  INVESTIGATOR: 'progress',
  JUDGE: 'success',
  PROSECUTOR: 'warning',
  PRISON_ADMIN: 'progress',
  PRISON_OFFICER: 'neutral',
};

/**
 * Chart palette. Chosen to stay distinguishable in sequence and to keep enough
 * contrast against a white card background.
 */
export const CHART_COLORS = [
  '#2563eb',
  '#0891b2',
  '#7c3aed',
  '#059669',
  '#d97706',
  '#dc2626',
  '#4f46e5',
  '#0d9488',
  '#c026d3',
  '#65a30d',
  '#ea580c',
  '#475569',
];

/** Accounts printed on the login screen so the demo can be driven without the docs. */
export const DEMO_ACCOUNTS: { email: string; password: string; role: RoleCode }[] = [
  { email: 'admin@ncjis.local', password: 'Admin@2024', role: 'SUPER_ADMIN' },
  { email: 'citizen@ncjis.local', password: 'Citizen@2024', role: 'CITIZEN' },
  { email: 'police@ncjis.local', password: 'Police@2024', role: 'POLICE_OFFICER' },
  { email: 'investigator@ncjis.local', password: 'Investigator@2024', role: 'INVESTIGATOR' },
  { email: 'judge@ncjis.local', password: 'Judge@2024', role: 'JUDGE' },
  { email: 'prosecutor@ncjis.local', password: 'Prosecutor@2024', role: 'PROSECUTOR' },
  { email: 'prison@ncjis.local', password: 'Prison@2024', role: 'PRISON_ADMIN' },
];

/** Mirrors the backend's own rule; see AuthDtos.PASSWORD_PATTERN. */
export const PASSWORD_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,72}$/;

export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export const PAGE_SIZE = 10;
export const AUDIT_PAGE_SIZE = 25;

/** How often the notification bell re-checks the unread count. */
export const NOTIFICATION_POLL_MS = 30_000;
