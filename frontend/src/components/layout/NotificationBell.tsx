import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BellIcon } from '@heroicons/react/24/outline';
import { notificationService } from '@/services';
import { useI18n } from '@/i18n/LanguageContext';
import { formatRelative } from '@/utils/helpers';
import { NOTIFICATION_POLL_MS } from '@/utils/constants';
import { Badge, cx } from '@/components/ui';
import type { AppNotification } from '@/types';

/**
 * Unread badge plus a peek at the five most recent notifications.
 *
 * The count is polled rather than pushed. A WebSocket would be the right answer for
 * a busy deployment, but polling every thirty seconds is a fraction of the code and
 * is indistinguishable to a user at this scale.
 */
export function NotificationBell() {
  const { t, label, language } = useI18n();
  const navigate = useNavigate();
  const [unread, setUnread] = useState(0);
  const [items, setItems] = useState<AppNotification[]>([]);
  const [open, setOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  const refreshCount = useCallback(async () => {
    try {
      setUnread(await notificationService.unreadCount());
    } catch {
      // A failed poll is not worth interrupting the user for; the next tick retries.
    }
  }, []);

  useEffect(() => {
    void refreshCount();
    const timer = window.setInterval(refreshCount, NOTIFICATION_POLL_MS);
    return () => window.clearInterval(timer);
  }, [refreshCount]);

  // Close when the click lands anywhere else on the page.
  useEffect(() => {
    if (!open) return;
    const onClick = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setOpen(false);
      }
    };
    document.addEventListener('mousedown', onClick);
    return () => document.removeEventListener('mousedown', onClick);
  }, [open]);

  const toggle = async () => {
    const next = !open;
    setOpen(next);
    if (next) {
      try {
        const page = await notificationService.list({ page: 0, size: 5 });
        setItems(page.content);
      } catch {
        setItems([]);
      }
    }
  };

  const openNotification = async (notification: AppNotification) => {
    setOpen(false);
    if (!notification.read) {
      try {
        await notificationService.markRead(notification.id);
        void refreshCount();
      } catch {
        /* the notifications page can still mark it */
      }
    }
    navigate('/notifications');
  };

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={toggle}
        aria-label={t('nav.notifications')}
        className="relative rounded-md p-2 text-slate-500 hover:bg-slate-100 hover:text-slate-700"
      >
        <BellIcon className="h-5 w-5" />
        {unread > 0 && (
          <span className="absolute -top-0.5 -right-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-rose-600 px-1 text-[10px] font-semibold text-white">
            {unread > 99 ? '99+' : unread}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 z-30 mt-2 w-80 max-w-[calc(100vw-2rem)] rounded-lg border border-slate-200 bg-white shadow-lg">
          <header className="border-b border-slate-200 px-3 py-2">
            <p className="text-sm font-semibold text-slate-900">{t('nav.notifications')}</p>
          </header>

          {items.length === 0 ? (
            <p className="px-3 py-6 text-center text-sm text-slate-500">{t('notifications.empty')}</p>
          ) : (
            <ul className="max-h-80 divide-y divide-slate-100 overflow-y-auto">
              {items.map((item) => (
                <li key={item.id}>
                  <button
                    type="button"
                    onClick={() => openNotification(item)}
                    className={cx(
                      'w-full px-3 py-2.5 text-left hover:bg-slate-50',
                      !item.read && 'bg-brand-50/60',
                    )}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <p className="text-sm text-slate-800">{item.message}</p>
                      {!item.read && (
                        <span className="mt-1 h-2 w-2 shrink-0 rounded-full bg-brand-600" />
                      )}
                    </div>
                    <p className="mt-1 flex items-center gap-2 text-xs text-slate-500">
                      <Badge tone="info">{label('notificationType', item.type)}</Badge>
                      {formatRelative(item.createdAt, language)}
                    </p>
                  </button>
                </li>
              ))}
            </ul>
          )}

          <footer className="border-t border-slate-200 px-3 py-2 text-center">
            <Link
              to="/notifications"
              onClick={() => setOpen(false)}
              className="text-sm font-medium text-brand-700 hover:text-brand-800"
            >
              {t('action.viewAll')}
            </Link>
          </footer>
        </div>
      )}
    </div>
  );
}
