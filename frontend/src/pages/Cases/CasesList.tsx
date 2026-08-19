import { useCallback, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BuildingLibraryIcon } from '@heroicons/react/24/outline';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { caseService } from '@/services';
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
import { CASE_STATUS_TONE, PAGE_SIZE } from '@/utils/constants';
import { CASE_STATUSES } from '@/types';
import type { CaseStatus, JudicialCase } from '@/types';

export default function CasesList() {
  const { t, label, language } = useI18n();
  const navigate = useNavigate();

  const [page, setPage] = useState(0);
  const [status, setStatus] = useState<CaseStatus | ''>('');

  const load = useCallback(
    () =>
      caseService.list({
        status: status || undefined,
        page,
        size: PAGE_SIZE,
        sort: 'filedAt,desc',
      }),
    [status, page],
  );
  const { data, loading, error, reload } = useAsync(load);

  const columns: Column<JudicialCase>[] = [
    {
      key: 'reference',
      header: t('common.reference'),
      render: (row) => <span className="font-medium text-brand-700">{row.reference}</span>,
    },
    { key: 'title', header: t('common.title'), render: (row) => row.title },
    {
      key: 'judge',
      header: t('cases.judge'),
      hideOnMobile: true,
      render: (row) => row.judgeName ?? '—',
    },
    {
      key: 'prosecutor',
      header: t('cases.prosecutor'),
      hideOnMobile: true,
      render: (row) => row.prosecutorName ?? '—',
    },
    {
      key: 'status',
      header: t('common.status'),
      render: (row) => (
        <Badge tone={CASE_STATUS_TONE[row.status]}>{label('caseStatus', row.status)}</Badge>
      ),
    },
    {
      key: 'filed',
      header: t('cases.filedAt'),
      hideOnMobile: true,
      render: (row) => formatDate(row.filedAt, language),
    },
    {
      key: 'actions',
      header: t('common.actions'),
      align: 'right',
      render: (row) => (
        <Link
          to={`/cases/${row.id}`}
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
      <PageHeader title={t('cases.title')} />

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
              setStatus(event.target.value as CaseStatus | '');
              setPage(0);
            }}
            options={CASE_STATUSES.map((value) => ({ value, label: label('caseStatus', value) }))}
          />
        </div>

        <Table
          columns={columns}
          rows={data?.content ?? []}
          rowKey={(row) => row.id}
          onRowClick={(row) => navigate(`/cases/${row.id}`)}
          loading={loading}
          loadingLabel={t('common.loading')}
          empty={
            <EmptyState
              icon={<BuildingLibraryIcon className="h-10 w-10" />}
              title={t('cases.empty')}
              description={t('cases.emptyHint')}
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
