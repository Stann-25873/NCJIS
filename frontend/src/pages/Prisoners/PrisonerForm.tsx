import { useCallback, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { toast } from 'react-toastify';
import { useI18n } from '@/i18n/LanguageContext';
import { useAsync } from '@/hooks/useAsync';
import { caseService, prisonerService } from '@/services';
import { errorMessage, fieldErrors } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import { Alert, Button, Card, Input, Textarea } from '@/components/ui';
import { todayInput } from '@/utils/helpers';

/**
 * Prisoner intake.
 *
 * When reached from a decided case (`?caseId=…`) the sentence length is read off the
 * custodial decision and the end date is pre-computed, so the officer confirms a
 * date rather than calculating one. Everything stays editable: the record must be
 * able to reflect reality, not only what the arithmetic suggests.
 */
export default function PrisonerForm() {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const caseId = searchParams.get('caseId') ?? undefined;

  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    dateOfBirth: '',
    sentenceStart: todayInput(),
    sentenceEnd: '',
    facility: '',
    cell: '',
    notes: '',
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [prefilled, setPrefilled] = useState(false);

  const loadCase = useCallback(async () => {
    if (!caseId) return null;
    const [judicialCase, decisions] = await Promise.all([
      caseService.get(caseId),
      caseService.decisions(caseId),
    ]);
    return { judicialCase, decisions };
  }, [caseId]);

  const { data: context } = useAsync(loadCase, Boolean(caseId));

  // Fill the derived fields once, then leave the form alone so a later reload
  // cannot wipe what the officer has typed.
  if (context && !prefilled) {
    const custodial = context.decisions.find(
      (decision) =>
        decision.sentenceType === 'IMPRISONMENT' || decision.sentenceType === 'LIFE_IMPRISONMENT',
    );
    if (custodial?.sentenceLengthMonths) {
      const end = new Date();
      end.setMonth(end.getMonth() + custodial.sentenceLengthMonths);
      setForm((previous) => ({ ...previous, sentenceEnd: end.toISOString().slice(0, 10) }));
    }
    setPrefilled(true);
  }

  const update =
    (field: keyof typeof form) =>
    (event: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
      setForm((previous) => ({ ...previous, [field]: event.target.value }));
      setErrors((previous) => ({ ...previous, [field]: '' }));
    };

  const validate = () => {
    const next: Record<string, string> = {};
    if (!form.firstName.trim()) next.firstName = t('validation.required');
    if (!form.lastName.trim()) next.lastName = t('validation.required');
    if (!form.facility.trim()) next.facility = t('validation.required');
    if (!form.sentenceStart) next.sentenceStart = t('validation.required');
    if (form.sentenceEnd && form.sentenceEnd < form.sentenceStart) {
      next.sentenceEnd = t('prisoners.sentenceEnd');
    }
    if (form.dateOfBirth && form.dateOfBirth > todayInput()) {
      next.dateOfBirth = t('validation.notFuture');
    }
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setFormError(null);
    if (!validate()) return;

    setSubmitting(true);
    try {
      const created = await prisonerService.create({
        caseId,
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        dateOfBirth: form.dateOfBirth || undefined,
        sentenceStart: form.sentenceStart,
        sentenceEnd: form.sentenceEnd || undefined,
        facility: form.facility.trim(),
        cell: form.cell.trim() || undefined,
        notes: form.notes.trim() || undefined,
      });
      toast.success(t('prisoners.created.success', created.reference));
      navigate(`/prisoners/${created.id}`, { replace: true });
    } catch (error) {
      setErrors((previous) => ({ ...previous, ...fieldErrors(error) }));
      setFormError(errorMessage(error, t('error.saveFailed'), t('error.network')));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <PageHeader title={t('prisoners.new')} />

      <Card className="max-w-3xl">
        <form onSubmit={submit} noValidate className="space-y-4">
          {formError && <Alert tone="danger">{formError}</Alert>}

          {context && (
            <Alert tone="info">
              {t('prisoners.case')}: {context.judicialCase.reference} — {context.judicialCase.title}
            </Alert>
          )}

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

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Input
              label={t('prisoners.dateOfBirth')}
              type="date"
              max={todayInput()}
              value={form.dateOfBirth}
              onChange={update('dateOfBirth')}
              error={errors.dateOfBirth}
            />
            <Input
              label={t('prisoners.sentenceStart')}
              type="date"
              value={form.sentenceStart}
              onChange={update('sentenceStart')}
              error={errors.sentenceStart}
              required
            />
            <Input
              label={t('prisoners.sentenceEnd')}
              type="date"
              value={form.sentenceEnd}
              onChange={update('sentenceEnd')}
              error={errors.sentenceEnd}
            />
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input
              label={t('prisoners.facility')}
              value={form.facility}
              onChange={update('facility')}
              error={errors.facility}
              required
            />
            <Input
              label={t('prisoners.cell')}
              value={form.cell}
              onChange={update('cell')}
              error={errors.cell}
            />
          </div>

          <Textarea
            label={t('common.notes')}
            value={form.notes}
            onChange={update('notes')}
            rows={3}
          />

          <div className="flex flex-wrap gap-2 pt-2">
            <Button type="submit" loading={submitting}>
              {t('action.create')}
            </Button>
            <Button type="button" variant="secondary" onClick={() => navigate('/prisoners')}>
              {t('action.cancel')}
            </Button>
          </div>
        </form>
      </Card>
    </>
  );
}
