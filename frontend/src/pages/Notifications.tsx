import { useCallback, useState } from 'react';
import { BellIcon, CheckIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { notificationService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  Checkbox,
  EmptyState,
  Pagination,
  Table,
} from '@/components/ui';
import type { Column } from '@/components/ui';
import { formatDateTime } from '@/utils/helpers';
import { PAGE_SIZE } from '@/utils/constants';
import type { AppNotification } from '@/types';

export default function Notifications() {
  const { t, label, language } = useI18n();

  const [page, setPage] = useState(0);
  const [unreadOnly, setUnreadOnly] = useState(false);

  const load = useCallback(
    () => notificationService.list({ unreadOnly: unreadOnly || undefined, page, size: PAGE_SIZE }),
    [unreadOnly, page],
  );
  const { data, loading, error, reload } = useAsync(load);

  const markRead = async (notification: AppNotification) => {
    try {
      await notificationService.markRead(notification.id);
      reload();
    } catch (caught) {
      toast.error(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    }
  };

  const markAllRead = async () => {
    try {
      await notificationService.markAllRead();
      toast.success(t('notifications.allRead'));
      reload();
    } catch (caught) {
      toast.error(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    }
  };

  const columns: Column<AppNotification>[] = [
    {
      key: 'message',
      header: t('common.description'),
      render: (row) => (
        <span className={row.read ? 'text-slate-600' : 'font-medium text-slate-900'}>
          {row.message}
        </span>
      ),
    },
    {
      key: 'type',
      header: t('common.type'),
      render: (row) => <Badge tone="info">{label('notificationType', row.type)}</Badge>,
    },
    {
      key: 'created',
      header: t('common.date'),
      hideOnMobile: true,
      render: (row) => formatDateTime(row.createdAt, language),
    },
    {
      key: 'read',
      header: t('common.status'),
      render: (row) =>
        row.read ? (
          <Badge tone="neutral">{t('common.yes')}</Badge>
        ) : (
          <Badge tone="warning">{t('notifications.unread')}</Badge>
        ),
    },
    {
      key: 'actions',
      header: t('common.actions'),
      align: 'right',
      render: (row) =>
        row.read ? null : (
          <Button size="sm" variant="secondary" onClick={() => markRead(row)}>
            {t('notifications.markRead')}
          </Button>
        ),
    },
  ];

  return (
    <>
      <PageHeader
        title={t('notifications.title')}
        actions={
          <Button
            variant="secondary"
            icon={<CheckIcon className="h-4 w-4" />}
            onClick={markAllRead}
            disabled={!data || data.totalElements === 0}
          >
            {t('notifications.markAllRead')}
          </Button>
        }
      />

      {Boolean(error) && (
        <Alert
          tone="danger"
          action={
            <Button size="sm" variant="secondary" onClick={reload}>
              {t('action.retry')}
            </Button>
          }
        >
          {errorMessage(error, t('error.loadFailed'), t('error.network'))}
        </Alert>
      )}

      <Card padded={false}>
        <div className="border-b border-slate-200 p-4">
          <Checkbox
            label={t('notifications.unreadOnly')}
            checked={unreadOnly}
            onChange={(checked) => {
              setUnreadOnly(checked);
              setPage(0);
            }}
          />
        </div>

        <Table
          columns={columns}
          rows={data?.content ?? []}
          rowKey={(row) => row.id}
          loading={loading}
          loadingLabel={t('common.loading')}
          empty={<EmptyState icon={<BellIcon className="h-10 w-10" />} title={t('notifications.empty')} />}
        />

        {data && (
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
            labels={{
              page: t('common.page'),
              of: t('common.of'),
              results: t('common.results'),
              previous: t('action.previous'),
              next: t('action.next'),
            }}
          />
        )}
      </Card>
    </>
  );
}
