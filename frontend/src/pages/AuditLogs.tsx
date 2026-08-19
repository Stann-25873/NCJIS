import { useCallback, useState } from 'react';
import { ArrowDownTrayIcon, ClipboardDocumentListIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { auditService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import { Alert, Button, Card, EmptyState, Input, Pagination, Table } from '@/components/ui';
import type { Column } from '@/components/ui';
import { downloadCsv, formatDateTime, truncate } from '@/utils/helpers';
import { AUDIT_PAGE_SIZE } from '@/utils/constants';
import type { AuditLog } from '@/types';

/**
 * The audit trail, read-only and administrator-only.
 *
 * The export writes exactly the page on screen rather than silently pulling the
 * whole table: an unbounded download of an append-only log is a footgun, and the
 * filters are there to narrow it first.
 */
export default function AuditLogs() {
  const { t, language } = useI18n();

  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState({ action: '', entityType: '', from: '', to: '' });
  const [applied, setApplied] = useState(filters);

  const load = useCallback(
    () =>
      auditService.list({
        action: applied.action || undefined,
        entityType: applied.entityType || undefined,
        from: applied.from ? new Date(applied.from).toISOString() : undefined,
        to: applied.to ? new Date(applied.to).toISOString() : undefined,
        page,
        size: AUDIT_PAGE_SIZE,
        sort: 'occurredAt,desc',
      }),
    [applied, page],
  );
  const { data, loading, error, reload } = useAsync(load);

  const apply = (event: React.FormEvent) => {
    event.preventDefault();
    setPage(0);
    setApplied(filters);
  };

  const exportCsv = () => {
    const rows = data?.content ?? [];
    if (rows.length === 0) return;

    downloadCsv(
      `ncjis-audit-${new Date().toISOString().slice(0, 10)}.csv`,
      [
        t('audit.timestamp'),
        t('audit.user'),
        t('audit.action'),
        t('audit.entity'),
        t('audit.entityId'),
        t('common.description'),
        t('audit.oldValue'),
        t('audit.newValue'),
        t('audit.ipAddress'),
      ],
      rows.map((row) => [
        row.occurredAt,
        row.userEmail ?? '',
        row.action,
        row.entityType,
        row.entityId ?? '',
        row.description ?? '',
        row.oldValue ?? '',
        row.newValue ?? '',
        row.ipAddress ?? '',
      ]),
    );
    toast.success(t('audit.exported'));
  };

  const columns: Column<AuditLog>[] = [
    {
      key: 'when',
      header: t('audit.timestamp'),
      render: (row) => (
        <span className="whitespace-nowrap text-xs text-slate-600">
          {formatDateTime(row.occurredAt, language)}
        </span>
      ),
    },
    {
      key: 'action',
      header: t('audit.action'),
      render: (row) => <span className="font-medium text-slate-900">{row.action}</span>,
    },
    { key: 'user', header: t('audit.user'), hideOnMobile: true, render: (row) => row.userEmail ?? '—' },
    { key: 'entity', header: t('audit.entity'), render: (row) => row.entityType },
    {
      key: 'description',
      header: t('common.description'),
      hideOnMobile: true,
      render: (row) => truncate(row.description, 60),
    },
    {
      key: 'transition',
      header: `${t('audit.oldValue')} → ${t('audit.newValue')}`,
      hideOnMobile: true,
      render: (row) =>
        row.oldValue || row.newValue ? (
          <span className="text-xs text-slate-600">
            {row.oldValue ?? '—'} → {row.newValue ?? '—'}
          </span>
        ) : (
          '—'
        ),
    },
  ];

  return (
    <>
      <PageHeader
        title={t('audit.title')}
        actions={
          <Button
            variant="secondary"
            icon={<ArrowDownTrayIcon className="h-4 w-4" />}
            onClick={exportCsv}
            disabled={!data || data.content.length === 0}
          >
            {t('action.export')}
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
        <form
          onSubmit={apply}
          className="grid grid-cols-1 gap-3 border-b border-slate-200 p-4 sm:grid-cols-2 lg:grid-cols-5"
        >
          <Input
            label={t('audit.action')}
            placeholder="REPORT_CREATED"
            value={filters.action}
            onChange={(event) => setFilters({ ...filters, action: event.target.value.toUpperCase() })}
          />
          <Input
            label={t('audit.entity')}
            placeholder="Report"
            value={filters.entityType}
            onChange={(event) => setFilters({ ...filters, entityType: event.target.value })}
          />
          <Input
            label={t('audit.from')}
            type="date"
            value={filters.from}
            onChange={(event) => setFilters({ ...filters, from: event.target.value })}
          />
          <Input
            label={t('audit.to')}
            type="date"
            value={filters.to}
            onChange={(event) => setFilters({ ...filters, to: event.target.value })}
          />
          <div className="flex items-end gap-2">
            <Button type="submit">{t('action.filter')}</Button>
            <Button
              type="button"
              variant="secondary"
              onClick={() => {
                const cleared = { action: '', entityType: '', from: '', to: '' };
                setFilters(cleared);
                setApplied(cleared);
                setPage(0);
              }}
            >
              {t('action.reset')}
            </Button>
          </div>
        </form>

        <Table
          columns={columns}
          rows={data?.content ?? []}
          rowKey={(row) => String(row.id)}
          loading={loading}
          loadingLabel={t('common.loading')}
          empty={
            <EmptyState
              icon={<ClipboardDocumentListIcon className="h-10 w-10" />}
              title={t('audit.empty')}
            />
          }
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
