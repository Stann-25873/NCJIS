import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  ArrowRightStartOnRectangleIcon,
  Bars3Icon,
  ChevronRightIcon,
} from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { LANGUAGES } from '@/i18n/translations';
import type { Language, TranslationKey } from '@/i18n/translations';
import { formatDateTime, initials } from '@/utils/helpers';
import { Button, cx } from '@/components/ui';
import { NotificationBell } from './NotificationBell';

/** Maps the first path segment to a breadcrumb label. */
const SEGMENT_LABELS: Record<string, TranslationKey> = {
  reports: 'nav.reports',
  investigations: 'nav.investigations',
  cases: 'nav.cases',
  prisoners: 'nav.prisoners',
  notifications: 'nav.notifications',
  'audit-logs': 'nav.auditLogs',
  users: 'nav.users',
  profile: 'nav.profile',
  new: 'action.create',
};

function Breadcrumbs() {
  const { pathname } = useLocation();
  const { t } = useI18n();
  const segments = pathname.split('/').filter(Boolean);

  if (segments.length === 0) {
    return <span className="text-sm font-medium text-slate-900">{t('nav.dashboard')}</span>;
  }

  return (
    <nav aria-label="breadcrumb" className="flex min-w-0 items-center gap-1 text-sm">
      <Link to="/" className="text-slate-500 hover:text-slate-700">
        {t('nav.dashboard')}
      </Link>
      {segments.map((segment, index) => {
        const path = `/${segments.slice(0, index + 1).join('/')}`;
        const isLast = index === segments.length - 1;
        const key = SEGMENT_LABELS[segment];
        // An identifier segment is shown truncated rather than as a raw UUID.
        const text = key ? t(key) : `${segment.slice(0, 8)}…`;

        return (
          <span key={path} className="flex min-w-0 items-center gap-1">
            <ChevronRightIcon className="h-4 w-4 shrink-0 text-slate-300" />
            {isLast ? (
              <span className="truncate font-medium text-slate-900">{text}</span>
            ) : (
              <Link to={path} className="truncate text-slate-500 hover:text-slate-700">
                {text}
              </Link>
            )}
          </span>
        );
      })}
    </nav>
  );
}

function LanguageSwitch() {
  const { language, setLanguage, t } = useI18n();
  return (
    <div
      className="flex overflow-hidden rounded-md ring-1 ring-slate-300 ring-inset"
      role="group"
      aria-label={t('common.language')}
    >
      {LANGUAGES.map((code: Language) => (
        <button
          key={code}
          type="button"
          onClick={() => setLanguage(code)}
          aria-pressed={language === code}
          className={cx(
            'px-2 py-1 text-xs font-semibold uppercase transition-colors',
            language === code ? 'bg-brand-600 text-white' : 'bg-white text-slate-600 hover:bg-slate-50',
          )}
        >
          {code}
        </button>
      ))}
    </div>
  );
}

function Clock() {
  const { language } = useI18n();
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 60_000);
    return () => window.clearInterval(timer);
  }, []);

  return (
    <span className="hidden text-xs text-slate-500 xl:inline">
      {formatDateTime(now.toISOString(), language)}
    </span>
  );
}

export function Topbar({ onOpenSidebar }: { onOpenSidebar: () => void }) {
  const { user, logout } = useAuth();
  const { t } = useI18n();
  const navigate = useNavigate();

  const signOut = async () => {
    await logout();
    toast.success(t('auth.logoutSuccess'));
    navigate('/login', { replace: true });
  };

  return (
    <header className="sticky top-0 z-20 border-b border-slate-200 bg-white">
      <div className="flex items-center gap-3 px-4 py-2.5">
        <button
          type="button"
          onClick={onOpenSidebar}
          aria-label={t('nav.menu')}
          className="rounded-md p-2 text-slate-500 hover:bg-slate-100 lg:hidden"
        >
          <Bars3Icon className="h-5 w-5" />
        </button>

        <div className="min-w-0 flex-1">
          <Breadcrumbs />
        </div>

        <Clock />
        <LanguageSwitch />
        <NotificationBell />

        <Link
          to="/profile"
          className="flex items-center gap-2 rounded-md px-1.5 py-1 hover:bg-slate-100"
        >
          <span className="flex h-8 w-8 items-center justify-center rounded-full bg-brand-100 text-xs font-semibold text-brand-800">
            {initials(user?.firstName, user?.lastName)}
          </span>
          <span className="hidden min-w-0 sm:block">
            <span className="block truncate text-sm font-medium text-slate-900">
              {user?.firstName}
            </span>
            <span className="block truncate text-[11px] text-slate-500">{user?.email}</span>
          </span>
        </Link>

        <Button
          variant="ghost"
          size="sm"
          onClick={signOut}
          icon={<ArrowRightStartOnRectangleIcon className="h-4 w-4" />}
          aria-label={t('auth.logout')}
        >
          <span className="hidden md:inline">{t('auth.logout')}</span>
        </Button>
      </div>
    </header>
  );
}
