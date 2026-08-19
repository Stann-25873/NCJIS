import { useCallback, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { BriefcaseIcon, PlusIcon } from '@heroicons/react/24/outline';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { prisonerService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  EmptyState,
  Input,
  Pagination,
  Select,
  Table,
} from '@/components/ui';
import type { Column } from '@/components/ui';
import { formatDate } from '@/utils/helpers';
import { PAGE_SIZE, PRISONER_STATUS_TONE } from '@/utils/constants';
import { PRISONER_STATUSES } from '@/types';
import type { Prisoner, PrisonerStatus } from '@/types';

export default function PrisonersList() {
  const { t, label, language } = useI18n();
  const { hasRole } = useAuth();
  const navigate = useNavigate();

  const canAdmit = hasRole('PRISON_ADMIN', 'SUPER_ADMIN');

  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<PrisonerStatus | ''>('');
  const [facility, setFacility] = useState('');

  const load = useCallback(
    () =>
      prisonerService.list({
        q: search || undefined,
        status: status || undefined,
        facility: facility || undefined,
        page,
        size: PAGE_SIZE,
        sort: 'createdAt,desc',
      }),
    [search, status, facility, page],
  );
  const { data, loading, error, reload } = useAsync(load);

  const applySearch = (event: React.FormEvent) => {
    event.preventDefault();
    setPage(0);
    setSearch(query.trim());
  };

  const columns: Column<Prisoner>[] = [
    {
      key: 'reference',
      header: t('common.reference'),
      render: (row) => <span className="font-medium text-brand-700">{row.reference}</span>,
    },
    {
      key: 'name',
      header: t('common.name'),
      render: (row) => (
        <span className="text-slate-900">
          {row.firstName} {row.lastName}
        </span>
      ),
    },
    { key: 'facility', header: t('prisoners.facility'), render: (row) => row.facility },
    {
      key: 'cell',
      header: t('prisoners.cell'),
      hideOnMobile: true,
      render: (row) => row.cell ?? '—',
    },
    {
      key: 'end',
      header: t('prisoners.sentenceEnd'),
      hideOnMobile: true,
      render: (row) => formatDate(row.sentenceEnd, language),
    },
    {
      key: 'status',
      header: t('common.status'),
      render: (row) => (
        <Badge tone={PRISONER_STATUS_TONE[row.status]}>{label('prisonerStatus', row.status)}</Badge>
      ),
    },
    {
      key: 'actions',
      header: t('common.actions'),
      align: 'right',
      render: (row) => (
        <Link
          to={`/prisoners/${row.id}`}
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
      <PageHeader
        title={t('prisoners.title')}
        actions={
          canAdmit && (
            <Link to="/prisoners/new">
              <Button icon={<PlusIcon className="h-4 w-4" />}>{t('prisoners.new')}</Button>
            </Link>
          )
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
          onSubmit={applySearch}
          className="grid grid-cols-1 gap-3 border-b border-slate-200 p-4 sm:grid-cols-2 lg:grid-cols-4"
        >
          <Input
            label={t('action.search')}
            placeholder={t('prisoners.searchPlaceholder')}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />
          <Select
            label={t('common.status')}
            placeholder={t('common.all')}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as PrisonerStatus | '');
              setPage(0);
            }}
            options={PRISONER_STATUSES.map((value) => ({
              value,
              label: label('prisonerStatus', value),
            }))}
          />
          <Input
            label={t('prisoners.facility')}
            value={facility}
            onChange={(event) => {
              setFacility(event.target.value);
              setPage(0);
            }}
          />
          <div className="flex items-end gap-2">
            <Button type="submit">{t('action.search')}</Button>
            <Button
              type="button"
              variant="secondary"
              onClick={() => {
                setQuery('');
                setSearch('');
                setStatus('');
                setFacility('');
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
          rowKey={(row) => row.id}
          onRowClick={(row) => navigate(`/prisoners/${row.id}`)}
          loading={loading}
          loadingLabel={t('common.loading')}
          empty={<EmptyState icon={<BriefcaseIcon className="h-10 w-10" />} title={t('prisoners.empty')} />}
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
