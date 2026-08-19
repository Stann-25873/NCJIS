import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { authService } from '@/services';
import { TOKEN_KEY, UNAUTHORIZED_EVENT, USER_KEY } from '@/services/api';
import type { LoginRequest, RegisterRequest, RoleCode, User } from '@/types';

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  isAuthenticated: boolean;
  login: (credentials: LoginRequest) => Promise<User>;
  register: (body: RegisterRequest) => Promise<User>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  hasRole: (...roles: RoleCode[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

/**
 * The session lives in `localStorage`.
 *
 * That is a deliberate trade for a local development build: it survives a page
 * reload, which makes the application usable, at the cost of being readable by any
 * script that manages to run on the page. A production deployment should move the
 * token to an httpOnly cookie — see docs/SECURITY.md.
 */
function readStoredUser(): User | null {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as User;
  } catch {
    // A corrupted entry must not brick the application on every load.
    localStorage.removeItem(USER_KEY);
    return null;
  }
}

function storeSession(token: string, user: User) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
}

function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(readStoredUser);
  const [loading, setLoading] = useState(() => Boolean(localStorage.getItem(TOKEN_KEY)));

  /**
   * A stored token may have expired while the tab was closed. Rather than trust it
   * and let the first real request fail, verify it once on mount.
   */
  useEffect(() => {
    if (!localStorage.getItem(TOKEN_KEY)) {
      setLoading(false);
      return;
    }

    let cancelled = false;
    authService
      .me()
      .then((fresh) => {
        if (cancelled) return;
        setUser(fresh);
        localStorage.setItem(USER_KEY, JSON.stringify(fresh));
      })
      .catch(() => {
        if (cancelled) return;
        clearSession();
        setUser(null);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, []);

  // The axios interceptor cannot reach React state, so it announces a rejected
  // token and the session is torn down here.
  useEffect(() => {
    const handle = () => {
      clearSession();
      setUser(null);
    };
    window.addEventListener(UNAUTHORIZED_EVENT, handle);
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, handle);
  }, []);

  const login = useCallback(async (credentials: LoginRequest) => {
    const response = await authService.login(credentials);
    storeSession(response.token, response.user);
    setUser(response.user);
    return response.user;
  }, []);

  const register = useCallback(async (body: RegisterRequest) => {
    const response = await authService.register(body);
    storeSession(response.token, response.user);
    setUser(response.user);
    return response.user;
  }, []);

  const logout = useCallback(async () => {
    try {
      // Tell the backend to revoke the token; a failure here must not trap the user
      // in a session they asked to leave, so the local teardown happens regardless.
      await authService.logout();
    } catch {
      /* ignored on purpose */
    } finally {
      clearSession();
      setUser(null);
    }
  }, []);

  const refreshUser = useCallback(async () => {
    const fresh = await authService.me();
    setUser(fresh);
    localStorage.setItem(USER_KEY, JSON.stringify(fresh));
  }, []);

  const hasRole = useCallback(
    (...roles: RoleCode[]) => Boolean(user && roles.some((role) => user.roles.includes(role))),
    [user],
  );

  const value = useMemo(
    () => ({
      user,
      loading,
      isAuthenticated: Boolean(user),
      login,
      register,
      logout,
      refreshUser,
      hasRole,
    }),
    [user, loading, login, register, logout, refreshUser, hasRole],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside an AuthProvider');
  }
  return context;
}
