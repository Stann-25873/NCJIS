import { useCallback, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeftIcon, MagnifyingGlassIcon } from '@heroicons/react/24/outline';
import { toast } from 'react-toastify';
import { useAuth } from '@/context/AuthContext';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { investigationService, reportService } from '@/services';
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
  Textarea,
} from '@/components/ui';
import { formatDateTime } from '@/utils/helpers';
import { REPORT_STATUS_TONE } from '@/utils/constants';
import { REPORT_STATUSES } from '@/types';
import type { ReportStatus } from '@/types';

export default function ReportDetail() {
  const { id = '' } = useParams();
  const { t, label, language } = useI18n();
  const { hasRole } = useAuth();
  const navigate = useNavigate();

  const load = useCallback(() => reportService.get(id), [id]);
  const { data: report, loading, error, reload } = useAsync(load, Boolean(id));

  const canTriage = hasRole('POLICE_OFFICER', 'INVESTIGATOR', 'SUPER_ADMIN');
  const canInvestigate = hasRole('POLICE_OFFICER', 'SUPER_ADMIN');

  const [statusOpen, setStatusOpen] = useState(false);
  const [investigationOpen, setInvestigationOpen] = useState(false);

  if (loading) return <LoadingBlock label={t('common.loading')} />;

  if (error || !report) {
    return (
      <>
        <PageHeader title={t('reports.detail')} />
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

  return (
    <>
      <PageHeader
        title={`${report.reference} — ${report.title}`}
        actions={
          <>
            <Button
              variant="secondary"
              icon={<ArrowLeftIcon className="h-4 w-4" />}
              onClick={() => navigate('/reports')}
            >
              {t('action.back')}
            </Button>
            {canTriage && (
              <Button variant="secondary" onClick={() => setStatusOpen(true)}>
                {t('reports.changeStatus')}
              </Button>
            )}
            {canInvestigate && !report.investigationId && report.status !== 'REJECTED' && (
              <Button
                icon={<MagnifyingGlassIcon className="h-4 w-4" />}
                onClick={() => setInvestigationOpen(true)}
              >
                {t('reports.openInvestigation')}
              </Button>
            )}
          </>
        }
      />

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <div className="space-y-4 lg:col-span-2">
          <Card title={t('reports.detail')}>
            <DetailGrid>
              <DetailRow label={t('common.reference')}>{report.reference}</DetailRow>
              <DetailRow label={t('common.status')}>
                <Badge tone={REPORT_STATUS_TONE[report.status]}>
                  {label('reportStatus', report.status)}
                </Badge>
              </DetailRow>
              <DetailRow label={t('common.category')}>
                {label('reportCategory', report.category)}
              </DetailRow>
              <DetailRow label={t('reports.citizen')}>{report.citizenName ?? '—'}</DetailRow>
              <DetailRow label={t('common.location')}>{report.location}</DetailRow>
              <DetailRow label={t('reports.dateIncident')}>
                {formatDateTime(report.dateIncident, language)}
              </DetailRow>
            </DetailGrid>

            <div className="mt-3 border-t border-slate-100 pt-3">
              <p className="text-xs font-medium text-slate-500">{t('common.description')}</p>
              <p className="mt-1 text-sm whitespace-pre-wrap text-slate-800">{report.description}</p>
            </div>

            {report.reviewNote && (
              <div className="mt-3 border-t border-slate-100 pt-3">
                <p className="text-xs font-medium text-slate-500">{t('reports.reviewNote')}</p>
                <p className="mt-1 text-sm whitespace-pre-wrap text-slate-800">{report.reviewNote}</p>
              </div>
            )}
          </Card>

          {report.investigationId && (
            <Card title={t('reports.investigation')}>
              <p className="text-sm text-slate-600">
                {t('investigations.fromReport')} —{' '}
                <Link
                  to={`/investigations/${report.investigationId}`}
                  className="font-medium text-brand-700 hover:underline"
                >
                  {t('action.view')}
                </Link>
              </p>
            </Card>
          )}
        </div>

        <Card title={t('reports.timeline')}>
          <ol className="relative space-y-4 border-l border-slate-200 pl-4">
            <TimelineEntry
              title={t('reports.created')}
              when={formatDateTime(report.createdAt, language)}
            />
            {report.updatedAt !== report.createdAt && (
              <TimelineEntry
                title={t('reports.statusChanged', label('reportStatus', report.status))}
                when={formatDateTime(report.updatedAt, language)}
              />
            )}
          </ol>
        </Card>
      </div>

      {canTriage && (
        <StatusModal
          open={statusOpen}
          onClose={() => setStatusOpen(false)}
          reportId={report.id}
          current={report.status}
          onDone={reload}
        />
      )}

      {canInvestigate && (
        <OpenInvestigationModal
          open={investigationOpen}
          onClose={() => setInvestigationOpen(false)}
          reportId={report.id}
          defaultTitle={report.title}
        />
      )}
    </>
  );
}

function TimelineEntry({ title, when }: { title: string; when: string }) {
  return (
    <li className="relative">
      <span className="absolute top-1.5 -left-[21px] h-2.5 w-2.5 rounded-full bg-brand-600 ring-4 ring-white" />
      <p className="text-sm font-medium text-slate-800">{title}</p>
      <p className="text-xs text-slate-500">{when}</p>
    </li>
  );
}

function StatusModal({
  open,
  onClose,
  reportId,
  current,
  onDone,
}: {
  open: boolean;
  onClose: () => void;
  reportId: string;
  current: ReportStatus;
  onDone: () => void;
}) {
  const { t, label } = useI18n();
  const [status, setStatus] = useState<ReportStatus>(current);
  const [note, setNote] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      await reportService.updateStatus(reportId, { status, reviewNote: note.trim() || undefined });
      toast.success(t('reports.statusUpdated', label('reportStatus', status)));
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
      open={open}
      onClose={onClose}
      title={t('reports.changeStatus')}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>
            {t('action.cancel')}
          </Button>
          <Button onClick={submit} loading={saving} disabled={status === current}>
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
          onChange={(event) => setStatus(event.target.value as ReportStatus)}
          options={REPORT_STATUSES.map((value) => ({
            value,
            label: label('reportStatus', value),
          }))}
        />
        <Textarea
          label={t('reports.reviewNote')}
          value={note}
          onChange={(event) => setNote(event.target.value)}
          rows={3}
        />
      </div>
    </Modal>
  );
}

function OpenInvestigationModal({
  open,
  onClose,
  reportId,
  defaultTitle,
}: {
  open: boolean;
  onClose: () => void;
  reportId: string;
  defaultTitle: string;
}) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [title, setTitle] = useState(defaultTitle);
  const [summary, setSummary] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const submit = async () => {
    setError(null);
    setSaving(true);
    try {
      const created = await investigationService.create({
        reportId,
        title: title.trim() || defaultTitle,
        summary: summary.trim() || undefined,
      });
      toast.success(t('investigations.created.success', created.reference));
      onClose();
      navigate(`/investigations/${created.id}`);
    } catch (caught) {
      setError(errorMessage(caught, t('error.saveFailed'), t('error.network')));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={t('investigations.new')}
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
        <Textarea
          label={t('common.title')}
          value={title}
          onChange={(event) => setTitle(event.target.value)}
          rows={2}
          required
        />
        <Textarea
          label={t('investigations.summary')}
          value={summary}
          onChange={(event) => setSummary(event.target.value)}
          rows={3}
        />
      </div>
    </Modal>
  );
}
