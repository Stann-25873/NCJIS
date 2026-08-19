import { describe, expect, it, vi, beforeEach } from 'vitest';
import { screen } from '@testing-library/react';
import Dashboard from './Dashboard';
import { auditService, authService, dashboardService, prisonerService, reportService } from '@/services';
import { renderWithProviders, signIn, makeUser } from '@/test/utils';
import type { Dashboard as DashboardData, PageResponse } from '@/types';

vi.mock('@/services', async () => {
  const actual = await vi.importActual<typeof import('@/services')>('@/services');
  return {
    ...actual,
    authService: { ...actual.authService, me: vi.fn() },
    dashboardService: {
      superAdmin: vi.fn(),
      police: vi.fn(),
      judicial: vi.fn(),
      prison: vi.fn(),
    },
    auditService: { list: vi.fn() },
    reportService: { ...actual.reportService, list: vi.fn(), search: vi.fn() },
    prisonerService: { ...actual.prisonerService, list: vi.fn() },
  };
});

const mockedAuth = vi.mocked(authService);
const mockedDashboard = vi.mocked(dashboardService);
const mockedAudit = vi.mocked(auditService);
const mockedReports = vi.mocked(reportService);
const mockedPrisoners = vi.mocked(prisonerService);

function emptyPage<T>(): PageResponse<T> {
  return { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true };
}

function dashboardData(overrides: Partial<DashboardData> = {}): DashboardData {
  return {
    scope: 'SUPER_ADMIN',
    generatedAt: '2026-08-19T00:00:00Z',
    counters: {},
    breakdowns: {},
    ...overrides,
  };
}

describe('Dashboard', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    mockedAudit.list.mockResolvedValue(emptyPage());
    mockedReports.list.mockResolvedValue(emptyPage());
    mockedReports.search.mockResolvedValue(emptyPage());
    mockedPrisoners.list.mockResolvedValue(emptyPage());
  });

  it('shows the administrator dashboard with its counters', async () => {
    const user = makeUser({ roles: ['SUPER_ADMIN'] });
    signIn(['SUPER_ADMIN']);
    mockedAuth.me.mockResolvedValue(user);
    mockedDashboard.superAdmin.mockResolvedValue(
      dashboardData({
        counters: { users: 14, reports: 5, investigations: 3, cases: 2, prisoners: 2 },
        breakdowns: { reportsByStatus: { SUBMITTED: 1, IN_INVESTIGATION: 4 } },
      }),
    );

    renderWithProviders(<Dashboard />);

    expect(await screen.findByText('14')).toBeInTheDocument();
    expect(screen.getByText('Users')).toBeInTheDocument();
    expect(mockedDashboard.superAdmin).toHaveBeenCalled();
    // A police officer's dashboard must not be fetched for an administrator.
    expect(mockedDashboard.police).not.toHaveBeenCalled();
  });

  it('shows the police dashboard for a police officer', async () => {
    const user = makeUser({ roles: ['POLICE_OFFICER'] });
    signIn(['POLICE_OFFICER']);
    mockedAuth.me.mockResolvedValue(user);
    mockedDashboard.police.mockResolvedValue(
      dashboardData({
        scope: 'POLICE',
        counters: { reportsAwaitingReview: 7, activeInvestigations: 2 },
      }),
    );

    renderWithProviders(<Dashboard />);

    expect(await screen.findByText('7')).toBeInTheDocument();
    expect(mockedDashboard.police).toHaveBeenCalled();
    expect(mockedDashboard.superAdmin).not.toHaveBeenCalled();
  });

  it('shows the judicial dashboard for a judge', async () => {
    const user = makeUser({ roles: ['JUDGE'] });
    signIn(['JUDGE']);
    mockedAuth.me.mockResolvedValue(user);
    mockedDashboard.judicial.mockResolvedValue(
      dashboardData({ scope: 'JUDICIAL', counters: { myCases: 3, upcomingHearings: 1 } }),
    );

    renderWithProviders(<Dashboard />);

    expect(await screen.findByText('My cases')).toBeInTheDocument();
    expect(mockedDashboard.judicial).toHaveBeenCalled();
  });

  it('shows the prison dashboard for a prison administrator', async () => {
    const user = makeUser({ roles: ['PRISON_ADMIN'] });
    signIn(['PRISON_ADMIN']);
    mockedAuth.me.mockResolvedValue(user);
    mockedDashboard.prison.mockResolvedValue(
      dashboardData({ scope: 'PRISON', counters: { incarcerated: 12 } }),
    );

    renderWithProviders(<Dashboard />);

    expect(await screen.findByText('12')).toBeInTheDocument();
    expect(mockedDashboard.prison).toHaveBeenCalled();
  });

  it('shows the citizen dashboard, counting their own reports by status', async () => {
    const user = makeUser({ roles: ['CITIZEN'] });
    signIn(['CITIZEN']);
    mockedAuth.me.mockResolvedValue(user);
    mockedReports.list.mockResolvedValue({
      ...emptyPage(),
      totalElements: 2,
      content: [
        {
          id: 'r1',
          reference: 'RPT-2026-000001',
          citizenId: user.id,
          category: 'THEFT',
          title: 'Stolen bicycle',
          description: 'x',
          location: 'y',
          dateIncident: '2026-08-01T00:00:00Z',
          status: 'SUBMITTED',
          createdAt: '2026-08-01T00:00:00Z',
          updatedAt: '2026-08-01T00:00:00Z',
        },
        {
          id: 'r2',
          reference: 'RPT-2026-000002',
          citizenId: user.id,
          category: 'FRAUD',
          title: 'Card fraud',
          description: 'x',
          location: 'y',
          dateIncident: '2026-08-02T00:00:00Z',
          status: 'IN_INVESTIGATION',
          createdAt: '2026-08-02T00:00:00Z',
          updatedAt: '2026-08-02T00:00:00Z',
        },
      ],
    });

    renderWithProviders(<Dashboard />);

    expect(await screen.findByText('Stolen bicycle')).toBeInTheDocument();
    expect(screen.getByText('Card fraud')).toBeInTheDocument();
    // A citizen never reaches the aggregate dashboards.
    expect(mockedDashboard.superAdmin).not.toHaveBeenCalled();
    expect(mockedDashboard.police).not.toHaveBeenCalled();
  });

  it('reports a failure and offers to retry when the API is unreachable', async () => {
    const user = makeUser({ roles: ['SUPER_ADMIN'] });
    signIn(['SUPER_ADMIN']);
    mockedAuth.me.mockResolvedValue(user);
    mockedDashboard.superAdmin.mockRejectedValue(
      Object.assign(new Error('down'), { isAxiosError: true, response: undefined }),
    );

    renderWithProviders(<Dashboard />);

    expect(await screen.findByText(/cannot reach the server/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /retry/i })).toBeInTheDocument();
  });
});
