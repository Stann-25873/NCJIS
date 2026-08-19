import { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ShieldCheckIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { LANGUAGES } from '@/i18n/translations';
import { errorMessage } from '@/services/api';
import { Alert, Button, Input, cx } from '@/components/ui';
import { DEMO_ACCOUNTS, EMAIL_PATTERN } from '@/utils/constants';

export default function Login() {
  const { login, isAuthenticated, loading: authLoading } = useAuth();
  const { t, label, language, setLanguage } = useI18n();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState<{ email?: string; password?: string }>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (!authLoading && isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  const validate = () => {
    const next: typeof errors = {};
    if (!email.trim()) next.email = t('validation.required');
    else if (!EMAIL_PATTERN.test(email.trim())) next.email = t('validation.email');
    if (!password) next.password = t('validation.required');
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setFormError(null);
    if (!validate()) return;

    setSubmitting(true);
    try {
      const user = await login({ email: email.trim(), password });
      toast.success(t('auth.loginSuccess', user.firstName));
      // Send them where they were originally heading, if anywhere.
      const from = (location.state as { from?: string } | null)?.from;
      navigate(from && from !== '/login' ? from : '/', { replace: true });
    } catch (error) {
      setFormError(errorMessage(error, t('error.generic'), t('error.network')));
    } finally {
      setSubmitting(false);
    }
  };

  const useDemoAccount = (demoEmail: string, demoPassword: string) => {
    setEmail(demoEmail);
    setPassword(demoPassword);
    setErrors({});
    setFormError(null);
  };

  return (
    <div className="flex min-h-screen flex-col bg-slate-100 lg:flex-row">
      {/* Left panel: identity of the system. Hidden on small screens, where the
          form should be the only thing competing for attention. */}
      <div className="hidden flex-1 flex-col justify-center bg-slate-900 px-12 text-white lg:flex">
        <ShieldCheckIcon className="h-12 w-12 text-brand-400" />
        <h1 className="mt-6 text-3xl font-semibold">{t('app.name')}</h1>
        <p className="mt-2 max-w-md text-slate-300">{t('app.tagline')}</p>
        <p className="mt-8 max-w-md text-sm text-slate-400">
          {t('reports.emptyHint')}
        </p>
      </div>

      <div className="flex flex-1 items-center justify-center px-4 py-10">
        <div className="w-full max-w-md">
          <div className="mb-4 flex items-center justify-between">
            <div className="flex items-center gap-2 lg:hidden">
              <ShieldCheckIcon className="h-7 w-7 text-brand-600" />
              <span className="text-lg font-semibold text-slate-900">{t('app.name')}</span>
            </div>
            <div className="ml-auto flex overflow-hidden rounded-md ring-1 ring-slate-300 ring-inset">
              {LANGUAGES.map((code) => (
                <button
                  key={code}
                  type="button"
                  onClick={() => setLanguage(code)}
                  aria-pressed={language === code}
                  className={cx(
                    'px-2.5 py-1 text-xs font-semibold uppercase',
                    language === code ? 'bg-brand-600 text-white' : 'bg-white text-slate-600',
                  )}
                >
                  {code}
                </button>
              ))}
            </div>
          </div>

          <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
            <h2 className="text-xl font-semibold text-slate-900">{t('auth.login')}</h2>
            <p className="mt-1 text-sm text-slate-500">{t('auth.loginSubtitle')}</p>

            <form onSubmit={submit} noValidate className="mt-5 space-y-4">
              {formError && <Alert tone="danger">{formError}</Alert>}

              <Input
                label={t('auth.email')}
                type="email"
                autoComplete="username"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                error={errors.email}
                required
                autoFocus
              />

              <Input
                label={t('auth.password')}
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                error={errors.password}
                required
              />

              <Button type="submit" loading={submitting} className="w-full">
                {submitting ? t('auth.signingIn') : t('auth.login')}
              </Button>
            </form>

            <p className="mt-4 text-center text-sm text-slate-500">
              {t('auth.noAccount')}{' '}
              <button
                type="button"
                onClick={() => navigate('/register')}
                className="font-medium text-brand-700 hover:text-brand-800"
              >
                {t('auth.register')}
              </button>
            </p>
          </div>

          {/* Demo credentials are printed here on purpose: this is a local
              development build seeded with published accounts. */}
          <div className="mt-4 rounded-xl border border-slate-200 bg-white p-4">
            <p className="mb-2 text-xs font-semibold tracking-wide text-slate-500 uppercase">
              {t('auth.demoAccounts')}
            </p>
            <div className="grid grid-cols-1 gap-1 sm:grid-cols-2">
              {DEMO_ACCOUNTS.map((account) => (
                <button
                  key={account.email}
                  type="button"
                  onClick={() => useDemoAccount(account.email, account.password)}
                  className="rounded border border-slate-200 px-2 py-1.5 text-left text-xs hover:border-brand-300 hover:bg-brand-50"
                >
                  <span className="block font-medium text-slate-800">
                    {label('role', account.role)}
                  </span>
                  <span className="block truncate text-slate-500">{account.email}</span>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
