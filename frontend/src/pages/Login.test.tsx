import { describe, expect, it, vi, beforeEach } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import Login from './Login';
import { authService } from '@/services';
import { TOKEN_KEY, USER_KEY } from '@/services/api';
import { makeUser, renderWithProviders } from '@/test/utils';

vi.mock('@/services', async () => {
  const actual = await vi.importActual<typeof import('@/services')>('@/services');
  return {
    ...actual,
    authService: {
      login: vi.fn(),
      register: vi.fn(),
      me: vi.fn(),
      logout: vi.fn(),
      changePassword: vi.fn(),
    },
  };
});

const mockedAuth = vi.mocked(authService);

describe('Login', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('renders the sign-in form', () => {
    renderWithProviders(<Login />);

    expect(screen.getByLabelText(/email address/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/^password/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /sign in/i })).toBeInTheDocument();
  });

  it('refuses to submit an empty form and does not call the API', async () => {
    const user = userEvent.setup();
    renderWithProviders(<Login />);

    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findAllByText(/this field is required/i)).toHaveLength(2);
    expect(mockedAuth.login).not.toHaveBeenCalled();
  });

  it('rejects a malformed email before reaching the API', async () => {
    const user = userEvent.setup();
    renderWithProviders(<Login />);

    await user.type(screen.getByLabelText(/email address/i), 'not-an-email');
    await user.type(screen.getByLabelText(/^password/i), 'Passw0rd!');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText(/enter a valid email address/i)).toBeInTheDocument();
    expect(mockedAuth.login).not.toHaveBeenCalled();
  });

  it('submits the credentials and stores the session on success', async () => {
    const user = userEvent.setup();
    const account = makeUser({ email: 'citizen@ncjis.local', roles: ['CITIZEN'] });
    mockedAuth.login.mockResolvedValue({
      token: 'jwt-token',
      tokenType: 'Bearer',
      expiresIn: 86400,
      user: account,
    });

    renderWithProviders(<Login />);

    await user.type(screen.getByLabelText(/email address/i), 'citizen@ncjis.local');
    await user.type(screen.getByLabelText(/^password/i), 'Citizen@2024');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() =>
      expect(mockedAuth.login).toHaveBeenCalledWith({
        email: 'citizen@ncjis.local',
        password: 'Citizen@2024',
      }),
    );

    await waitFor(() => expect(localStorage.getItem(TOKEN_KEY)).toBe('jwt-token'));
    expect(JSON.parse(localStorage.getItem(USER_KEY)!).email).toBe('citizen@ncjis.local');
  });

  it("shows the server's message and stores nothing when the credentials are wrong", async () => {
    const user = userEvent.setup();
    mockedAuth.login.mockRejectedValue(
      Object.assign(new Error('rejected'), {
        isAxiosError: true,
        response: { status: 401, data: { message: 'Invalid email or password' } },
      }),
    );

    renderWithProviders(<Login />);

    await user.type(screen.getByLabelText(/email address/i), 'citizen@ncjis.local');
    await user.type(screen.getByLabelText(/^password/i), 'wrong-password');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText('Invalid email or password')).toBeInTheDocument();
    expect(localStorage.getItem(TOKEN_KEY)).toBeNull();
  });

  it('offers the demo accounts and fills the form when one is chosen', async () => {
    const user = userEvent.setup();
    renderWithProviders(<Login />);

    await user.click(screen.getByRole('button', { name: /citizen.*citizen@ncjis\.local/is }));

    expect(screen.getByLabelText(/email address/i)).toHaveValue('citizen@ncjis.local');
    expect(screen.getByLabelText(/^password/i)).toHaveValue('Citizen@2024');
  });

  it('renders in French when that is the chosen language', () => {
    renderWithProviders(<Login />, { language: 'fr' });

    expect(screen.getByLabelText(/adresse e-mail/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /se connecter/i })).toBeInTheDocument();
  });
});
