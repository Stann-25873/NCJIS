import { useState } from 'react';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { authService, userService } from '@/services';
import { errorMessage, fieldErrors } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  DetailGrid,
  DetailRow,
  Input,
  LoadingBlock,
} from '@/components/ui';
import { formatDateTime } from '@/utils/helpers';
import { PASSWORD_PATTERN, ROLE_TONE } from '@/utils/constants';

export default function Profile() {
  const { user, refreshUser } = useAuth();
  const { t, label, language } = useI18n();

  const [form, setForm] = useState({
    firstName: user?.firstName ?? '',
    lastName: user?.lastName ?? '',
    phone: user?.phone ?? '',
  });
  const [profileErrors, setProfileErrors] = useState<Record<string, string>>({});
  const [profileError, setProfileError] = useState<string | null>(null);
  const [savingProfile, setSavingProfile] = useState(false);

  const [passwords, setPasswords] = useState({ current: '', next: '', confirm: '' });
  const [passwordErrors, setPasswordErrors] = useState<Record<string, string>>({});
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [savingPassword, setSavingPassword] = useState(false);

  if (!user) return <LoadingBlock label={t('common.loading')} />;

  const saveProfile = async (event: React.FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (!form.firstName.trim()) next.firstName = t('validation.required');
    if (!form.lastName.trim()) next.lastName = t('validation.required');
    setProfileErrors(next);
    if (Object.keys(next).length > 0) return;

    setProfileError(null);
    setSavingProfile(true);
    try {
      await userService.update(user.id, {
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        phone: form.phone.trim() || undefined,
        badgeNumber: user.badgeNumber,
        enabled: user.enabled,
      });
      await refreshUser();
      toast.success(t('profile.updated'));
    } catch (error) {
      setProfileErrors((previous) => ({ ...previous, ...fieldErrors(error) }));
      setProfileError(errorMessage(error, t('error.saveFailed'), t('error.network')));
    } finally {
      setSavingProfile(false);
    }
  };

  const changePassword = async (event: React.FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (!passwords.current) next.current = t('validation.required');
    if (!PASSWORD_PATTERN.test(passwords.next)) next.next = t('validation.password');
    if (passwords.confirm !== passwords.next) next.confirm = t('auth.passwordMismatch');
    setPasswordErrors(next);
    if (Object.keys(next).length > 0) return;

    setPasswordError(null);
    setSavingPassword(true);
    try {
      await authService.changePassword({
        currentPassword: passwords.current,
        newPassword: passwords.next,
      });
      toast.success(t('auth.passwordChanged'));
      setPasswords({ current: '', next: '', confirm: '' });
    } catch (error) {
      setPasswordError(errorMessage(error, t('error.saveFailed'), t('error.network')));
    } finally {
      setSavingPassword(false);
    }
  };

  return (
    <>
      <PageHeader title={t('profile.title')} />

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <Card title={t('profile.title')}>
          <DetailGrid>
            <DetailRow label={t('common.email')}>{user.email}</DetailRow>
            <DetailRow label={t('users.badgeNumber')}>{user.badgeNumber ?? '—'}</DetailRow>
            <DetailRow label={t('common.createdAt')}>
              {formatDateTime(user.createdAt, language)}
            </DetailRow>
          </DetailGrid>

          <div className="mt-2 border-t border-slate-100 pt-3">
            <p className="text-xs font-medium text-slate-500">{t('profile.myRoles')}</p>
            <div className="mt-1.5 flex flex-wrap gap-1.5">
              {user.roles.map((role) => (
                <Badge key={role} tone={ROLE_TONE[role]}>
                  {label('role', role)}
                </Badge>
              ))}
            </div>
          </div>

          <form onSubmit={saveProfile} noValidate className="mt-4 space-y-4 border-t border-slate-100 pt-4">
            {profileError && <Alert tone="danger">{profileError}</Alert>}

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Input
                label={t('auth.firstName')}
                value={form.firstName}
                onChange={(event) => setForm({ ...form, firstName: event.target.value })}
                error={profileErrors.firstName}
                required
              />
              <Input
                label={t('auth.lastName')}
                value={form.lastName}
                onChange={(event) => setForm({ ...form, lastName: event.target.value })}
                error={profileErrors.lastName}
                required
              />
            </div>

            <Input
              label={t('common.phone')}
              value={form.phone}
              onChange={(event) => setForm({ ...form, phone: event.target.value })}
              error={profileErrors.phone}
            />

            <Button type="submit" loading={savingProfile}>
              {t('action.save')}
            </Button>
          </form>
        </Card>

        <Card title={t('profile.changePassword')}>
          <form onSubmit={changePassword} noValidate className="space-y-4">
            {passwordError && <Alert tone="danger">{passwordError}</Alert>}

            <Input
              label={t('auth.currentPassword')}
              type="password"
              autoComplete="current-password"
              value={passwords.current}
              onChange={(event) => setPasswords({ ...passwords, current: event.target.value })}
              error={passwordErrors.current}
              required
            />
            <Input
              label={t('auth.newPassword')}
              type="password"
              autoComplete="new-password"
              value={passwords.next}
              onChange={(event) => setPasswords({ ...passwords, next: event.target.value })}
              error={passwordErrors.next}
              hint={t('validation.password')}
              required
            />
            <Input
              label={t('auth.confirmPassword')}
              type="password"
              autoComplete="new-password"
              value={passwords.confirm}
              onChange={(event) => setPasswords({ ...passwords, confirm: event.target.value })}
              error={passwordErrors.confirm}
              required
            />

            <Button type="submit" loading={savingPassword}>
              {t('profile.changePassword')}
            </Button>
          </form>
        </Card>
      </div>
    </>
  );
}
