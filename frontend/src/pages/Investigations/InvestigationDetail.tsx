import { useCallback, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeftIcon, ArrowRightCircleIcon, UserPlusIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { investigationService, userService } from '@/services';
import { errorMessage } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import {
  Alert,
  Badge,
  Button,
  Card,
  DetailGrid,
  DetailRow,
  LoadingBlock,
  Modal,
  Select,
  Tabs,
  Textarea,
} from '@/components/ui';
import { formatDateTime } from '@/utils/helpers';
import { INVESTIGATION_STATUS_TONE } from '@/utils/constants';
import { INVESTIGATION_STATUSES } from '@/types';
import type { Investigation, InvestigationStatus } from '@/types';
import { EvidenceTab, InterrogationsTab, ParticipantsTab, PeopleTab } from './tabs';

export default function InvestigationDetail() {
  const { id = '' } = useParams();
  const { t, label, language } = useI18n();
  const { hasRole } = useAuth();
  const navigate = useNavigate();

  const load = useCallback(() => investigationService.get(id), [id]);
  const { data: investigation, loading, error, reload } = useAsync(load, Boolean(id));

  const [tab, setTab] = useState('overview');
  const [assignOpen, setAssignOpen] = useState(false);
  const [statusOpen, setStatusOpen] = useState(false);
  const [transferOpen, setTransferOpen] = useState(false);

  const isPolice = hasRole('POLICE_OFFICER', 'SUPER_ADMIN');
  const isCasework = hasRole('POLICE_OFFICER', 'INVESTIGATOR', 'SUPER_ADMIN');

  if (loading) return <LoadingBlock label={t('common.loading')} />;

  if (error || !investigation) {
    return (
      <>
        <PageHeader title={t('investigations.detail')} />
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

  // Once the file is with the judiciary it is closed for the police, so every
  // editing affordance disappears rather than failing on submit.
  const isTransferred = investigation.status === 'TRANSFERRED';
  const canEdit = isCasework && !isTransferred;

  const tabs = [
    { id: 'overview', label: t('tab.overview') },
    { id: 'participants', label: t('tab.participants'), count: investigation.participantCount },
    { id: 'suspects', label: t('tab.suspects'), count: investigation.suspectCount },
    { id: 'victims', label: t('tab.victims') },
    { id: 'witnesses', label: t('tab.witnesses') },
    { id: 'evidence', label: t('tab.evidence'), count: investigation.evidenceCount },
    { id: 'interrogations', label: t('tab.interrogations') },
  ];

  return (
    <>
      <PageHeader
        title={`${investigation.reference} — ${investigation.title}`}
        actions={
          <>
            <Button
              variant="secondary"
              icon={<ArrowLeftIcon className="h-4 w-4" />}
              onClick={() => navigate('/investigations')}
            >
              {t('action.back')}
            </Button>
            {isPolice && !isTransferred && (
              <Button
                variant="secondary"
                icon={<UserPlusIcon className="h-4 w-4" />}
                onClick={() => setAssignOpen(true)}
              >
                {t('investigations.assign')}
              </Button>
            )}
            {canEdit && (
              <Button variant="secondary" onClick={() => setStatusOpen(true)}>
                {t('reports.changeStatus')}
              </Button>
            )}
            {isPolice && !isTransferred && (
              <Button
                icon={<ArrowRightCircleIcon className="h-4 w-4" />}
                onClick={() => setTransferOpen(true)}
              >
                {t('investigations.transfer')}
              </Button>
            )}
          </>
        }
      />

      {isTransferred && investigation.caseId && (
        <Alert
          tone="success"
          action={
            <Link to={`/cases/${investigation.caseId}`}>
              <Button size="sm" variant="secondary">
                {t('action.view')}
              </Button>
            </Link>
          }
        >
          {t('investigations.transferred.success', investigation.reference)}
        </Alert>
      )}

      <Card padded={false}>
        <Tabs tabs={tabs} active={tab} onChange={setTab} />
        <div className="p-4">
          {tab === 'overview' && <Overview investigation={investigation} />}
          {tab === 'participants' && (
            <ParticipantsTab investigationId={investigation.id} canEdit={isPolice && !isTransferred} />
          )}
          {tab === 'suspects' && (
            <PeopleTab investigationId={investigation.id} canEdit={canEdit} kind="suspect" />
          )}
          {tab === 'victims' && (
            <PeopleTab investigationId={investigation.id} canEdit={canEdit} kind="victim" />
          )}
          {tab === 'witnesses' && (
            <PeopleTab investigationId={investigation.id} canEdit={canEdit} kind="witness" />
          )}
          {tab === 'evidence' && (
            <EvidenceTab investigationId={investigation.id} canEdit={canEdit} />
          )}
          {tab === 'interrogations' && (
            <InterrogationsTab investigationId={investigation.id} canEdit={canEdit} />
          )}
        </div>
      </Card>

      {assignOpen && (
        <AssignModal
          investigationId={investigation.id}
          onClose={() => setAssignOpen(false)}
          onDone={reload}
        />
      )}
      {statusOpen && (
        <StatusModal
          investigation={investigation}
          onClose={() => setStatusOpen(false)}
          onDone={reload}
        />
      )}
      {transferOpen && (
        <TransferModal
          investigation={investigation}
          onClose={() => setTransferOpen(false)}
        />
      )}
    </>
  );

  function Overview({ investigation: current }: { investigation: Investigation }) {
    return (
      <>
        <DetailGrid>
          <DetailRow label={t('common.reference')}>{current.reference}</DetailRow>
          <DetailRow label={t('common.status')}>
            <Badge tone={INVESTIGATION_STATUS_TONE[current.status]}>
              {label('investigationStatus', current.status)}
            </Badge>
          </DetailRow>
          <DetailRow label={t('investigations.lead')}>
            {current.leadInvestigatorName ?? '—'}
          </DetailRow>
          <DetailRow label={t('investigations.fromReport')}>
            <Link
              to={`/reports/${current.reportId}`}
              className="font-medium text-brand-700 hover:underline"
            >
              {current.reportReference ?? t('action.view')}
            </Link>
          </DetailRow>
          <DetailRow label={t('investigations.openedAt')}>
            {formatDateTime(current.openedAt, language)}
          </DetailRow>
          <DetailRow label={t('investigations.closedAt')}>
            {formatDateTime(current.closedAt, language)}
          </DetailRow>
        </DetailGrid>

        {current.summary && (
          <div className="mt-3 border-t border-slate-100 pt-3">
            <p className="text-xs font-medium text-slate-500">{t('investigations.summary')}</p>
            <p className="mt-1 text-sm whitespace-pre-wrap text-slate-800">{current.summary}</p>
          </div>
        )}
      </>
    );
  }
}

function AssignModal({
  investigationId,
  onClose,
  onDone,
}: {
  investigationId: string;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t } = useI18n();
  const loadCandidates = useCallback(async () => {
    const [investigators, officers] = await Promise.all([
      userService.byRole('INVESTIGATOR'),
      userService.byRole('POLICE_OFFICER'),
    ]);
    const merged = [...investigators, ...officers].filter((user) => user.enabled);
    return Array.from(new Map(merged.map((user) => [user.id, user])).values());
  }, []);
  const { data: candidates, loading } = useAsync(loadCandidates);

  const [userId, setUserId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      const updated = await investigationService.assign(investigationId, userId);
      toast.success(t('investigations.assigned.success', updated.leadInvestigatorName ?? ''));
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
      title={t('investigations.assign')}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={submit} loading={saving} disabled={!userId}>
            {t('action.save')}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        {Boolean(error) && <Alert tone="danger">{error}</Alert>}
        <Select
          label={t('investigations.lead')}
          placeholder={loading ? t('common.loading') : `— ${t('investigations.lead')} —`}
          value={userId}
          onChange={(event) => setUserId(event.target.value)}
          options={(candidates ?? []).map((user) => ({
            value: user.id,
            label: `${user.fullName} (${user.email})`,
          }))}
          required
        />
      </div>
    </Modal>
  );
}

function StatusModal({
  investigation,
  onClose,
  onDone,
}: {
  investigation: Investigation;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [status, setStatus] = useState<InvestigationStatus>(investigation.status);
  const [summary, setSummary] = useState(investigation.summary ?? '');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      await investigationService.update(investigation.id, {
        title: investigation.title,
        summary: summary.trim() || undefined,
        status,
      });
      toast.success(t('investigations.updated.success'));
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
          onChange={(event) => setStatus(event.target.value as InvestigationStatus)}
          options={INVESTIGATION_STATUSES.map((value) => ({
            value,
            label: label('investigationStatus', value),
          }))}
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

function TransferModal({
  investigation,
  onClose,
}: {
  investigation: Investigation;
  onClose: () => void;
}) {
  const { t } = useI18n();
  const navigate = useNavigate();

  const loadMagistrates = useCallback(async () => {
    const [judges, prosecutors] = await Promise.all([
      userService.byRole('JUDGE'),
      userService.byRole('PROSECUTOR'),
    ]);
    return { judges, prosecutors };
  }, []);
  const { data: magistrates, loading } = useAsync(loadMagistrates);

  const [caseTitle, setCaseTitle] = useState(investigation.title);
  const [judgeId, setJudgeId] = useState('');
  const [prosecutorId, setProsecutorId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      const created = await investigationService.transfer(investigation.id, {
        caseTitle: caseTitle.trim() || undefined,
        judgeId: judgeId || undefined,
        prosecutorId: prosecutorId || undefined,
      });
      toast.success(t('investigations.transferred.success', created.reference));
      onClose();
      navigate(`/cases/${created.id}`);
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
      title={t('investigations.transfer')}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={submit} loading={saving} disabled={loading}>
            {t('action.confirm')}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        <Alert tone="warning">{t('investigations.transferConfirm')}</Alert>
        {Boolean(error) && <Alert tone="danger">{error}</Alert>}

        <Textarea
          label={t('common.title')}
          value={caseTitle}
          onChange={(event) => setCaseTitle(event.target.value)}
          rows={2}
        />
        <Select
          label={t('cases.judge')}
          placeholder={`— ${t('common.optional')} —`}
          value={judgeId}
          onChange={(event) => setJudgeId(event.target.value)}
          options={(magistrates?.judges ?? []).map((user) => ({
            value: user.id,
            label: user.fullName,
          }))}
        />
        <Select
          label={t('cases.prosecutor')}
          placeholder={`— ${t('common.optional')} —`}
          value={prosecutorId}
          onChange={(event) => setProsecutorId(event.target.value)}
          options={(magistrates?.prosecutors ?? []).map((user) => ({
            value: user.id,
            label: user.fullName,
          }))}
        />
      </div>
    </Modal>
  );
}
