import { useCallback, useState } from 'react';
import { PlusIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { investigationService, userService } from '@/services';
import { errorMessage, fieldErrors } from '@/services/api';
import {
  Alert,
  Badge,
  Button,
  Checkbox,
  EmptyState,
  Input,
  Modal,
  Select,
  Table,
  Textarea,
} from '@/components/ui';
import type { Column } from '@/components/ui';
import { formatDateTime, truncate } from '@/utils/helpers';
import { EVIDENCE_TYPES, PARTICIPANT_ROLES } from '@/types';
import type { Evidence, Interrogation, Participant, Person } from '@/types';

/**
 * The sub-resource tabs of an investigation.
 *
 * All six follow the same shape — load a list, show a table, add a row through a
 * modal — so they share `TabShell` and differ only in their columns and their form.
 * `canEdit` is passed down rather than recomputed: a judge may read this file but
 * must not write to it, and the decision belongs in one place.
 */

interface TabProps {
  investigationId: string;
  canEdit: boolean;
}

function TabShell<T>({
  rows,
  columns,
  loading,
  error,
  reload,
  emptyTitle,
  emptyDescription,
  addLabel,
  canEdit,
  onAdd,
  rowKey,
}: {
  rows: T[];
  columns: Column<T>[];
  loading: boolean;
  error: unknown;
  reload: () => void;
  emptyTitle: string;
  emptyDescription?: string;
  addLabel: string;
  canEdit: boolean;
  onAdd: () => void;
  rowKey: (row: T) => string;
}) {
  const { t } = useI18n();
  return (
    <div className="space-y-3">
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

      {canEdit && (
        <div className="flex justify-end">
          <Button size="sm" icon={<PlusIcon className="h-4 w-4" />} onClick={onAdd}>
            {addLabel}
          </Button>
        </div>
      )}

      <Table
        columns={columns}
        rows={rows}
        rowKey={rowKey}
        loading={loading}
        loadingLabel={t('common.loading')}
        empty={<EmptyState title={emptyTitle} description={emptyDescription} />}
      />
    </div>
  );
}

/** Shared modal chrome for the "add a row" forms. */
function AddModal({
  open,
  onClose,
  title,
  onSubmit,
  saving,
  error,
  children,
  disabled,
}: {
  open: boolean;
  onClose: () => void;
  title: string;
  onSubmit: () => void;
  saving: boolean;
  error: string | null;
  children: React.ReactNode;
  disabled?: boolean;
}) {
  const { t } = useI18n();
  return (
    <Modal
      open={open}
      onClose={onClose}
      title={title}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={onSubmit} loading={saving} disabled={disabled}>
            {t('action.add')}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        {Boolean(error) && <Alert tone="danger">{error}</Alert>}
        {children}
      </div>
    </Modal>
  );
}

// --- Participants -----------------------------------------------------

export function ParticipantsTab({ investigationId, canEdit }: TabProps) {
  const { t, label, language } = useI18n();
  const load = useCallback(
    () => investigationService.participants(investigationId),
    [investigationId],
  );
  const { data, loading, error, reload } = useAsync(load);
  const [open, setOpen] = useState(false);

  const columns: Column<Participant>[] = [
    { key: 'name', header: t('common.name'), render: (row) => row.userName ?? '—' },
    { key: 'email', header: t('common.email'), hideOnMobile: true, render: (row) => row.userEmail ?? '—' },
    {
      key: 'role',
      header: t('participants.role'),
      render: (row) => <Badge tone="info">{label('participantRole', row.role)}</Badge>,
    },
    {
      key: 'assigned',
      header: t('common.date'),
      hideOnMobile: true,
      render: (row) => formatDateTime(row.assignedAt, language),
    },
  ];

  return (
    <>
      <TabShell
        rows={data ?? []}
        columns={columns}
        loading={loading}
        error={error}
        reload={reload}
        emptyTitle={t('participants.empty')}
        addLabel={t('participants.add')}
        canEdit={canEdit}
        onAdd={() => setOpen(true)}
        rowKey={(row) => row.id}
      />
      {open && (
        <AddParticipantModal
          investigationId={investigationId}
          onClose={() => setOpen(false)}
          onDone={reload}
        />
      )}
    </>
  );
}

function AddParticipantModal({
  investigationId,
  onClose,
  onDone,
}: {
  investigationId: string;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [userId, setUserId] = useState('');
  const [role, setRole] = useState<string>('INVESTIGATOR');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  // Only sworn personnel may join a team, so the picker offers exactly those.
  const loadCandidates = useCallback(async () => {
    const [investigators, officers] = await Promise.all([
      userService.byRole('INVESTIGATOR'),
      userService.byRole('POLICE_OFFICER'),
    ]);
    const merged = [...investigators, ...officers].filter((user) => user.enabled);
    return Array.from(new Map(merged.map((user) => [user.id, user])).values());
  }, []);
  const { data: candidates, loading } = useAsync(loadCandidates);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      const created = await investigationService.addParticipant(investigationId, { userId, role });
      toast.success(t('participants.added', created.userName ?? ''));
      onClose();
      onDone();
    } catch (caught) {
      setError(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setSaving(false);
    }
  };

  return (
    <AddModal
      open
      onClose={onClose}
      title={t('participants.add')}
      onSubmit={submit}
      saving={saving}
      error={error}
      disabled={!userId || loading}
    >
      <Select
        label={t('common.name')}
        placeholder={loading ? t('common.loading') : `— ${t('common.name')} —`}
        value={userId}
        onChange={(event) => setUserId(event.target.value)}
        options={(candidates ?? []).map((user) => ({
          value: user.id,
          label: `${user.fullName} (${user.email})`,
        }))}
        required
      />
      <Select
        label={t('participants.role')}
        value={role}
        onChange={(event) => setRole(event.target.value)}
        options={PARTICIPANT_ROLES.map((value) => ({
          value,
          label: label('participantRole', value),
        }))}
      />
    </AddModal>
  );
}

// --- People (suspects, victims, witnesses) ----------------------------

type PersonKind = 'suspect' | 'victim' | 'witness';

export function PeopleTab({
  investigationId,
  canEdit,
  kind,
}: TabProps & { kind: PersonKind }) {
  const { t, language } = useI18n();

  const load = useCallback(() => {
    if (kind === 'suspect') return investigationService.suspects(investigationId);
    if (kind === 'victim') return investigationService.victims(investigationId);
    return investigationService.witnesses(investigationId);
  }, [investigationId, kind]);

  const { data, loading, error, reload } = useAsync(load);
  const [open, setOpen] = useState(false);

  const columns: Column<Person>[] = [
    {
      key: 'name',
      header: t('common.name'),
      render: (row) => (
        <span className="font-medium text-slate-900">
          {row.firstName} {row.lastName}
        </span>
      ),
    },
    { key: 'age', header: t('common.age'), render: (row) => row.age ?? '—' },
    ...(kind === 'suspect'
      ? [
          {
            key: 'custody',
            header: t('suspects.inCustody'),
            render: (row: Person) =>
              row.inCustody ? (
                <Badge tone="danger">{t('common.yes')}</Badge>
              ) : (
                <Badge tone="neutral">{t('common.no')}</Badge>
              ),
          },
          {
            key: 'detail',
            header: t('common.description'),
            hideOnMobile: true,
            render: (row: Person) => truncate(row.description),
          },
        ]
      : []),
    ...(kind === 'victim'
      ? [
          {
            key: 'contact',
            header: t('victims.contact'),
            hideOnMobile: true,
            render: (row: Person) => row.contact ?? '—',
          },
          {
            key: 'detail',
            header: t('common.notes'),
            hideOnMobile: true,
            render: (row: Person) => truncate(row.notes),
          },
        ]
      : []),
    ...(kind === 'witness'
      ? [
          {
            key: 'contact',
            header: t('victims.contact'),
            hideOnMobile: true,
            render: (row: Person) => row.contact ?? '—',
          },
          {
            key: 'detail',
            header: t('witnesses.statement'),
            hideOnMobile: true,
            render: (row: Person) => truncate(row.statement),
          },
        ]
      : []),
    {
      key: 'created',
      header: t('common.createdAt'),
      hideOnMobile: true,
      render: (row) => formatDateTime(row.createdAt, language),
    },
  ];

  const copy = {
    suspect: { empty: t('suspects.empty'), add: t('suspects.add') },
    victim: { empty: t('victims.empty'), add: t('victims.add') },
    witness: { empty: t('witnesses.empty'), add: t('witnesses.add') },
  }[kind];

  return (
    <>
      <TabShell
        rows={data ?? []}
        columns={columns}
        loading={loading}
        error={error}
        reload={reload}
        emptyTitle={copy.empty}
        addLabel={copy.add}
        canEdit={canEdit}
        onAdd={() => setOpen(true)}
        rowKey={(row) => row.id}
      />
      {open && (
        <AddPersonModal
          investigationId={investigationId}
          kind={kind}
          onClose={() => setOpen(false)}
          onDone={reload}
        />
      )}
    </>
  );
}

function AddPersonModal({
  investigationId,
  kind,
  onClose,
  onDone,
}: {
  investigationId: string;
  kind: PersonKind;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t } = useI18n();
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    age: '',
    contact: '',
    nationalId: '',
    text: '',
    inCustody: false,
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    const next: Record<string, string> = {};
    if (!form.firstName.trim()) next.firstName = t('validation.required');
    if (!form.lastName.trim()) next.lastName = t('validation.required');
    setErrors(next);
    if (Object.keys(next).length > 0) return;

    setError(null);
    setSaving(true);
    try {
      const base = {
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        age: form.age ? Number(form.age) : undefined,
      };

      if (kind === 'suspect') {
        await investigationService.addSuspect(investigationId, {
          ...base,
          nationalId: form.nationalId.trim() || undefined,
          description: form.text.trim() || undefined,
          inCustody: form.inCustody,
        });
        toast.success(t('suspects.added'));
      } else if (kind === 'victim') {
        await investigationService.addVictim(investigationId, {
          ...base,
          contact: form.contact.trim() || undefined,
          notes: form.text.trim() || undefined,
        });
        toast.success(t('victims.added'));
      } else {
        await investigationService.addWitness(investigationId, {
          ...base,
          contact: form.contact.trim() || undefined,
          statement: form.text.trim() || undefined,
        });
        toast.success(t('witnesses.added'));
      }

      onClose();
      onDone();
    } catch (caught) {
      setErrors((previous) => ({ ...previous, ...fieldErrors(caught) }));
      setError(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setSaving(false);
    }
  };

  const title = {
    suspect: t('suspects.add'),
    victim: t('victims.add'),
    witness: t('witnesses.add'),
  }[kind];

  const textLabel = {
    suspect: t('common.description'),
    victim: t('common.notes'),
    witness: t('witnesses.statement'),
  }[kind];

  return (
    <AddModal open onClose={onClose} title={title} onSubmit={submit} saving={saving} error={error}>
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

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <Input
          label={t('common.age')}
          type="number"
          min={0}
          max={130}
          value={form.age}
          onChange={(event) => setForm({ ...form, age: event.target.value })}
          error={errors.age}
        />
        {kind === 'suspect' ? (
          <Input
            label={t('suspects.nationalId')}
            value={form.nationalId}
            onChange={(event) => setForm({ ...form, nationalId: event.target.value })}
            error={errors.nationalId}
          />
        ) : (
          <Input
            label={t('victims.contact')}
            value={form.contact}
            onChange={(event) => setForm({ ...form, contact: event.target.value })}
            error={errors.contact}
          />
        )}
      </div>

      <Textarea
        label={textLabel}
        value={form.text}
        onChange={(event) => setForm({ ...form, text: event.target.value })}
        rows={3}
      />

      {kind === 'suspect' && (
        <Checkbox
          label={t('suspects.inCustody')}
          checked={form.inCustody}
          onChange={(checked) => setForm({ ...form, inCustody: checked })}
        />
      )}
    </AddModal>
  );
}

// --- Evidence ---------------------------------------------------------

export function EvidenceTab({ investigationId, canEdit }: TabProps) {
  const { t, label, language } = useI18n();
  const load = useCallback(() => investigationService.evidence(investigationId), [investigationId]);
  const { data, loading, error, reload } = useAsync(load);
  const [open, setOpen] = useState(false);

  const columns: Column<Evidence>[] = [
    {
      key: 'label',
      header: t('evidence.label'),
      render: (row) => <span className="font-medium text-slate-900">{row.label}</span>,
    },
    {
      key: 'type',
      header: t('common.type'),
      render: (row) => <Badge tone="info">{label('evidenceType', row.type)}</Badge>,
    },
    {
      key: 'description',
      header: t('common.description'),
      hideOnMobile: true,
      render: (row) => truncate(row.description),
    },
    {
      key: 'file',
      header: t('evidence.filePath'),
      hideOnMobile: true,
      render: (row) => (
        <code className="text-xs text-slate-500">{row.filePath ?? '—'}</code>
      ),
    },
    {
      key: 'collectedBy',
      header: t('evidence.collectedBy'),
      hideOnMobile: true,
      render: (row) => row.collectedByName ?? '—',
    },
    {
      key: 'collectedAt',
      header: t('evidence.collectedAt'),
      hideOnMobile: true,
      render: (row) => formatDateTime(row.collectedAt, language),
    },
  ];

  return (
    <>
      <TabShell
        rows={data ?? []}
        columns={columns}
        loading={loading}
        error={error}
        reload={reload}
        emptyTitle={t('evidence.empty')}
        emptyDescription={t('evidence.emptyHint')}
        addLabel={t('evidence.add')}
        canEdit={canEdit}
        onAdd={() => setOpen(true)}
        rowKey={(row) => row.id}
      />
      {open && (
        <AddEvidenceModal
          investigationId={investigationId}
          onClose={() => setOpen(false)}
          onDone={reload}
        />
      )}
    </>
  );
}

function AddEvidenceModal({
  investigationId,
  onClose,
  onDone,
}: {
  investigationId: string;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [form, setForm] = useState({ label: '', description: '', type: 'PHYSICAL', filePath: '' });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    if (!form.label.trim()) {
      setErrors({ label: t('validation.required') });
      return;
    }
    setError(null);
    setSaving(true);
    try {
      await investigationService.addEvidence(investigationId, {
        label: form.label.trim(),
        description: form.description.trim() || undefined,
        type: form.type,
        filePath: form.filePath.trim() || undefined,
      });
      toast.success(t('evidence.added'));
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
    <AddModal
      open
      onClose={onClose}
      title={t('evidence.add')}
      onSubmit={submit}
      saving={saving}
      error={error}
    >
      <Input
        label={t('evidence.label')}
        value={form.label}
        onChange={(event) => setForm({ ...form, label: event.target.value })}
        error={errors.label}
        required
      />
      <Select
        label={t('common.type')}
        value={form.type}
        onChange={(event) => setForm({ ...form, type: event.target.value })}
        options={EVIDENCE_TYPES.map((value) => ({ value, label: label('evidenceType', value) }))}
      />
      <Textarea
        label={t('common.description')}
        value={form.description}
        onChange={(event) => setForm({ ...form, description: event.target.value })}
        rows={3}
      />
      <Input
        label={t('evidence.filePath')}
        value={form.filePath}
        onChange={(event) => setForm({ ...form, filePath: event.target.value })}
        hint={t('evidence.filePathHint')}
        placeholder="/evidence/inv-000001/photo.jpg"
      />
    </AddModal>
  );
}

// --- Interrogations ---------------------------------------------------

export function InterrogationsTab({ investigationId, canEdit }: TabProps) {
  const { t, language } = useI18n();
  const load = useCallback(
    () => investigationService.interrogations(investigationId),
    [investigationId],
  );
  const { data, loading, error, reload } = useAsync(load);
  const [open, setOpen] = useState(false);

  const columns: Column<Interrogation>[] = [
    {
      key: 'suspect',
      header: t('interrogations.suspect'),
      render: (row) => <span className="font-medium text-slate-900">{row.suspectName ?? '—'}</span>,
    },
    {
      key: 'interviewer',
      header: t('interrogations.interviewer'),
      hideOnMobile: true,
      render: (row) => row.interviewerName ?? '—',
    },
    {
      key: 'when',
      header: t('interrogations.conductedAt'),
      render: (row) => formatDateTime(row.conductedAt, language),
    },
    {
      key: 'duration',
      header: t('interrogations.duration'),
      align: 'right',
      render: (row) => <span className="tabular-nums">{row.durationMinutes}</span>,
    },
    {
      key: 'notes',
      header: t('common.notes'),
      hideOnMobile: true,
      render: (row) => truncate(row.notes),
    },
  ];

  return (
    <>
      <TabShell
        rows={data ?? []}
        columns={columns}
        loading={loading}
        error={error}
        reload={reload}
        emptyTitle={t('interrogations.empty')}
        addLabel={t('interrogations.add')}
        canEdit={canEdit}
        onAdd={() => setOpen(true)}
        rowKey={(row) => row.id}
      />
      {open && (
        <AddInterrogationModal
          investigationId={investigationId}
          onClose={() => setOpen(false)}
          onDone={reload}
        />
      )}
    </>
  );
}

function AddInterrogationModal({
  investigationId,
  onClose,
  onDone,
}: {
  investigationId: string;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t } = useI18n();
  const loadSuspects = useCallback(
    () => investigationService.suspects(investigationId),
    [investigationId],
  );
  const { data: suspects, loading } = useAsync(loadSuspects);

  const [suspectId, setSuspectId] = useState('');
  const [duration, setDuration] = useState('30');
  const [notes, setNotes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      await investigationService.addInterrogation(investigationId, {
        suspectId,
        durationMinutes: Number(duration) || 0,
        notes: notes.trim() || undefined,
      });
      toast.success(t('interrogations.added'));
      onClose();
      onDone();
    } catch (caught) {
      setError(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setSaving(false);
    }
  };

  // An interrogation needs someone to interrogate; say so rather than offering an
  // empty dropdown.
  const noSuspects = !loading && (suspects ?? []).length === 0;

  return (
    <AddModal
      open
      onClose={onClose}
      title={t('interrogations.add')}
      onSubmit={submit}
      saving={saving}
      error={error}
      disabled={!suspectId || noSuspects}
    >
      {noSuspects ? (
        <Alert tone="warning">{t('interrogations.needSuspect')}</Alert>
      ) : (
        <>
          <Select
            label={t('interrogations.suspect')}
            placeholder={loading ? t('common.loading') : `— ${t('interrogations.suspect')} —`}
            value={suspectId}
            onChange={(event) => setSuspectId(event.target.value)}
            options={(suspects ?? []).map((suspect) => ({
              value: suspect.id,
              label: `${suspect.firstName} ${suspect.lastName}`,
            }))}
            required
          />
          <Input
            label={t('interrogations.duration')}
            type="number"
            min={0}
            max={1440}
            value={duration}
            onChange={(event) => setDuration(event.target.value)}
            required
          />
          <Textarea
            label={t('common.notes')}
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
            rows={4}
          />
        </>
      )}
    </AddModal>
  );
}
