import axios from 'axios';
import type { AxiosError, InternalAxiosRequestConfig } from 'axios';
import type { ApiError } from '@/types';

export const TOKEN_KEY = 'ncjis.token';
export const USER_KEY = 'ncjis.user';
export const LANGUAGE_KEY = 'ncjis.language';

/**
 * Fired when the server rejects our token. `AuthContext` listens for it and clears
 * the session; using an event rather than importing the context here keeps this
 * module free of React and therefore usable from anywhere, including tests.
 */
export const UNAUTHORIZED_EVENT = 'ncjis:unauthorized';

/**
 * Relative base URL on purpose: the Vite dev server proxies `/api` to the backend
 * (see vite.config.ts), so the browser only ever makes same-origin requests and the
 * backend's port lives in one env variable instead of in this file.
 */
const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  // The backend answers in the language this header asks for, so the user's choice
  // reaches the API without every call having to pass it explicitly.
  config.headers['Accept-Language'] = localStorage.getItem(LANGUAGE_KEY) ?? 'fr';
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiError>) => {
    const status = error.response?.status;

    // A 401 on the login call is a wrong password, which the form reports itself.
    // A 401 anywhere else means the token is gone, expired or revoked.
    const isLoginAttempt = error.config?.url?.includes('/auth/login');
    if (status === 401 && !isLoginAttempt) {
      window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
    }

    return Promise.reject(error);
  },
);

/**
 * Pulls a displayable message out of a failed request.
 *
 * The backend always answers with an `ApiError`, already translated into the
 * caller's language, so its `message` is the right thing to show. The fallbacks
 * cover the two cases where there is no response at all: the backend is down, or
 * the request never left the browser.
 */
export function errorMessage(error: unknown, fallback: string, networkFallback?: string): string {
  if (axios.isAxiosError<ApiError>(error)) {
    if (!error.response) {
      return networkFallback ?? fallback;
    }
    const body = error.response.data;
    if (body?.message) {
      return body.message;
    }
  }
  return fallback;
}

/** Field-level violations from a 400, keyed by field name, for inline form errors. */
export function fieldErrors(error: unknown): Record<string, string> {
  if (!axios.isAxiosError<ApiError>(error)) {
    return {};
  }
  const details = error.response?.data?.details;
  if (!details) {
    return {};
  }
  return details.reduce<Record<string, string>>((acc, violation) => {
    // Keep the first message per field: several constraints can fail at once and a
    // form input has room for one line.
    if (!acc[violation.field]) {
      acc[violation.field] = violation.message;
    }
    return acc;
  }, {});
}

export function statusOf(error: unknown): number | undefined {
  return axios.isAxiosError(error) ? error.response?.status : undefined;
}

/** Drops empty filter values so they never reach the API as `?status=`. */
export function cleanParams<T extends object>(params: T): Partial<T> {
  return Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== '' && value !== undefined && value !== null),
  ) as Partial<T>;
}

export default api;
