import { useCallback, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { DocumentTextIcon, PlusIcon } from '@heroicons/react/24/outline';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { reportService } from '@/services';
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
import { PAGE_SIZE, REPORT_STATUS_TONE } from '@/utils/constants';
import { REPORT_CATEGORIES, REPORT_STATUSES } from '@/types';
import type { Report, ReportCategory, ReportStatus } from '@/types';

/**
 * Reports list.
 *
 * One page serves citizens and law enforcement: the backend already narrows the
 * result set by role, so a citizen sees only their own submissions here without the
 * component having to know that. Only the copy and the actions differ.
 */
export default function ReportsList() {
  const { t, label, language } = useI18n();
  const { hasRole } = useAuth();
  const navigate = useNavigate();

  const isCitizen = hasRole('CITIZEN');

  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<ReportStatus | ''>('');
  const [category, setCategory] = useState<ReportCategory | ''>('');

  const load = useCallback(
    () =>
      reportService.search({
        q: search || undefined,
        status: status || undefined,
        category: category || undefined,
        page,
        size: PAGE_SIZE,
        sort: 'createdAt,desc',
      }),
    [search, status, category, page],
  );
  const { data, loading, error, reload } = useAsync(load);

  const applySearch = (event: React.FormEvent) => {
    event.preventDefault();
    setPage(0);
    setSearch(query.trim());
  };

  const resetFilters = () => {
    setQuery('');
    setSearch('');
    setStatus('');
    setCategory('');
    setPage(0);
  };

  const columns: Column<Report>[] = [
    {
      key: 'reference',
      header: t('common.reference'),
      render: (row) => <span className="font-medium text-brand-700">{row.reference}</span>,
    },
    {
      key: 'title',
      header: t('common.title'),
      render: (row) => <span className="text-slate-900">{row.title}</span>,
    },
    ...(isCitizen
      ? []
      : [
          {
            key: 'citizen',
            header: t('reports.citizen'),
            hideOnMobile: true,
            render: (row: Report) => row.citizenName ?? '—',
          },
        ]),
    {
      key: 'category',
      header: t('common.category'),
      hideOnMobile: true,
      render: (row) => label('reportCategory', row.category),
    },
    {
      key: 'status',
      header: t('common.status'),
      render: (row) => (
        <Badge tone={REPORT_STATUS_TONE[row.status]}>{label('reportStatus', row.status)}</Badge>
      ),
    },
    {
      key: 'created',
      header: t('common.createdAt'),
      hideOnMobile: true,
      render: (row) => formatDate(row.createdAt, language),
    },
    {
      key: 'actions',
      header: t('common.actions'),
      align: 'right',
      render: (row) => (
        <Link
          to={`/reports/${row.id}`}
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
        title={isCitizen ? t('reports.mine') : t('reports.title')}
        actions={
          isCitizen && (
            <Link to="/reports/new">
              <Button icon={<PlusIcon className="h-4 w-4" />}>{t('reports.new')}</Button>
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
        <form onSubmit={applySearch} className="grid grid-cols-1 gap-3 border-b border-slate-200 p-4 sm:grid-cols-2 lg:grid-cols-4">
          <Input
            label={t('action.search')}
            placeholder={t('reports.searchPlaceholder')}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />
          <Select
            label={t('common.status')}
            placeholder={t('common.all')}
            value={status}
            onChange={(event) => {
              setStatus(event.target.value as ReportStatus | '');
              setPage(0);
            }}
            options={REPORT_STATUSES.map((value) => ({
              value,
              label: label('reportStatus', value),
            }))}
          />
          <Select
            label={t('common.category')}
            placeholder={t('common.all')}
            value={category}
            onChange={(event) => {
              setCategory(event.target.value as ReportCategory | '');
              setPage(0);
            }}
            options={REPORT_CATEGORIES.map((value) => ({
              value,
              label: label('reportCategory', value),
            }))}
          />
          <div className="flex items-end gap-2">
            <Button type="submit">{t('action.search')}</Button>
            <Button type="button" variant="secondary" onClick={resetFilters}>
              {t('action.reset')}
            </Button>
          </div>
        </form>

        <Table
          columns={columns}
          rows={data?.content ?? []}
          rowKey={(row) => row.id}
          onRowClick={(row) => navigate(`/reports/${row.id}`)}
          loading={loading}
          loadingLabel={t('common.loading')}
          empty={
            <EmptyState
              icon={<DocumentTextIcon className="h-10 w-10" />}
              title={isCitizen ? t('reports.emptyCitizen') : t('reports.empty')}
              description={isCitizen ? t('reports.emptyHint') : undefined}
              action={
                isCitizen ? (
                  <Link to="/reports/new">
                    <Button size="sm">{t('reports.new')}</Button>
                  </Link>
                ) : undefined
              }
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
