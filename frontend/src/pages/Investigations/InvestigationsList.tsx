import { useCallback, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { MagnifyingGlassIcon } from '@heroicons/react/24/outline';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { investigationService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  EmptyState,
  Pagination,
  Select,
  Table,
} from '@/components/ui';
import type { Column } from '@/components/ui';
import { formatDate } from '@/utils/helpers';
import { INVESTIGATION_STATUS_TONE, PAGE_SIZE } from '@/utils/constants';
import { INVESTIGATION_STATUSES } from '@/types';
import type { Investigation, InvestigationStatus } from '@/types';

export default function InvestigationsList() {
  const { t, label, language } = useI18n();
  const navigate = useNavigate();

  const [page, setPage] = useState(0);
  const [status, setStatus] = useState<InvestigationStatus | ''>('');

  const load = useCallback(
    () =>
      investigationService.list({
        status: status || undefined,
        page,
        size: PAGE_SIZE,
        sort: 'createdAt,desc',
      }),
    [status, page],
  );
  const { data, loading, error, reload } = useAsync(load);

  const columns: Column<Investigation>[] = [
    {
      key: 'reference',
      header: t('common.reference'),
      render: (row) => <span className="font-medium text-brand-700">{row.reference}</span>,
    },
    { key: 'title', header: t('common.title'), render: (row) => row.title },
    {
      key: 'lead',
      header: t('investigations.lead'),
      hideOnMobile: true,
      render: (row) => row.leadInvestigatorName ?? '—',
    },
    {
      key: 'status',
      header: t('common.status'),
      render: (row) => (
        <Badge tone={INVESTIGATION_STATUS_TONE[row.status]}>
          {label('investigationStatus', row.status)}
        </Badge>
      ),
    },
    {
      key: 'counts',
      header: `${t('tab.suspects')} / ${t('tab.evidence')}`,
      hideOnMobile: true,
      render: (row) => (
        <span className="tabular-nums text-slate-600">
          {row.suspectCount} / {row.evidenceCount}
        </span>
      ),
    },
    {
      key: 'opened',
      header: t('investigations.openedAt'),
      hideOnMobile: true,
      render: (row) => formatDate(row.openedAt, language),
    },
    {
      key: 'actions',
      header: t('common.actions'),
      align: 'right',
      render: (row) => (
        <Link
          to={`/investigations/${row.id}`}
          onClick={(event) => event.stopPropagation()}
          className="text-sm font-medium text-brand-700 hover:underline"
        >
          {t('action.view')}
        </Link>
      ),
    },
  ];

  return (
    <>
      <PageHeader title={t('investigations.title')} />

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
        <div className="grid grid-cols-1 gap-3 border-b border-slate-200 p-4 sm:grid-cols-3">
          <Select
            label={t('common.status')}
            placeholder={t('common.all')}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as InvestigationStatus | '');
              setPage(0);
            }}
            options={INVESTIGATION_STATUSES.map((value) => ({
              value,
              label: label('investigationStatus', value),
            }))}
          />
        </div>

        <Table
          columns={columns}
          rows={data?.content ?? []}
          rowKey={(row) => row.id}
          onRowClick={(row) => navigate(`/investigations/${row.id}`)}
          loading={loading}
          loadingLabel={t('common.loading')}
          empty={
            <EmptyState
              icon={<MagnifyingGlassIcon className="h-10 w-10" />}
              title={t('investigations.empty')}
              description={t('investigations.emptyHint')}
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
