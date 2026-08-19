import { NavLink } from 'react-router-dom';
import { XMarkIcon } from '@heroicons/react/24/outline';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { cx } from '@/components/ui';
import { BRAND_ICON, navItemsFor } from './navigation';

/**
 * Primary navigation.
 *
 * One component serves both breakpoints: a permanent rail from `lg` up, and a
 * slide-over drawer below it. Keeping them the same markup means a new entry
 * cannot appear on desktop and be forgotten on mobile.
 */
export function Sidebar({ open, onClose }: { open: boolean; onClose: () => void }) {
  const { user } = useAuth();
  const { t, label } = useI18n();
  const items = navItemsFor(user?.roles ?? []);
  const Brand = BRAND_ICON;

  const content = (
    <div className="flex h-full flex-col bg-slate-900 text-slate-300">
      <div className="flex items-center gap-2.5 px-4 py-4">
        <Brand className="h-7 w-7 shrink-0 text-brand-400" />
        <div className="min-w-0">
          <p className="text-sm font-semibold tracking-wide text-white">{t('app.name')}</p>
          <p className="truncate text-[11px] text-slate-400">{t('app.tagline')}</p>
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label={t('action.close')}
          className="ml-auto rounded p-1 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
        >
          <XMarkIcon className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 space-y-0.5 overflow-y-auto px-2 pb-4">
        {items.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.exact}
            onClick={onClose}
            className={({ isActive }) =>
              cx(
                'flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors',
                isActive
                  ? 'bg-brand-600 text-white'
                  : 'text-slate-300 hover:bg-slate-800 hover:text-white',
              )
            }
          >
            <item.icon className="h-5 w-5 shrink-0" />
            <span className="truncate">{t(item.labelKey)}</span>
          </NavLink>
        ))}
      </nav>

      {user && (
        <div className="border-t border-slate-800 px-4 py-3">
          <p className="truncate text-xs font-medium text-white">{user.fullName}</p>
          <p className="truncate text-[11px] text-slate-400">
            {user.roles.map((role) => label('role', role)).join(', ')}
          </p>
        </div>
      )}
    </div>
  );

  return (
    <>
      <aside className="hidden w-64 shrink-0 lg:block">{content}</aside>

      {open && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-slate-900/60" onClick={onClose} aria-hidden="true" />
          <div className="relative z-10 h-full w-64 shadow-xl">{content}</div>
        </div>
      )}
    </>
  );
}
