import { render } from '@testing-library/react';
import type { RenderOptions } from '@testing-library/react';
import type { ReactElement, ReactNode } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '@/context/AuthContext';
import { LanguageProvider } from '@/i18n/LanguageContext';
import { TOKEN_KEY, USER_KEY } from '@/services/api';
import type { RoleCode, User } from '@/types';

/**
 * Test helpers.
 *
 * Components here are wrapped in the same providers as the real application, so a
 * test exercises the code paths a user actually hits rather than an artificial
 * bare-component variant.
 */

export function makeUser(overrides: Partial<User> = {}): User {
  return {
    id: '11111111-0000-4000-a000-000000000001',
    email: 'test@ncjis.local',
    firstName: 'Test',
    lastName: 'User',
    fullName: 'Test User',
    enabled: true,
    roles: ['CITIZEN'],
    createdAt: '2026-08-01T10:00:00Z',
    updatedAt: '2026-08-01T10:00:00Z',
    ...overrides,
  };
}

/** Puts a signed-in user in localStorage, the way a real login would. */
export function signIn(roles: RoleCode[] = ['CITIZEN'], overrides: Partial<User> = {}): User {
  const user = makeUser({ roles, ...overrides });
  localStorage.setItem(TOKEN_KEY, 'test-token');
  localStorage.setItem(USER_KEY, JSON.stringify(user));
  return user;
}

interface Options extends Omit<RenderOptions, 'wrapper'> {
  route?: string;
  language?: 'fr' | 'en';
}

export function renderWithProviders(ui: ReactElement, options: Options = {}) {
  const { route = '/', language = 'en', ...rest } = options;

  // Tests assert on English copy: it keeps the expectations readable for anyone
  // reading them, and the French bundle is covered by its own key-parity test.
  localStorage.setItem('ncjis.language', language);

  function Wrapper({ children }: { children: ReactNode }) {
    return (
      <LanguageProvider>
        <AuthProvider>
          <MemoryRouter initialEntries={[route]}>{children}</MemoryRouter>
        </AuthProvider>
      </LanguageProvider>
    );
  }

  return render(ui, { wrapper: Wrapper, ...rest });
}
