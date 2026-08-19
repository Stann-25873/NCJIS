import { format, formatDistanceToNow, isValid, parseISO } from 'date-fns';
import { enUS, fr as frLocale } from 'date-fns/locale';
import type { Language } from '@/i18n/translations';
import type { RoleCode } from '@/types';

const locales = { fr: frLocale, en: enUS };

/** Formats an ISO instant as a date, e.g. `18 Aug 2026`. Returns an em dash for nothing. */
export function formatDate(iso?: string | null, language: Language = 'fr'): string {
  if (!iso) return '—';
  const date = parseISO(iso);
  return isValid(date) ? format(date, 'dd MMM yyyy', { locale: locales[language] }) : '—';
}

/** Formats an ISO instant as a date and time. */
export function formatDateTime(iso?: string | null, language: Language = 'fr'): string {
  if (!iso) return '—';
  const date = parseISO(iso);
  return isValid(date) ? format(date, 'dd MMM yyyy HH:mm', { locale: locales[language] }) : '—';
}

/** "3 days ago" / "il y a 3 jours", for activity feeds. */
export function formatRelative(iso?: string | null, language: Language = 'fr'): string {
  if (!iso) return '—';
  const date = parseISO(iso);
  return isValid(date)
    ? formatDistanceToNow(date, { addSuffix: true, locale: locales[language] })
    : '—';
}

/** `YYYY-MM-DD`, the value an `<input type="date">` expects. */
export function toDateInput(iso?: string | null): string {
  if (!iso) return '';
  const date = parseISO(iso);
  return isValid(date) ? format(date, 'yyyy-MM-dd') : '';
}

/** `YYYY-MM-DDTHH:mm`, the value an `<input type="datetime-local">` expects. */
export function toDateTimeInput(iso?: string | null): string {
  if (!iso) return '';
  const date = parseISO(iso);
  return isValid(date) ? format(date, "yyyy-MM-dd'T'HH:mm") : '';
}

/**
 * Turns the value of a `datetime-local` input into the ISO instant the API wants.
 * The input has no timezone, so it is read as local time and converted to UTC.
 */
export function fromDateTimeInput(value: string): string | undefined {
  if (!value) return undefined;
  const date = new Date(value);
  return isValid(date) ? date.toISOString() : undefined;
}

export function todayInput(): string {
  return format(new Date(), 'yyyy-MM-dd');
}

export function nowInput(): string {
  return format(new Date(), "yyyy-MM-dd'T'HH:mm");
}

/** Initials for the avatar in the top bar. */
export function initials(firstName?: string, lastName?: string): string {
  return `${firstName?.[0] ?? ''}${lastName?.[0] ?? ''}`.toUpperCase() || '?';
}

/** The role that decides which dashboard a user lands on, most privileged first. */
export function primaryRole(roles: RoleCode[]): RoleCode {
  const precedence: RoleCode[] = [
    'SUPER_ADMIN',
    'JUDGE',
    'PROSECUTOR',
    'POLICE_OFFICER',
    'INVESTIGATOR',
    'PRISON_ADMIN',
    'PRISON_OFFICER',
    'CITIZEN',
  ];
  return precedence.find((role) => roles.includes(role)) ?? 'CITIZEN';
}

/** Money as the backend stores it, without pretending to know the locale's currency. */
export function formatAmount(value?: number | null): string {
  if (value === null || value === undefined) return '—';
  return new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 2 }).format(value);
}

export function truncate(value: string | undefined, max = 80): string {
  if (!value) return '—';
  return value.length <= max ? value : `${value.slice(0, max)}…`;
}

/**
 * Serialises rows to CSV and hands them to the browser as a download.
 * Values are quoted and internal quotes doubled, so a description containing a
 * comma or a line break cannot break the column layout.
 */
export function downloadCsv(filename: string, headers: string[], rows: (string | number)[][]) {
  const escape = (value: string | number) => `"${String(value ?? '').replaceAll('"', '""')}"`;
  const csv = [headers, ...rows].map((row) => row.map(escape).join(',')).join('\r\n');

  // The BOM makes Excel open UTF-8 correctly, which matters for the French accents.
  const blob = new Blob([`﻿${csv}`], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}
