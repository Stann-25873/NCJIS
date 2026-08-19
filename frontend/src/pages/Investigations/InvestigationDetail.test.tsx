import { describe, expect, it, vi, beforeEach } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import InvestigationDetail from './InvestigationDetail';
import { authService, investigationService, userService } from '@/services';
import { renderWithProviders, signIn, makeUser } from '@/test/utils';
import type { Investigation, RoleCode } from '@/types';

vi.mock('@/services', async () => {
  const actual = await vi.importActual<typeof import('@/services')>('@/services');
  return {
    ...actual,
    authService: { ...actual.authService, me: vi.fn() },
    userService: { ...actual.userService, byRole: vi.fn() },
    investigationService: {
      get: vi.fn(),
      participants: vi.fn(),
      suspects: vi.fn(),
      victims: vi.fn(),
      witnesses: vi.fn(),
      evidence: vi.fn(),
      interrogations: vi.fn(),
      addSuspect: vi.fn(),
      addParticipant: vi.fn(),
      addEvidence: vi.fn(),
      addInterrogation: vi.fn(),
      addVictim: vi.fn(),
      addWitness: vi.fn(),
      assign: vi.fn(),
      update: vi.fn(),
      transfer: vi.fn(),
      create: vi.fn(),
      list: vi.fn(),
    },
  };
});

const mockedAuth = vi.mocked(authService);
const mockedInvestigations = vi.mocked(investigationService);
const mockedUsers = vi.mocked(userService);

const INVESTIGATION_ID = '33333333-0000-4000-a000-000000000001';

function investigation(overrides: Partial<Investigation> = {}): Investigation {
  return {
    id: INVESTIGATION_ID,
    reference: 'INV-2026-000001',
    reportId: '22222222-0000-4000-a000-000000000001',
    reportReference: 'RPT-2026-000001',
    openedById: 'officer',
    title: 'Market motorcycle theft',
    summary: 'Third theft this month',
    status: 'IN_PROGRESS',
    openedAt: '2026-08-01T09:00:00Z',
    participantCount: 1,
    suspectCount: 2,
    evidenceCount: 1,
    createdAt: '2026-08-01T09:00:00Z',
    updatedAt: '2026-08-02T09:00:00Z',
    ...overrides,
  };
}

function renderDetail(roles: RoleCode[]) {
  signIn(roles);
  mockedAuth.me.mockResolvedValue(makeUser({ roles }));

  return renderWithProviders(
    <Routes>
      <Route path="/investigations/:id" element={<InvestigationDetail />} />
    </Routes>,
    { route: `/investigations/${INVESTIGATION_ID}` },
  );
}

describe('InvestigationDetail', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    mockedInvestigations.get.mockResolvedValue(investigation());
    mockedInvestigations.participants.mockResolvedValue([]);
    mockedInvestigations.suspects.mockResolvedValue([]);
    mockedInvestigations.victims.mockResolvedValue([]);
    mockedInvestigations.witnesses.mockResolvedValue([]);
    mockedInvestigations.evidence.mockResolvedValue([]);
    mockedInvestigations.interrogations.mockResolvedValue([]);
    mockedUsers.byRole.mockResolvedValue([]);
  });

  it('displays the investigation and its tabs', async () => {
    renderDetail(['POLICE_OFFICER']);

    expect(
      await screen.findByRole('heading', { name: /INV-2026-000001/ }),
    ).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /suspects/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /evidence/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /interrogations/i })).toBeInTheDocument();
  });

  it('lets a police officer record a suspect', async () => {
    const user = userEvent.setup();
    renderDetail(['POLICE_OFFICER']);

    await user.click(await screen.findByRole('tab', { name: /suspects/i }));
    const addButton = await screen.findByRole('button', { name: /record a suspect/i });

    mockedInvestigations.addSuspect.mockResolvedValue({
      id: 's1',
      investigationId: INVESTIGATION_ID,
      firstName: 'Alain',
      lastName: 'Kemajou',
      createdAt: '2026-08-19T09:00:00Z',
    });

    await user.click(addButton);
    await user.type(screen.getByLabelText(/first name/i), 'Alain');
    await user.type(screen.getByLabelText(/last name/i), 'Kemajou');
    await user.click(screen.getByRole('button', { name: /^add$/i }));

    await waitFor(() =>
      expect(mockedInvestigations.addSuspect).toHaveBeenCalledWith(
        INVESTIGATION_ID,
        expect.objectContaining({ firstName: 'Alain', lastName: 'Kemajou' }),
      ),
    );
  });

  it('does not offer a judge any way to alter the police file', async () => {
    const user = userEvent.setup();
    renderDetail(['JUDGE']);

    await user.click(await screen.findByRole('tab', { name: /suspects/i }));

    await waitFor(() => expect(mockedInvestigations.suspects).toHaveBeenCalled());
    expect(screen.queryByRole('button', { name: /record a suspect/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /transfer/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /assign/i })).not.toBeInTheDocument();
  });

  it('offers transfer to a police officer', async () => {
    renderDetail(['POLICE_OFFICER']);

    expect(
      await screen.findByRole('button', { name: /transfer to the judiciary/i }),
    ).toBeInTheDocument();
  });

  it('does not offer transfer to an investigator', async () => {
    renderDetail(['INVESTIGATOR']);

    await screen.findByRole('tab', { name: /suspects/i });
    expect(
      screen.queryByRole('button', { name: /transfer to the judiciary/i }),
    ).not.toBeInTheDocument();
  });

  it('closes the file for editing once it has been transferred', async () => {
    const user = userEvent.setup();
    mockedInvestigations.get.mockResolvedValue(
      investigation({ status: 'TRANSFERRED', caseId: 'case-1' }),
    );

    renderDetail(['POLICE_OFFICER']);

    await user.click(await screen.findByRole('tab', { name: /suspects/i }));

    await waitFor(() => expect(mockedInvestigations.suspects).toHaveBeenCalled());
    expect(screen.queryByRole('button', { name: /record a suspect/i })).not.toBeInTheDocument();
    expect(
      screen.queryByRole('button', { name: /transfer to the judiciary/i }),
    ).not.toBeInTheDocument();
  });

  it('reports a load failure with a retry', async () => {
    mockedInvestigations.get.mockRejectedValue(
      Object.assign(new Error('nope'), {
        isAxiosError: true,
        response: { status: 403, data: { message: 'You are not assigned to this investigation' } },
      }),
    );

    renderDetail(['INVESTIGATOR']);

    expect(
      await screen.findByText('You are not assigned to this investigation'),
    ).toBeInTheDocument();
  });
});
