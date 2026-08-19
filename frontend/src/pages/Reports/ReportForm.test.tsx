import { describe, expect, it, vi, beforeEach } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import ReportForm from './ReportForm';
import { authService, reportService } from '@/services';
import { renderWithProviders, signIn, makeUser } from '@/test/utils';
import type { Report } from '@/types';

vi.mock('@/services', async () => {
  const actual = await vi.importActual<typeof import('@/services')>('@/services');
  return {
    ...actual,
    authService: { ...actual.authService, me: vi.fn() },
    reportService: { ...actual.reportService, create: vi.fn() },
  };
});

const mockedAuth = vi.mocked(authService);
const mockedReports = vi.mocked(reportService);

function createdReport(): Report {
  return {
    id: 'new-id',
    reference: 'RPT-2026-001000',
    citizenId: '11111111-0000-4000-a000-000000000001',
    category: 'THEFT',
    title: 'Stolen bicycle from the library',
    description: 'x'.repeat(40),
    location: 'Main Street 12',
    dateIncident: '2026-08-18T09:00:00Z',
    status: 'SUBMITTED',
    createdAt: '2026-08-19T09:00:00Z',
    updatedAt: '2026-08-19T09:00:00Z',
  };
}

async function fillValidForm(user: ReturnType<typeof userEvent.setup>) {
  await user.selectOptions(screen.getByLabelText(/category/i), 'THEFT');
  await user.type(screen.getByLabelText(/^title/i), 'Stolen bicycle from the library');
  await user.type(screen.getByLabelText(/^description/i), 'x'.repeat(40));
  await user.type(screen.getByLabelText(/^location/i), 'Main Street 12');
}

describe('ReportForm', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    signIn(['CITIZEN']);
    mockedAuth.me.mockResolvedValue(makeUser({ roles: ['CITIZEN'] }));
  });

  it('renders every field a report needs', () => {
    renderWithProviders(<ReportForm />);

    expect(screen.getByLabelText(/category/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/^title/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/^description/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/^location/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/date of the incident/i)).toBeInTheDocument();
  });

  it('blocks an empty submission and never calls the API', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ReportForm />);

    await user.click(screen.getByRole('button', { name: /submit/i }));

    expect(await screen.findAllByText(/this field is required/i)).not.toHaveLength(0);
    expect(mockedReports.create).not.toHaveBeenCalled();
  });

  it('enforces the minimum lengths on the title and the description', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ReportForm />);

    await user.selectOptions(screen.getByLabelText(/category/i), 'THEFT');
    await user.type(screen.getByLabelText(/^title/i), 'short');
    await user.type(screen.getByLabelText(/^description/i), 'too short');
    await user.type(screen.getByLabelText(/^location/i), 'Somewhere');
    await user.click(screen.getByRole('button', { name: /submit/i }));

    expect(await screen.findByText(/at least 10 characters/i)).toBeInTheDocument();
    expect(screen.getByText(/at least 30 characters/i)).toBeInTheDocument();
    expect(mockedReports.create).not.toHaveBeenCalled();
  });

  it('rejects an incident dated in the future', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ReportForm />);

    await fillValidForm(user);

    const dateField = screen.getByLabelText(/date of the incident/i);
    await user.clear(dateField);
    await user.type(dateField, '2099-01-01T10:00');
    await user.click(screen.getByRole('button', { name: /submit/i }));

    expect(await screen.findByText(/cannot be in the future/i)).toBeInTheDocument();
    expect(mockedReports.create).not.toHaveBeenCalled();
  });

  it('sends a valid report to the API without any author field', async () => {
    const user = userEvent.setup();
    mockedReports.create.mockResolvedValue(createdReport());

    renderWithProviders(<ReportForm />);
    await fillValidForm(user);
    await user.click(screen.getByRole('button', { name: /submit/i }));

    await waitFor(() => expect(mockedReports.create).toHaveBeenCalledTimes(1));

    const payload = mockedReports.create.mock.calls[0][0];
    expect(payload.category).toBe('THEFT');
    expect(payload.title).toBe('Stolen bicycle from the library');
    expect(payload.location).toBe('Main Street 12');
    // The filing citizen comes from the token, never from the form.
    expect(payload).not.toHaveProperty('citizenId');
  });

  it("surfaces the server's per-field messages when it rejects the payload", async () => {
    const user = userEvent.setup();
    mockedReports.create.mockRejectedValue(
      Object.assign(new Error('bad request'), {
        isAxiosError: true,
        response: {
          status: 400,
          data: {
            message: 'Request validation failed',
            details: [{ field: 'title', message: 'A title is required' }],
          },
        },
      }),
    );

    renderWithProviders(<ReportForm />);
    await fillValidForm(user);
    await user.click(screen.getByRole('button', { name: /submit/i }));

    expect(await screen.findByText('A title is required')).toBeInTheDocument();
    expect(screen.getByText('Request validation failed')).toBeInTheDocument();
  });
});
