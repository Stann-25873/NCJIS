import { describe, expect, it, vi, beforeEach } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { RequireAuth, RequireRole } from './AppLayout';
import { Sidebar } from './Sidebar';
import { authService } from '@/services';
import { renderWithProviders, signIn, makeUser } from '@/test/utils';

vi.mock('@/services', async () => {
  const actual = await vi.importActual<typeof import('@/services')>('@/services');
  return {
    ...actual,
    authService: { ...actual.authService, me: vi.fn(), logout: vi.fn() },
  };
});

const mockedAuth = vi.mocked(authService);

function Protected() {
  return <p>protected content</p>;
}

function LoginStub() {
  return <p>login page</p>;
}

function routes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginStub />} />
      <Route element={<RequireAuth />}>
        <Route path="/" element={<Protected />} />
      </Route>
    </Routes>
  );
}

describe('RequireAuth', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('redirects an unauthenticated visitor to the login page', async () => {
    renderWithProviders(routes(), { route: '/' });

    expect(await screen.findByText('login page')).toBeInTheDocument();
    expect(screen.queryByText('protected content')).not.toBeInTheDocument();
  });

  it('renders the page for an authenticated user', async () => {
    const user = signIn(['CITIZEN']);
    mockedAuth.me.mockResolvedValue(user);

    renderWithProviders(routes(), { route: '/' });

    expect(await screen.findByText('protected content')).toBeInTheDocument();
  });

  it('signs the user out when the stored token is no longer accepted', async () => {
    signIn(['CITIZEN']);
    mockedAuth.me.mockRejectedValue(new Error('401'));

    renderWithProviders(routes(), { route: '/' });

    expect(await screen.findByText('login page')).toBeInTheDocument();
  });
});

describe('RequireRole', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  function roleRoutes() {
    return (
      <Routes>
        <Route element={<RequireRole roles={['SUPER_ADMIN']} />}>
          <Route path="/" element={<Protected />} />
        </Route>
      </Routes>
    );
  }

  it('lets a permitted role through', async () => {
    const user = signIn(['SUPER_ADMIN']);
    mockedAuth.me.mockResolvedValue(user);

    renderWithProviders(roleRoutes(), { route: '/' });

    expect(await screen.findByText('protected content')).toBeInTheDocument();
  });

  it('shows a refusal instead of the page for a role without access', async () => {
    const user = signIn(['CITIZEN']);
    mockedAuth.me.mockResolvedValue(user);

    renderWithProviders(roleRoutes(), { route: '/' });

    expect(await screen.findByText(/not allowed/i)).toBeInTheDocument();
    expect(screen.queryByText('protected content')).not.toBeInTheDocument();
  });
});

describe('Sidebar', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('shows a citizen only the entries their role can use', async () => {
    const user = makeUser({ roles: ['CITIZEN'] });
    signIn(['CITIZEN']);
    mockedAuth.me.mockResolvedValue(user);

    renderWithProviders(<Sidebar open onClose={() => {}} />);

    await waitFor(() => expect(screen.getAllByText('Dashboard').length).toBeGreaterThan(0));
    expect(screen.getAllByText('My reports').length).toBeGreaterThan(0);
    // Nothing from the police, judicial, prison or administration modules.
    expect(screen.queryByText('Investigations')).not.toBeInTheDocument();
    expect(screen.queryByText('Cases')).not.toBeInTheDocument();
    expect(screen.queryByText('Audit logs')).not.toBeInTheDocument();
    expect(screen.queryByText('Users')).not.toBeInTheDocument();
  });

  it('shows an administrator every module', async () => {
    const user = makeUser({ roles: ['SUPER_ADMIN'] });
    signIn(['SUPER_ADMIN']);
    mockedAuth.me.mockResolvedValue(user);

    renderWithProviders(<Sidebar open onClose={() => {}} />);

    await waitFor(() => expect(screen.getAllByText('Users').length).toBeGreaterThan(0));
    for (const entry of ['Reports', 'Investigations', 'Cases', 'Prisoners', 'Audit logs']) {
      expect(screen.getAllByText(entry).length).toBeGreaterThan(0);
    }
  });

  it('shows a prison officer the custody module and nothing judicial', async () => {
    const user = makeUser({ roles: ['PRISON_OFFICER'] });
    signIn(['PRISON_OFFICER']);
    mockedAuth.me.mockResolvedValue(user);

    renderWithProviders(<Sidebar open onClose={() => {}} />);

    await waitFor(() => expect(screen.getAllByText('Prisoners').length).toBeGreaterThan(0));
    expect(screen.queryByText('Cases')).not.toBeInTheDocument();
    expect(screen.queryByText('Investigations')).not.toBeInTheDocument();
  });
});
