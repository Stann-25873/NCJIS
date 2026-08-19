import { useCallback, useState } from 'react';
import { PlusIcon, UsersIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { userService } from '@/services';
import { errorMessage, fieldErrors } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  Checkbox,
  ConfirmDialog,
  EmptyState,
  Input,
  Modal,
  Pagination,
  Table,
} from '@/components/ui';
import type { Column } from '@/components/ui';
import { PAGE_SIZE, PASSWORD_PATTERN, ROLE_TONE } from '@/utils/constants';
import { ROLES } from '@/types';
import type { RoleCode, User } from '@/types';

export default function UsersList() {
  const { t, label } = useI18n();
  const { user: currentUser } = useAuth();

  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [search, setSearch] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [editing, setEditing] = useState<User | null>(null);
  const [deactivating, setDeactivating] = useState<User | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(
    () => userService.list({ search: search || undefined, page, size: PAGE_SIZE, sort: 'lastName,asc' }),
    [search, page],
  );
  const { data, loading, error, reload } = useAsync(load);

  const deactivate = async () => {
    if (!deactivating) return;
    setBusy(true);
    try {
      await userService.deactivate(deactivating.id);
      toast.success(t('users.deactivated.success'));
      setDeactivating(null);
      reload();
    } catch (caught) {
      toast.error(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setBusy(false);
    }
  };

  const columns: Column<User>[] = [
    {
      key: 'name',
      header: t('common.name'),
      render: (row) => <span className="font-medium text-slate-900">{row.fullName}</span>,
    },
    { key: 'email', header: t('common.email'), render: (row) => row.email },
    {
      key: 'roles',
      header: t('users.roles'),
      render: (row) => (
        <span className="flex flex-wrap gap-1">
          {row.roles.map((role) => (
            <Badge key={role} tone={ROLE_TONE[role]}>
              {label('role', role)}
            </Badge>
          ))}
        </span>
      ),
    },
    {
      key: 'badge',
      header: t('users.badgeNumber'),
      hideOnMobile: true,
      render: (row) => row.badgeNumber ?? '—',
    },
    {
      key: 'enabled',
      header: t('common.status'),
      render: (row) =>
        row.enabled ? (
          <Badge tone="success">{t('users.enabled')}</Badge>
        ) : (
          <Badge tone="danger">{t('users.disabled')}</Badge>
        ),
    },
    {
      key: 'actions',
      header: t('common.actions'),
      align: 'right',
      render: (row) => (
        <span className="flex justify-end gap-2">
          <Button size="sm" variant="secondary" onClick={() => setEditing(row)}>
            {t('action.edit')}
          </Button>
          {/* An administrator cannot deactivate their own account; the backend
              refuses it too, but offering the button would be misleading. */}
          {row.enabled && row.id !== currentUser?.id && (
            <Button size="sm" variant="danger" onClick={() => setDeactivating(row)}>
              {t('users.deactivate')}
            </Button>
          )}
        </span>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title={t('users.title')}
        actions={
          <Button icon={<PlusIcon className="h-4 w-4" />} onClick={() => setCreateOpen(true)}>
            {t('users.new')}
          </Button>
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

      <Card padded={false}>
        <form
          onSubmit={(event) => {
            event.preventDefault();
            setPage(0);
            setSearch(query.trim());
          }}
          className="flex flex-wrap items-end gap-3 border-b border-slate-200 p-4"
        >
          <div className="min-w-56 flex-1">
            <Input
              label={t('action.search')}
              placeholder={t('users.searchPlaceholder')}
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
          </div>
          <Button type="submit">{t('action.search')}</Button>
          <Button
            type="button"
            variant="secondary"
            onClick={() => {
              setQuery('');
              setSearch('');
              setPage(0);
            }}
          >
            {t('action.reset')}
          </Button>
        </form>

        <Table
          columns={columns}
          rows={data?.content ?? []}
          rowKey={(row) => row.id}
          loading={loading}
          loadingLabel={t('common.loading')}
          empty={<EmptyState icon={<UsersIcon className="h-10 w-10" />} title={t('users.empty')} />}
        />

        {data && (
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
            labels={{
              page: t('common.page'),
              of: t('common.of'),
              results: t('common.results'),
              previous: t('action.previous'),
              next: t('action.next'),
            }}
          />
        )}
      </Card>

      {createOpen && <CreateUserModal onClose={() => setCreateOpen(false)} onDone={reload} />}
      {editing && (
        <EditUserModal user={editing} onClose={() => setEditing(null)} onDone={reload} />
      )}

      <ConfirmDialog
        open={Boolean(deactivating)}
        onClose={() => setDeactivating(null)}
        onConfirm={deactivate}
        loading={busy}
        title={t('users.deactivate')}
        message={t('users.deactivateConfirm')}
        confirmLabel={t('action.confirm')}
        cancelLabel={t('action.cancel')}
      />
    </>
  );
}

function RolePicker({
  selected,
  onChange,
}: {
  selected: RoleCode[];
  onChange: (roles: RoleCode[]) => void;
}) {
  const { t, label } = useI18n();
  return (
    <fieldset>
      <legend className="text-sm font-medium text-slate-700">{t('users.roles')}</legend>
      <div className="mt-2 grid grid-cols-1 gap-1.5 sm:grid-cols-2">
        {ROLES.map((role) => (
          <Checkbox
            key={role}
            label={label('role', role)}
            checked={selected.includes(role)}
            onChange={(checked) =>
              onChange(checked ? [...selected, role] : selected.filter((item) => item !== role))
            }
          />
        ))}
      </div>
    </fieldset>
  );
}

function CreateUserModal({ onClose, onDone }: { onClose: () => void; onDone: () => void }) {
  const { t } = useI18n();
  const [form, setForm] = useState({
    email: '',
    password: '',
    firstName: '',
    lastName: '',
    phone: '',
    badgeNumber: '',
  });
  const [roles, setRoles] = useState<RoleCode[]>([]);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    const next: Record<string, string> = {};
    if (!form.email.trim()) next.email = t('validation.required');
    if (!PASSWORD_PATTERN.test(form.password)) next.password = t('validation.password');
    if (!form.firstName.trim()) next.firstName = t('validation.required');
    if (!form.lastName.trim()) next.lastName = t('validation.required');
    if (roles.length === 0) next.roles = t('validation.selectOne');
    setErrors(next);
    if (Object.keys(next).length > 0) return;

    setError(null);
    setSaving(true);
    try {
      const created = await userService.create({
        email: form.email.trim(),
        password: form.password,
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        phone: form.phone.trim() || undefined,
        badgeNumber: form.badgeNumber.trim() || undefined,
        roles,
      });
      toast.success(t('users.created.success', created.email));
      onClose();
      onDone();
    } catch (caught) {
      setErrors((previous) => ({ ...previous, ...fieldErrors(caught) }));
      setError(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      open
      onClose={onClose}
      title={t('users.new')}
      wide
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={submit} loading={saving}>
            {t('action.create')}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        {Boolean(error) && <Alert tone="danger">{error}</Alert>}

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label={t('auth.firstName')}
            value={form.firstName}
            onChange={(event) => setForm({ ...form, firstName: event.target.value })}
            error={errors.firstName}
            required
          />
          <Input
            label={t('auth.lastName')}
            value={form.lastName}
            onChange={(event) => setForm({ ...form, lastName: event.target.value })}
            error={errors.lastName}
            required
          />
        </div>

        <Input
          label={t('common.email')}
          type="email"
          value={form.email}
          onChange={(event) => setForm({ ...form, email: event.target.value })}
          error={errors.email}
          required
        />

        <Input
          label={t('auth.password')}
          type="password"
          value={form.password}
          onChange={(event) => setForm({ ...form, password: event.target.value })}
          error={errors.password}
          hint={t('validation.password')}
          required
        />

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label={t('common.phone')}
            value={form.phone}
            onChange={(event) => setForm({ ...form, phone: event.target.value })}
          />
          <Input
            label={t('users.badgeNumber')}
            value={form.badgeNumber}
            onChange={(event) => setForm({ ...form, badgeNumber: event.target.value })}
            error={errors.badgeNumber}
          />
        </div>

        <RolePicker selected={roles} onChange={setRoles} />
        {errors.roles && <p className="text-xs text-rose-600">{errors.roles}</p>}
      </div>
    </Modal>
  );
}

function EditUserModal({
  user,
  onClose,
  onDone,
}: {
  user: User;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t } = useI18n();
  const [form, setForm] = useState({
    firstName: user.firstName,
    lastName: user.lastName,
    phone: user.phone ?? '',
    badgeNumber: user.badgeNumber ?? '',
    enabled: user.enabled,
  });
  const [roles, setRoles] = useState<RoleCode[]>(user.roles);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const rolesChanged =
    roles.length !== user.roles.length || roles.some((role) => !user.roles.includes(role));

  const submit = async () => {
    if (roles.length === 0) {
      setError(t('validation.selectOne'));
      return;
    }
    setError(null);
    setSaving(true);
    try {
      await userService.update(user.id, {
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        phone: form.phone.trim() || undefined,
        badgeNumber: form.badgeNumber.trim() || undefined,
        enabled: form.enabled,
      });
      // Roles go through their own endpoint, so an escalation cannot ride along
      // with a profile edit. Only call it when they actually changed.
      if (rolesChanged) {
        await userService.updateRoles(user.id, roles);
      }
      toast.success(t('users.updated.success'));
      onClose();
      onDone();
    } catch (caught) {
      setError(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      open
      onClose={onClose}
      title={`${t('users.detail')} — ${user.email}`}
      wide
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={submit} loading={saving}>
            {t('action.save')}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        {Boolean(error) && <Alert tone="danger">{error}</Alert>}

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label={t('auth.firstName')}
            value={form.firstName}
            onChange={(event) => setForm({ ...form, firstName: event.target.value })}
            required
          />
          <Input
            label={t('auth.lastName')}
            value={form.lastName}
            onChange={(event) => setForm({ ...form, lastName: event.target.value })}
            required
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label={t('common.phone')}
            value={form.phone}
            onChange={(event) => setForm({ ...form, phone: event.target.value })}
          />
          <Input
            label={t('users.badgeNumber')}
            value={form.badgeNumber}
            onChange={(event) => setForm({ ...form, badgeNumber: event.target.value })}
          />
        </div>

        <Checkbox
          label={t('users.enabled')}
          checked={form.enabled}
          onChange={(checked) => setForm({ ...form, enabled: checked })}
        />

        <RolePicker selected={roles} onChange={setRoles} />
      </div>
    </Modal>
  );
}
