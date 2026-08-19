import { useCallback } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowPathIcon,
  BriefcaseIcon,
  BuildingLibraryIcon,
  ClipboardDocumentListIcon,
  DocumentTextIcon,
  MagnifyingGlassIcon,
  UsersIcon,
} from '@heroicons/react/24/outline';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { auditService, dashboardService, prisonerService, reportService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  LoadingBlock,
  StatCard,
  Table,
  EmptyState,
} from '@/components/ui';
import type { Column } from '@/components/ui';
import { BarChartCard, PieChartCard, toChartData } from '@/components/Charts';
import { formatDate, formatDateTime, formatRelative, primaryRole } from '@/utils/helpers';
import { REPORT_STATUS_TONE, PRISONER_STATUS_TONE } from '@/utils/constants';
import type { AuditLog, Dashboard as DashboardData, Prisoner, Report } from '@/types';

/**
 * One dashboard route, four layouts.
 *
 * Which one renders is decided by the caller's most privileged role, so a user with
 * several roles gets the widest view rather than an arbitrary one.
 */
export default function Dashboard() {
  const { user } = useAuth();
  const role = primaryRole(user?.roles ?? []);

  switch (role) {
    case 'SUPER_ADMIN':
      return <AdminDashboard />;
    case 'POLICE_OFFICER':
    case 'INVESTIGATOR':
      return <PoliceDashboard />;
    case 'JUDGE':
    case 'PROSECUTOR':
      return <JudicialDashboard />;
    case 'PRISON_ADMIN':
    case 'PRISON_OFFICER':
      return <PrisonDashboard />;
    default:
      return <CitizenDashboard />;
  }
}

/** Shared shell: title, refresh button, loading and error handling. */
function DashboardShell({
  data,
  loading,
  error,
  reload,
  children,
}: {
  data: DashboardData | null;
  loading: boolean;
  error: unknown;
  reload: () => void;
  children: (data: DashboardData) => React.ReactNode;
}) {
  const { t, language } = useI18n();
  const { user } = useAuth();

  return (
    <>
      <PageHeader
        title={t('dashboard.title')}
        description={user ? t('dashboard.welcome', user.fullName) : undefined}
        actions={
          <>
            {data && (
              <span className="text-xs text-slate-500">
                {t('dashboard.generatedAt', formatRelative(data.generatedAt, language))}
              </span>
            )}
            <Button
              variant="secondary"
              size="sm"
              onClick={reload}
              icon={<ArrowPathIcon className="h-4 w-4" />}
            >
              {t('action.refresh')}
            </Button>
          </>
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

      {loading && !data && <LoadingBlock label={t('common.loading')} />}
      {data && children(data)}
    </>
  );
}

function CounterGrid({ children }: { children: React.ReactNode }) {
  return <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">{children}</div>;
}

// --- SUPER_ADMIN ------------------------------------------------------

function AdminDashboard() {
  const { t, label, language } = useI18n();
  const load = useCallback(() => dashboardService.superAdmin(), []);
  const { data, loading, error, reload } = useAsync(load);

  const auditLoad = useCallback(
    () => auditService.list({ page: 0, size: 10, sort: 'occurredAt,desc' }),
    [],
  );
  const audit = useAsync(auditLoad);

  const auditColumns: Column<AuditLog>[] = [
    {
      key: 'when',
      header: t('audit.timestamp'),
      render: (row) => (
        <span className="whitespace-nowrap text-xs text-slate-500">
          {formatDateTime(row.occurredAt, language)}
        </span>
      ),
    },
    {
      key: 'action',
      header: t('audit.action'),
      render: (row) => <span className="font-medium text-slate-800">{row.action}</span>,
    },
    {
      key: 'user',
      header: t('audit.user'),
      hideOnMobile: true,
      render: (row) => row.userEmail ?? '—',
    },
    {
      key: 'entity',
      header: t('audit.entity'),
      hideOnMobile: true,
      render: (row) => row.entityType,
    },
  ];

  return (
    <DashboardShell data={data} loading={loading} error={error} reload={reload}>
      {(dashboard) => (
        <div className="space-y-5">
          <CounterGrid>
            <StatCard
              label={t('dashboard.users')}
              value={dashboard.counters.users ?? 0}
              tone="info"
              icon={<UsersIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.reports')}
              value={dashboard.counters.reports ?? 0}
              tone="progress"
              icon={<DocumentTextIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.investigations')}
              value={dashboard.counters.investigations ?? 0}
              tone="warning"
              icon={<MagnifyingGlassIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.cases')}
              value={dashboard.counters.cases ?? 0}
              tone="success"
              icon={<BuildingLibraryIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.prisoners')}
              value={dashboard.counters.prisoners ?? 0}
              tone="danger"
              icon={<BriefcaseIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.auditEventsLast7Days')}
              value={dashboard.counters.auditEventsLast7Days ?? 0}
              tone="neutral"
              icon={<ClipboardDocumentListIcon className="h-5 w-5" />}
            />
          </CounterGrid>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <Card title={t('dashboard.reportsByStatus')}>
              <PieChartCard
                data={toChartData(dashboard.breakdowns.reportsByStatus, (v) => label('reportStatus', v))}
                emptyLabel={t('common.noResults')}
              />
            </Card>
            <Card title={t('dashboard.reportsByCategory')}>
              <BarChartCard
                data={toChartData(dashboard.breakdowns.reportsByCategory, (v) =>
                  label('reportCategory', v),
                )}
                emptyLabel={t('common.noResults')}
              />
            </Card>
            <Card title={t('dashboard.casesByStatus')}>
              <PieChartCard
                data={toChartData(dashboard.breakdowns.casesByStatus, (v) => label('caseStatus', v))}
                emptyLabel={t('common.noResults')}
              />
            </Card>
            <Card title={t('dashboard.usersByRole')}>
              <BarChartCard
                data={toChartData(dashboard.breakdowns.usersByRole, (v) => label('role', v))}
                emptyLabel={t('common.noResults')}
              />
            </Card>
          </div>

          <Card
            title={t('dashboard.recentActivity')}
            padded={false}
            actions={
              <Link to="/audit-logs" className="text-sm font-medium text-brand-700">
                {t('action.viewAll')}
              </Link>
            }
          >
            <Table
              columns={auditColumns}
              rows={audit.data?.content ?? []}
              rowKey={(row) => String(row.id)}
              loading={audit.loading}
              loadingLabel={t('common.loading')}
              empty={<EmptyState title={t('audit.empty')} />}
            />
          </Card>
        </div>
      )}
    </DashboardShell>
  );
}

// --- POLICE -----------------------------------------------------------

function PoliceDashboard() {
  const { t, label } = useI18n();
  const load = useCallback(() => dashboardService.police(), []);
  const { data, loading, error, reload } = useAsync(load);

  return (
    <DashboardShell data={data} loading={loading} error={error} reload={reload}>
      {(dashboard) => (
        <div className="space-y-5">
          <CounterGrid>
            <StatCard
              label={t('dashboard.reportsAwaitingReview')}
              value={dashboard.counters.reportsAwaitingReview ?? 0}
              tone="warning"
              icon={<DocumentTextIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.reportsUnderReview')}
              value={dashboard.counters.reportsUnderReview ?? 0}
              tone="info"
              icon={<DocumentTextIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.activeInvestigations')}
              value={dashboard.counters.activeInvestigations ?? 0}
              tone="progress"
              icon={<MagnifyingGlassIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.myInvestigations')}
              value={dashboard.counters.myInvestigations ?? 0}
              tone="success"
              icon={<MagnifyingGlassIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.openInvestigations')}
              value={dashboard.counters.openInvestigations ?? 0}
              tone="info"
              icon={<MagnifyingGlassIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.suspectsInCustody')}
              value={dashboard.counters.suspectsInCustody ?? 0}
              tone="danger"
              icon={<BriefcaseIcon className="h-5 w-5" />}
            />
          </CounterGrid>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <Card title={t('dashboard.reportsByCategory')}>
              <BarChartCard
                data={toChartData(dashboard.breakdowns.reportsByCategory, (v) =>
                  label('reportCategory', v),
                )}
                emptyLabel={t('common.noResults')}
              />
            </Card>
            <Card title={t('dashboard.investigationsByStatus')}>
              <PieChartCard
                data={toChartData(dashboard.breakdowns.investigationsByStatus, (v) =>
                  label('investigationStatus', v),
                )}
                emptyLabel={t('common.noResults')}
              />
            </Card>
          </div>

          <PendingReportsCard />
        </div>
      )}
    </DashboardShell>
  );
}

/** The intake queue: reports the police have not acted on yet. */
function PendingReportsCard() {
  const { t, label, language } = useI18n();
  const load = useCallback(
    () => reportService.search({ status: 'SUBMITTED', page: 0, size: 5, sort: 'createdAt,desc' }),
    [],
  );
  const { data, loading } = useAsync(load);

  const columns: Column<Report>[] = [
    {
      key: 'reference',
      header: t('common.reference'),
      render: (row) => (
        <Link to={`/reports/${row.id}`} className="font-medium text-brand-700 hover:underline">
          {row.reference}
        </Link>
      ),
    },
    { key: 'title', header: t('common.title'), render: (row) => row.title },
    {
      key: 'category',
      header: t('common.category'),
      hideOnMobile: true,
      render: (row) => label('reportCategory', row.category),
    },
    {
      key: 'created',
      header: t('common.createdAt'),
      hideOnMobile: true,
      render: (row) => formatDate(row.createdAt, language),
    },
  ];

  return (
    <Card
      title={t('dashboard.reportsAwaitingReview')}
      padded={false}
      actions={
        <Link to="/reports" className="text-sm font-medium text-brand-700">
          {t('action.viewAll')}
        </Link>
      }
    >
      <Table
        columns={columns}
        rows={data?.content ?? []}
        rowKey={(row) => row.id}
        loading={loading}
        loadingLabel={t('common.loading')}
        empty={<EmptyState title={t('reports.empty')} />}
      />
    </Card>
  );
}

// --- JUDICIAL ---------------------------------------------------------

function JudicialDashboard() {
  const { t, label } = useI18n();
  const load = useCallback(() => dashboardService.judicial(), []);
  const { data, loading, error, reload } = useAsync(load);

  return (
    <DashboardShell data={data} loading={loading} error={error} reload={reload}>
      {(dashboard) => (
        <div className="space-y-5">
          <CounterGrid>
            <StatCard
              label={t('dashboard.myCases')}
              value={dashboard.counters.myCases ?? 0}
              tone="progress"
              icon={<BuildingLibraryIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.casesFiled')}
              value={dashboard.counters.casesFiled ?? 0}
              tone="info"
              icon={<BuildingLibraryIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.upcomingHearings')}
              value={dashboard.counters.upcomingHearings ?? 0}
              tone="warning"
              icon={<ClipboardDocumentListIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.casesDecided')}
              value={dashboard.counters.casesDecided ?? 0}
              tone="success"
              icon={<BuildingLibraryIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.casesScheduled')}
              value={dashboard.counters.casesScheduled ?? 0}
              tone="progress"
              icon={<ClipboardDocumentListIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.investigationsAwaitingTransfer')}
              value={dashboard.counters.investigationsAwaitingTransfer ?? 0}
              tone="neutral"
              icon={<MagnifyingGlassIcon className="h-5 w-5" />}
            />
          </CounterGrid>

          <Card title={t('dashboard.casesByStatus')}>
            <BarChartCard
              data={toChartData(dashboard.breakdowns.casesByStatus, (v) => label('caseStatus', v))}
              emptyLabel={t('common.noResults')}
            />
          </Card>
        </div>
      )}
    </DashboardShell>
  );
}

// --- PRISON -----------------------------------------------------------

function PrisonDashboard() {
  const { t, label } = useI18n();
  const load = useCallback(() => dashboardService.prison(), []);
  const { data, loading, error, reload } = useAsync(load);

  return (
    <DashboardShell data={data} loading={loading} error={error} reload={reload}>
      {(dashboard) => (
        <div className="space-y-5">
          <CounterGrid>
            <StatCard
              label={t('dashboard.incarcerated')}
              value={dashboard.counters.incarcerated ?? 0}
              tone="progress"
              icon={<BriefcaseIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.onParole')}
              value={dashboard.counters.onParole ?? 0}
              tone="warning"
              icon={<BriefcaseIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.released')}
              value={dashboard.counters.released ?? 0}
              tone="success"
              icon={<BriefcaseIcon className="h-5 w-5" />}
            />
            <StatCard
              label={t('dashboard.totalRecords')}
              value={dashboard.counters.totalRecords ?? 0}
              tone="neutral"
              icon={<ClipboardDocumentListIcon className="h-5 w-5" />}
            />
          </CounterGrid>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <Card title={t('dashboard.occupancyByFacility')}>
              <BarChartCard
                data={toChartData(dashboard.breakdowns.occupancyByFacility, (v) => v)}
                emptyLabel={t('common.noResults')}
              />
            </Card>
            <Card title={t('dashboard.prisonersByStatus')}>
              <PieChartCard
                data={toChartData(dashboard.breakdowns.prisonersByStatus, (v) =>
                  label('prisonerStatus', v),
                )}
                emptyLabel={t('common.noResults')}
              />
            </Card>
          </div>

          <UpcomingReleasesCard />
        </div>
      )}
    </DashboardShell>
  );
}

/**
 * Releases due in the next thirty days. The API has no date-window filter, so the
 * incarcerated population is fetched and narrowed here; the page size is capped
 * because this is a summary card, not the roll.
 */
function UpcomingReleasesCard() {
  const { t, label, language } = useI18n();
  const load = useCallback(
    () => prisonerService.list({ status: 'INCARCERATED', page: 0, size: 100 }),
    [],
  );
  const { data, loading } = useAsync(load);

  const horizon = new Date();
  horizon.setDate(horizon.getDate() + 30);

  const upcoming = (data?.content ?? [])
    .filter((prisoner) => {
      if (!prisoner.sentenceEnd) return false;
      const end = new Date(prisoner.sentenceEnd);
      return end >= new Date(new Date().toDateString()) && end <= horizon;
    })
    .sort((a, b) => (a.sentenceEnd ?? '').localeCompare(b.sentenceEnd ?? ''));

  const columns: Column<Prisoner>[] = [
    {
      key: 'reference',
      header: t('common.reference'),
      render: (row) => (
        <Link to={`/prisoners/${row.id}`} className="font-medium text-brand-700 hover:underline">
          {row.reference}
        </Link>
      ),
    },
    {
      key: 'name',
      header: t('common.name'),
      render: (row) => `${row.firstName} ${row.lastName}`,
    },
    {
      key: 'facility',
      header: t('prisoners.facility'),
      hideOnMobile: true,
      render: (row) => row.facility,
    },
    {
      key: 'end',
      header: t('prisoners.sentenceEnd'),
      render: (row) => formatDate(row.sentenceEnd, language),
    },
    {
      key: 'status',
      header: t('common.status'),
      hideOnMobile: true,
      render: (row) => (
        <Badge tone={PRISONER_STATUS_TONE[row.status]}>{label('prisonerStatus', row.status)}</Badge>
      ),
    },
  ];

  return (
    <Card title={t('prisoners.upcomingReleases')} padded={false}>
      <Table
        columns={columns}
        rows={upcoming}
        rowKey={(row) => row.id}
        loading={loading}
        loadingLabel={t('common.loading')}
        empty={<EmptyState title={t('prisoners.noUpcomingReleases')} />}
      />
    </Card>
  );
}

// --- CITIZEN ----------------------------------------------------------

function CitizenDashboard() {
  const { t, label, language } = useI18n();
  const load = useCallback(() => reportService.list({ page: 0, size: 100, sort: 'createdAt,desc' }), []);
  const { data, loading, error, reload } = useAsync(load);

  const reports = data?.content ?? [];
  const count = (predicate: (report: Report) => boolean) => reports.filter(predicate).length;

  const columns: Column<Report>[] = [
    {
      key: 'reference',
      header: t('common.reference'),
      render: (row) => (
        <Link to={`/reports/${row.id}`} className="font-medium text-brand-700 hover:underline">
          {row.reference}
        </Link>
      ),
    },
    { key: 'title', header: t('common.title'), render: (row) => row.title },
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
  ];

  return (
    <>
      <PageHeader
        title={t('dashboard.title')}
        actions={
          <Link to="/reports/new">
            <Button icon={<DocumentTextIcon className="h-4 w-4" />}>{t('reports.new')}</Button>
          </Link>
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

      <div className="space-y-5">
        <CounterGrid>
          <StatCard label={t('dashboard.myTotal')} value={reports.length} tone="info" />
          <StatCard
            label={t('dashboard.myPending')}
            value={count((r) => r.status === 'SUBMITTED' || r.status === 'UNDER_REVIEW')}
            tone="warning"
          />
          <StatCard
            label={t('dashboard.myInvestigated')}
            value={count((r) => r.status === 'IN_INVESTIGATION')}
            tone="progress"
          />
          <StatCard
            label={t('dashboard.myClosed')}
            value={count((r) => r.status === 'CLOSED' || r.status === 'REJECTED')}
            tone="success"
          />
        </CounterGrid>

        <Card title={t('reports.mine')} padded={false}>
          <Table
            columns={columns}
            rows={reports.slice(0, 10)}
            rowKey={(row) => row.id}
            loading={loading}
            loadingLabel={t('common.loading')}
            empty={
              <EmptyState
                title={t('reports.emptyCitizen')}
                description={t('reports.emptyHint')}
                action={
                  <Link to="/reports/new">
                    <Button size="sm">{t('reports.new')}</Button>
                  </Link>
                }
              />
            }
          />
        </Card>
      </div>
    </>
  );
}
