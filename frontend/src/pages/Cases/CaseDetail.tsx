import { useCallback, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeftIcon, BriefcaseIcon, PlusIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { caseService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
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
import { formatAmount, formatDateTime, nowInput, truncate } from '@/utils/helpers';
import { CASE_STATUS_TONE } from '@/utils/constants';
import { CASE_STATUSES, HEARING_TYPES, SENTENCE_TYPES } from '@/types';
import type { CaseStatus, CourtDecision, CourtHearing, JudicialCase, SentenceType } from '@/types';

export default function CaseDetail() {
  const { id = '' } = useParams();
  const { t, label, language } = useI18n();
  const { hasRole } = useAuth();
  const navigate = useNavigate();

  const load = useCallback(() => caseService.get(id), [id]);
  const { data: judicialCase, loading, error, reload } = useAsync(load, Boolean(id));

  const [tab, setTab] = useState('overview');
  const [statusOpen, setStatusOpen] = useState(false);

  const isJudge = hasRole('JUDGE', 'SUPER_ADMIN');

  if (loading) return <LoadingBlock label={t('common.loading')} />;

  if (error || !judicialCase) {
    return (
      <>
        <PageHeader title={t('cases.detail')} />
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

  const tabs = [
    { id: 'overview', label: t('tab.overview') },
    { id: 'hearings', label: t('tab.hearings'), count: judicialCase.hearingCount },
    { id: 'decisions', label: t('tab.decisions'), count: judicialCase.decisionCount },
  ];

  return (
    <>
      <PageHeader
        title={`${judicialCase.reference} — ${judicialCase.title}`}
        actions={
          <>
            <Button
              variant="secondary"
              icon={<ArrowLeftIcon className="h-4 w-4" />}
              onClick={() => navigate('/cases')}
            >
              {t('action.back')}
            </Button>
            <Button variant="secondary" onClick={() => setStatusOpen(true)}>
              {t('reports.changeStatus')}
            </Button>
          </>
        }
      />

      <div className="mb-4">
        <CustodyPrompt judicialCase={judicialCase} />
      </div>

      <Card padded={false}>
        <Tabs tabs={tabs} active={tab} onChange={setTab} />
        <div className="p-4">
          {tab === 'overview' && (
            <>
              <DetailGrid>
                <DetailRow label={t('common.reference')}>{judicialCase.reference}</DetailRow>
                <DetailRow label={t('common.status')}>
                  <Badge tone={CASE_STATUS_TONE[judicialCase.status]}>
                    {label('caseStatus', judicialCase.status)}
                  </Badge>
                </DetailRow>
                <DetailRow label={t('cases.judge')}>{judicialCase.judgeName ?? '—'}</DetailRow>
                <DetailRow label={t('cases.prosecutor')}>
                  {judicialCase.prosecutorName ?? '—'}
                </DetailRow>
                <DetailRow label={t('cases.investigation')}>
                  <Link
                    to={`/investigations/${judicialCase.investigationId}`}
                    className="font-medium text-brand-700 hover:underline"
                  >
                    {judicialCase.investigationReference ?? t('action.view')}
                  </Link>
                </DetailRow>
                <DetailRow label={t('cases.filedAt')}>
                  {formatDateTime(judicialCase.filedAt, language)}
                </DetailRow>
                <DetailRow label={t('cases.closedAt')}>
                  {formatDateTime(judicialCase.closedAt, language)}
                </DetailRow>
              </DetailGrid>

              {judicialCase.summary && (
                <div className="mt-3 border-t border-slate-100 pt-3">
                  <p className="text-xs font-medium text-slate-500">{t('investigations.summary')}</p>
                  <p className="mt-1 text-sm whitespace-pre-wrap text-slate-800">
                    {judicialCase.summary}
                  </p>
                </div>
              )}
            </>
          )}

          {tab === 'hearings' && <HearingsTab caseId={judicialCase.id} onChanged={reload} />}
          {tab === 'decisions' && (
            <DecisionsTab caseId={judicialCase.id} canDecide={isJudge} onChanged={reload} />
          )}
        </div>
      </Card>

      {statusOpen && (
        <StatusModal
          judicialCase={judicialCase}
          onClose={() => setStatusOpen(false)}
          onDone={reload}
        />
      )}
    </>
  );
}

/**
 * Once a case ends in a custodial sentence, the next step in the chain is a custody
 * record. The link is offered here so the prison module does not have to be reached
 * by memory, and it carries the case forward as a query parameter.
 */
function CustodyPrompt({ judicialCase }: { judicialCase: JudicialCase }) {
  const { t } = useI18n();
  const { hasRole } = useAuth();
  const load = useCallback(() => caseService.decisions(judicialCase.id), [judicialCase.id]);
  const { data } = useAsync(load);

  const custodial = (data ?? []).find(
    (decision) =>
      decision.sentenceType === 'IMPRISONMENT' || decision.sentenceType === 'LIFE_IMPRISONMENT',
  );

  if (!custodial || !hasRole('PRISON_ADMIN', 'SUPER_ADMIN')) {
    return null;
  }

  return (
    <Alert
      tone="info"
      action={
        <Link to={`/prisoners/new?caseId=${judicialCase.id}`}>
          <Button size="sm" icon={<BriefcaseIcon className="h-4 w-4" />}>
            {t('cases.createPrisoner')}
          </Button>
        </Link>
      }
    >
      {t('decisions.closesCase')}
    </Alert>
  );
}

function HearingsTab({ caseId, onChanged }: { caseId: string; onChanged: () => void }) {
  const { t, label, language } = useI18n();
  const load = useCallback(() => caseService.hearings(caseId), [caseId]);
  const { data, loading, error, reload } = useAsync(load);
  const [open, setOpen] = useState(false);

  const columns: Column<CourtHearing>[] = [
    {
      key: 'type',
      header: t('common.type'),
      render: (row) => <Badge tone="info">{label('hearingType', row.type)}</Badge>,
    },
    {
      key: 'scheduled',
      header: t('hearings.scheduledAt'),
      render: (row) => formatDateTime(row.scheduledAt, language),
    },
    {
      key: 'status',
      header: t('common.status'),
      render: (row) => label('hearingStatus', row.status),
    },
    {
      key: 'courtroom',
      header: t('hearings.courtroom'),
      hideOnMobile: true,
      render: (row) => row.courtroom ?? '—',
    },
    {
      key: 'minutes',
      header: t('hearings.minutes'),
      hideOnMobile: true,
      render: (row) => truncate(row.minutes),
    },
  ];

  return (
    <div className="space-y-3">
      {Boolean(error) && <Alert tone="danger">{errorMessage(error, t('error.loadFailed'), t('error.network'))}</Alert>}

      <div className="flex justify-end">
        <Button size="sm" icon={<PlusIcon className="h-4 w-4" />} onClick={() => setOpen(true)}>
          {t('hearings.add')}
        </Button>
      </div>

      <Table
        columns={columns}
        rows={data ?? []}
        rowKey={(row) => row.id}
        loading={loading}
        loadingLabel={t('common.loading')}
        empty={<EmptyState title={t('hearings.empty')} />}
      />

      {open && (
        <AddHearingModal
          caseId={caseId}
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

function AddHearingModal({
  caseId,
  onClose,
  onDone,
}: {
  caseId: string;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [type, setType] = useState('TRIAL');
  const [scheduledAt, setScheduledAt] = useState(nowInput());
  const [courtroom, setCourtroom] = useState('');
  const [minutes, setMinutes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      await caseService.addHearing(caseId, {
        type: type as CourtHearing['type'],
        scheduledAt: new Date(scheduledAt).toISOString(),
        courtroom: courtroom.trim() || undefined,
        minutes: minutes.trim() || undefined,
      });
      toast.success(t('hearings.added'));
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
      title={t('hearings.add')}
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
          label={t('common.type')}
          value={type}
          onChange={(event) => setType(event.target.value)}
          options={HEARING_TYPES.map((value) => ({ value, label: label('hearingType', value) }))}
        />
        <Input
          label={t('hearings.scheduledAt')}
          type="datetime-local"
          value={scheduledAt}
          onChange={(event) => setScheduledAt(event.target.value)}
          required
        />
        <Input
          label={t('hearings.courtroom')}
          value={courtroom}
          onChange={(event) => setCourtroom(event.target.value)}
        />
        <Textarea
          label={t('hearings.minutes')}
          value={minutes}
          onChange={(event) => setMinutes(event.target.value)}
          rows={3}
        />
      </div>
    </Modal>
  );
}

function DecisionsTab({
  caseId,
  canDecide,
  onChanged,
}: {
  caseId: string;
  canDecide: boolean;
  onChanged: () => void;
}) {
  const { t, label, language } = useI18n();
  const load = useCallback(() => caseService.decisions(caseId), [caseId]);
  const { data, loading, error, reload } = useAsync(load);
  const [open, setOpen] = useState(false);

  const columns: Column<CourtDecision>[] = [
    {
      key: 'sentence',
      header: t('decisions.sentenceType'),
      render: (row) => (
        <Badge tone={row.sentenceType === 'ACQUITTAL' ? 'success' : 'progress'}>
          {label('sentenceType', row.sentenceType)}
        </Badge>
      ),
    },
    {
      key: 'length',
      header: t('decisions.sentenceLength'),
      align: 'right',
      render: (row) => <span className="tabular-nums">{row.sentenceLengthMonths ?? '—'}</span>,
    },
    {
      key: 'fine',
      header: t('decisions.fineAmount'),
      align: 'right',
      hideOnMobile: true,
      render: (row) => <span className="tabular-nums">{formatAmount(row.fineAmount)}</span>,
    },
    {
      key: 'date',
      header: t('decisions.decisionDate'),
      render: (row) => formatDateTime(row.decisionDate, language),
    },
    {
      key: 'judge',
      header: t('cases.judge'),
      hideOnMobile: true,
      render: (row) => row.judgeName ?? '—',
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
      {Boolean(error) && <Alert tone="danger">{errorMessage(error, t('error.loadFailed'), t('error.network'))}</Alert>}

      {canDecide ? (
        <div className="flex justify-end">
          <Button size="sm" icon={<PlusIcon className="h-4 w-4" />} onClick={() => setOpen(true)}>
            {t('decisions.add')}
          </Button>
        </div>
      ) : (
        <Alert tone="info">{t('decisions.judgeOnly')}</Alert>
      )}

      <Table
        columns={columns}
        rows={data ?? []}
        rowKey={(row) => row.id}
        loading={loading}
        loadingLabel={t('common.loading')}
        empty={<EmptyState title={t('decisions.empty')} />}
      />

      {open && (
        <AddDecisionModal
          caseId={caseId}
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

function AddDecisionModal({
  caseId,
  onClose,
  onDone,
}: {
  caseId: string;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [sentenceType, setSentenceType] = useState<SentenceType>('IMPRISONMENT');
  const [months, setMonths] = useState('12');
  const [fine, setFine] = useState('');
  const [notes, setNotes] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const isCustodial = sentenceType === 'IMPRISONMENT';

  const submit = async () => {
    if (isCustodial && !months) {
      setErrors({ months: t('validation.required') });
      return;
    }
    setError(null);
    setSaving(true);
    try {
      await caseService.addDecision(caseId, {
        sentenceType,
        sentenceLengthMonths: months ? Number(months) : undefined,
        fineAmount: fine ? Number(fine) : undefined,
        notes: notes.trim() || undefined,
      });
      toast.success(t('decisions.added'));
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
      title={t('decisions.add')}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={submit} loading={saving}>
            {t('action.confirm')}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        <Alert tone="warning">{t('decisions.closesCase')}</Alert>
        {Boolean(error) && <Alert tone="danger">{error}</Alert>}

        <Select
          label={t('decisions.sentenceType')}
          value={sentenceType}
          onChange={(event) => setSentenceType(event.target.value as SentenceType)}
          options={SENTENCE_TYPES.map((value) => ({ value, label: label('sentenceType', value) }))}
        />

        <Input
          label={t('decisions.sentenceLength')}
          type="number"
          min={0}
          value={months}
          onChange={(event) => setMonths(event.target.value)}
          error={errors.months}
          hint={isCustodial ? t('decisions.custodialHint') : undefined}
          required={isCustodial}
        />

        <Input
          label={t('decisions.fineAmount')}
          type="number"
          min={0}
          step="0.01"
          value={fine}
          onChange={(event) => setFine(event.target.value)}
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

function StatusModal({
  judicialCase,
  onClose,
  onDone,
}: {
  judicialCase: JudicialCase;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [status, setStatus] = useState<CaseStatus>(judicialCase.status);
  const [summary, setSummary] = useState(judicialCase.summary ?? '');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      await caseService.update(judicialCase.id, {
        title: judicialCase.title,
        summary: summary.trim() || undefined,
        status,
      });
      toast.success(t('cases.updated.success'));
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
      title={t('reports.changeStatus')}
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
        <Select
          label={t('common.status')}
          value={status}
          onChange={(event) => setStatus(event.target.value as CaseStatus)}
          options={CASE_STATUSES.map((value) => ({ value, label: label('caseStatus', value) }))}
        />
        <Textarea
          label={t('investigations.summary')}
          value={summary}
          onChange={(event) => setSummary(event.target.value)}
          rows={4}
        />
      </div>
    </Modal>
  );
}
