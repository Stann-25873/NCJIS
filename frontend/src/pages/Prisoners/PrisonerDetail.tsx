import { useCallback, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeftIcon, ArrowUturnLeftIcon, PlusIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { prisonerService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  ConfirmDialog,
  DetailGrid,
  DetailRow,
  EmptyState,
  Input,
  LoadingBlock,
  Modal,
  Select,
  Table,
  Tabs,
  Textarea,
} from '@/components/ui';
import type { Column } from '@/components/ui';
import { formatDate, formatDateTime, truncate } from '@/utils/helpers';
import { PRISONER_STATUS_TONE } from '@/utils/constants';
import { MOVEMENT_TYPES } from '@/types';
import type { MovementType, Prisoner, PrisonerMovement } from '@/types';

export default function PrisonerDetail() {
  const { id = '' } = useParams();
  const { t, label, language } = useI18n();
  const { hasRole } = useAuth();
  const navigate = useNavigate();

  const load = useCallback(() => prisonerService.get(id), [id]);
  const { data: prisoner, loading, error, reload } = useAsync(load, Boolean(id));

  const [tab, setTab] = useState('overview');
  const [releaseOpen, setReleaseOpen] = useState(false);
  const [releasing, setReleasing] = useState(false);

  const canRecord = hasRole('PRISON_ADMIN', 'PRISON_OFFICER', 'SUPER_ADMIN');
  const canAdminister = hasRole('PRISON_ADMIN', 'SUPER_ADMIN');

  if (loading) return <LoadingBlock label={t('common.loading')} />;

  if (error || !prisoner) {
    return (
      <>
        <PageHeader title={t('prisoners.detail')} />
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
      </>
    );
  }

  // A released or deceased record is closed: no further movement, no second release.
  const isFinal = prisoner.status === 'RELEASED' || prisoner.status === 'DECEASED';

  const release = async () => {
    setReleasing(true);
    try {
      await prisonerService.release(prisoner.id, {});
      toast.success(t('prisoners.released.success'));
      setReleaseOpen(false);
      reload();
    } catch (caught) {
      toast.error(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setReleasing(false);
    }
  };

  return (
    <>
      <PageHeader
        title={`${prisoner.reference} — ${prisoner.firstName} ${prisoner.lastName}`}
        actions={
          <>
            <Button
              variant="secondary"
              icon={<ArrowLeftIcon className="h-4 w-4" />}
              onClick={() => navigate('/prisoners')}
            >
              {t('action.back')}
            </Button>
            {canAdminister && !isFinal && (
              <Button
                icon={<ArrowUturnLeftIcon className="h-4 w-4" />}
                onClick={() => setReleaseOpen(true)}
              >
                {t('prisoners.release')}
              </Button>
            )}
          </>
        }
      />

      <Card padded={false}>
        <Tabs
          tabs={[
            { id: 'overview', label: t('tab.overview') },
            { id: 'movements', label: t('tab.movements'), count: prisoner.movementCount },
          ]}
          active={tab}
          onChange={setTab}
        />
        <div className="p-4">
          {tab === 'overview' && <Overview prisoner={prisoner} />}
          {tab === 'movements' && (
            <MovementsTab
              prisonerId={prisoner.id}
              canRecord={canRecord && !isFinal}
              onChanged={reload}
            />
          )}
        </div>
      </Card>

      <ConfirmDialog
        open={releaseOpen}
        onClose={() => setReleaseOpen(false)}
        onConfirm={release}
        loading={releasing}
        title={t('prisoners.release')}
        message={t('prisoners.releaseConfirm', `${prisoner.firstName} ${prisoner.lastName}`)}
        confirmLabel={t('action.confirm')}
        cancelLabel={t('action.cancel')}
        danger={false}
      />
    </>
  );

  function Overview({ prisoner: current }: { prisoner: Prisoner }) {
    return (
      <DetailGrid>
        <DetailRow label={t('common.reference')}>{current.reference}</DetailRow>
        <DetailRow label={t('common.status')}>
          <Badge tone={PRISONER_STATUS_TONE[current.status]}>
            {label('prisonerStatus', current.status)}
          </Badge>
        </DetailRow>
        <DetailRow label={t('prisoners.facility')}>{current.facility}</DetailRow>
        <DetailRow label={t('prisoners.cell')}>{current.cell ?? '—'}</DetailRow>
        <DetailRow label={t('prisoners.dateOfBirth')}>
          {formatDate(current.dateOfBirth, language)}
        </DetailRow>
        <DetailRow label={t('prisoners.sentenceStart')}>
          {formatDate(current.sentenceStart, language)}
        </DetailRow>
        <DetailRow label={t('prisoners.sentenceEnd')}>
          {formatDate(current.sentenceEnd, language)}
        </DetailRow>
        <DetailRow label={t('prisoners.releasedAt')}>
          {formatDateTime(current.releasedAt, language)}
        </DetailRow>
        <DetailRow label={t('prisoners.case')}>
          {current.caseId ? (
            <Link to={`/cases/${current.caseId}`} className="font-medium text-brand-700 hover:underline">
              {current.caseReference ?? t('action.view')}
            </Link>
          ) : (
            '—'
          )}
        </DetailRow>
        {current.notes && (
          <DetailRow label={t('common.notes')}>
            <span className="whitespace-pre-wrap">{current.notes}</span>
          </DetailRow>
        )}
      </DetailGrid>
    );
  }
}

function MovementsTab({
  prisonerId,
  canRecord,
  onChanged,
}: {
  prisonerId: string;
  canRecord: boolean;
  onChanged: () => void;
}) {
  const { t, label, language } = useI18n();
  const load = useCallback(() => prisonerService.movements(prisonerId), [prisonerId]);
  const { data, loading, error, reload } = useAsync(load);
  const [open, setOpen] = useState(false);

  const columns: Column<PrisonerMovement>[] = [
    {
      key: 'type',
      header: t('movements.type'),
      render: (row) => <Badge tone="info">{label('movementType', row.movementType)}</Badge>,
    },
    {
      key: 'when',
      header: t('movements.occurredAt'),
      render: (row) => formatDateTime(row.occurredAt, language),
    },
    {
      key: 'from',
      header: t('movements.from'),
      hideOnMobile: true,
      render: (row) => row.fromFacility ?? '—',
    },
    {
      key: 'to',
      header: t('movements.to'),
      hideOnMobile: true,
      render: (row) => row.toFacility ?? '—',
    },
    {
      key: 'by',
      header: t('evidence.collectedBy'),
      hideOnMobile: true,
      render: (row) => row.recordedByName ?? '—',
    },
    {
      key: 'notes',
      header: t('common.notes'),
      hideOnMobile: true,
      render: (row) => truncate(row.notes),
    },
  ];

  return (
    <div className="space-y-3">
      {Boolean(error) && (
        <Alert tone="danger">{errorMessage(error, t('error.loadFailed'), t('error.network'))}</Alert>
      )}

      {canRecord && (
        <div className="flex justify-end">
          <Button size="sm" icon={<PlusIcon className="h-4 w-4" />} onClick={() => setOpen(true)}>
            {t('movements.add')}
          </Button>
        </div>
      )}

      <Table
        columns={columns}
        rows={data ?? []}
        rowKey={(row) => row.id}
        loading={loading}
        loadingLabel={t('common.loading')}
        empty={<EmptyState title={t('movements.empty')} />}
      />

      {open && (
        <AddMovementModal
          prisonerId={prisonerId}
          onClose={() => setOpen(false)}
          onDone={() => {
            reload();
            onChanged();
          }}
        />
      )}
    </div>
  );
}

function AddMovementModal({
  prisonerId,
  onClose,
  onDone,
}: {
  prisonerId: string;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [movementType, setMovementType] = useState<MovementType>('COURT_APPEARANCE');
  const [toFacility, setToFacility] = useState('');
  const [notes, setNotes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const isTransfer = movementType === 'TRANSFER';

  const submit = async () => {
    if (isTransfer && !toFacility.trim()) {
      setError(t('movements.transferNeedsFacility'));
      return;
    }
    setError(null);
    setSaving(true);
    try {
      await prisonerService.addMovement(prisonerId, {
        movementType,
        toFacility: toFacility.trim() || undefined,
        notes: notes.trim() || undefined,
      });
      toast.success(t('movements.added'));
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
      title={t('movements.add')}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={submit} loading={saving}>
            {t('action.add')}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        {Boolean(error) && <Alert tone="danger">{error}</Alert>}

        <Select
          label={t('movements.type')}
          value={movementType}
          onChange={(event) => setMovementType(event.target.value as MovementType)}
          options={MOVEMENT_TYPES.map((value) => ({ value, label: label('movementType', value) }))}
        />

        <Input
          label={t('movements.to')}
          value={toFacility}
          onChange={(event) => setToFacility(event.target.value)}
          hint={isTransfer ? t('movements.transferNeedsFacility') : undefined}
          required={isTransfer}
        />

        <Textarea
          label={t('common.notes')}
          value={notes}
          onChange={(event) => setNotes(event.target.value)}
          rows={3}
        />
      </div>
    </Modal>
  );
}
