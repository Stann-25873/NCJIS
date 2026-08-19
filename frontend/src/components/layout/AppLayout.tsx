import { useState } from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { EmptyState, LoadingBlock } from '@/components/ui';
import type { RoleCode } from '@/types';
import { Sidebar } from './Sidebar';
import { Topbar } from './Topbar';

/**
 * Gate for every authenticated route.
 *
 * While the stored token is being verified we render a loader rather than a
 * redirect: bouncing to the login screen on every refresh, only to bounce back a
 * moment later, is the classic bug this avoids.
 */
export function RequireAuth() {
  const { isAuthenticated, loading } = useAuth();
  const { t } = useI18n();
  const location = useLocation();

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <LoadingBlock label={t('common.loading')} />
      </div>
    );
  }

  if (!isAuthenticated) {
    // Remember where they were headed so the login can send them back there.
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  return <Outlet />;
}

/**
 * Route-level role check.
 *
 * The sidebar already hides links a role cannot use, but a user can still type a
 * URL. This is the second of three layers; the backend's `@PreAuthorize` is the one
 * that actually protects the data.
 */
export function RequireRole({ roles }: { roles: RoleCode[] }) {
  const { hasRole } = useAuth();
  const { t } = useI18n();

  if (!hasRole(...roles)) {
    return (
      <div className="mx-auto max-w-lg py-16">
        <EmptyState title={t('forbidden.title')} description={t('forbidden.message')} />
      </div>
    );
  }

  return <Outlet />;
}

export function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <div className="flex min-h-screen">
      <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />

      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar onOpenSidebar={() => setSidebarOpen(true)} />
        <main className="flex-1 px-4 py-5 sm:px-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

/** Standard page heading, so every screen introduces itself the same way. */
export function PageHeader({
  title,
  description,
  actions,
}: {
  title: string;
  description?: string;
  actions?: React.ReactNode;
}) {
  return (
    <div className="mb-5 flex flex-wrap items-start justify-between gap-3">
      <div className="min-w-0">
        <h1 className="text-xl font-semibold text-slate-900">{title}</h1>
        {description && <p className="mt-0.5 text-sm text-slate-500">{description}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </div>
  );
}
