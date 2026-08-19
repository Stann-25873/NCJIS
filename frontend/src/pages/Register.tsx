import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ShieldCheckIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { errorMessage, fieldErrors } from '@/services/api';
import { Alert, Button, Input } from '@/components/ui';
import { EMAIL_PATTERN, PASSWORD_PATTERN } from '@/utils/constants';

/**
 * Self-service registration, which always creates a CITIZEN account. Staff accounts
 * are created by an administrator, so there is no role picker here.
 */
export default function Register() {
  const { register } = useAuth();
  const { t } = useI18n();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    email: '',
    password: '',
    confirmPassword: '',
    firstName: '',
    lastName: '',
    phone: '',
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const update = (field: keyof typeof form) => (event: React.ChangeEvent<HTMLInputElement>) =>
    setForm((previous) => ({ ...previous, [field]: event.target.value }));

  const validate = () => {
    const next: Record<string, string> = {};
    if (!form.email.trim()) next.email = t('validation.required');
    else if (!EMAIL_PATTERN.test(form.email.trim())) next.email = t('validation.email');

    if (!form.password) next.password = t('validation.required');
    else if (!PASSWORD_PATTERN.test(form.password)) next.password = t('validation.password');

    if (form.confirmPassword !== form.password) next.confirmPassword = t('auth.passwordMismatch');
    if (!form.firstName.trim()) next.firstName = t('validation.required');
    if (!form.lastName.trim()) next.lastName = t('validation.required');

    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setFormError(null);
    if (!validate()) return;

    setSubmitting(true);
    try {
      const user = await register({
        email: form.email.trim(),
        password: form.password,
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        phone: form.phone.trim() || undefined,
      });
      toast.success(t('auth.registerSuccess', user.firstName));
      navigate('/', { replace: true });
    } catch (error) {
      // The backend validates independently; surface its per-field messages so the
      // user sees the rule that actually applies rather than only our copy of it.
      setErrors((previous) => ({ ...previous, ...fieldErrors(error) }));
      setFormError(errorMessage(error, t('error.generic'), t('error.network')));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 px-4 py-10">
      <div className="w-full max-w-md">
        <div className="mb-4 flex items-center justify-center gap-2">
          <ShieldCheckIcon className="h-8 w-8 text-brand-600" />
          <span className="text-xl font-semibold text-slate-900">{t('app.name')}</span>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <h1 className="text-xl font-semibold text-slate-900">{t('auth.register')}</h1>
          <p className="mt-1 text-sm text-slate-500">{t('auth.registerSubtitle')}</p>

          <form onSubmit={submit} noValidate className="mt-5 space-y-4">
            {formError && <Alert tone="danger">{formError}</Alert>}

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Input
                label={t('auth.firstName')}
                value={form.firstName}
                onChange={update('firstName')}
                error={errors.firstName}
                required
                autoFocus
              />
              <Input
                label={t('auth.lastName')}
                value={form.lastName}
                onChange={update('lastName')}
                error={errors.lastName}
                required
              />
            </div>

            <Input
              label={t('auth.email')}
              type="email"
              autoComplete="username"
              value={form.email}
              onChange={update('email')}
              error={errors.email}
              required
            />

            <Input
              label={`${t('common.phone')} (${t('common.optional')})`}
              value={form.phone}
              onChange={update('phone')}
              error={errors.phone}
            />

            <Input
              label={t('auth.password')}
              type="password"
              autoComplete="new-password"
              value={form.password}
              onChange={update('password')}
              error={errors.password}
              hint={t('validation.password')}
              required
            />

            <Input
              label={t('auth.confirmPassword')}
              type="password"
              autoComplete="new-password"
              value={form.confirmPassword}
              onChange={update('confirmPassword')}
              error={errors.confirmPassword}
              required
            />

            <Button type="submit" loading={submitting} className="w-full">
              {t('auth.register')}
            </Button>
          </form>

          <p className="mt-4 text-center text-sm text-slate-500">
            {t('auth.haveAccount')}{' '}
            <Link to="/login" className="font-medium text-brand-700 hover:text-brand-800">
              {t('auth.login')}
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
