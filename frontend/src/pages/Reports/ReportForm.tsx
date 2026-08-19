import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { toast } from 'react-toastify';
import { useI18n } from '@/i18n/LanguageContext';
import { reportService } from '@/services';
import { errorMessage, fieldErrors } from '@/services/api';
import { PageHeader } from '@/components/layout/AppLayout';
import { Alert, Button, Card, Input, Select, Textarea } from '@/components/ui';
import { nowInput } from '@/utils/helpers';
import { REPORT_CATEGORIES } from '@/types';
import type { CreateReportRequest, ReportCategory } from '@/types';

const MIN_TITLE = 10;
const MIN_DESCRIPTION = 30;

/**
 * The citizen's report form.
 *
 * There is no author field: the backend takes the filing citizen from the token, so
 * filing in someone else's name is not expressible from here or anywhere else.
 */
export default function ReportForm() {
  const { t, label } = useI18n();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    category: '' as ReportCategory | '',
    title: '',
    description: '',
    location: '',
    dateIncident: nowInput(),
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const update =
    (field: keyof typeof form) =>
    (
      event: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>,
    ) => {
      setForm((previous) => ({ ...previous, [field]: event.target.value }));
      // Clear the field's error as soon as the user starts fixing it.
      setErrors((previous) => ({ ...previous, [field]: '' }));
    };

  const validate = () => {
    const next: Record<string, string> = {};

    if (!form.category) next.category = t('validation.required');

    if (!form.title.trim()) next.title = t('validation.required');
    else if (form.title.trim().length < MIN_TITLE)
      next.title = t('validation.minLength', MIN_TITLE);

    if (!form.description.trim()) next.description = t('validation.required');
    else if (form.description.trim().length < MIN_DESCRIPTION)
      next.description = t('validation.minLength', MIN_DESCRIPTION);

    if (!form.location.trim()) next.location = t('validation.required');

    if (!form.dateIncident) next.dateIncident = t('validation.required');
    else if (new Date(form.dateIncident) > new Date()) next.dateIncident = t('validation.notFuture');

    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setFormError(null);
    if (!validate()) return;

    setSubmitting(true);
    try {
      const body: CreateReportRequest = {
        category: form.category as ReportCategory,
        title: form.title.trim(),
        description: form.description.trim(),
        location: form.location.trim(),
        dateIncident: new Date(form.dateIncident).toISOString(),
      };
      const created = await reportService.create(body);
      toast.success(t('reports.created.success', created.reference));
      navigate(`/reports/${created.id}`, { replace: true });
    } catch (error) {
      setErrors((previous) => ({ ...previous, ...fieldErrors(error) }));
      setFormError(errorMessage(error, t('error.saveFailed'), t('error.network')));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <PageHeader title={t('reports.new')} description={t('reports.emptyHint')} />

      <Card className="max-w-3xl">
        <form onSubmit={submit} noValidate className="space-y-4">
          {formError && <Alert tone="danger">{formError}</Alert>}

          <Select
            label={t('common.category')}
            placeholder={`— ${t('common.category')} —`}
            value={form.category}
            onChange={update('category')}
            error={errors.category}
            options={REPORT_CATEGORIES.map((value) => ({
              value,
              label: label('reportCategory', value),
            }))}
            required
          />

          <Input
            label={t('common.title')}
            value={form.title}
            onChange={update('title')}
            error={errors.title}
            hint={t('reports.form.titleHint')}
            maxLength={200}
            required
          />

          <Textarea
            label={t('common.description')}
            value={form.description}
            onChange={update('description')}
            error={errors.description}
            hint={t('reports.form.descriptionHint')}
            rows={6}
            required
          />

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input
              label={t('common.location')}
              value={form.location}
              onChange={update('location')}
              error={errors.location}
              maxLength={255}
              required
            />
            <Input
              label={t('reports.dateIncident')}
              type="datetime-local"
              value={form.dateIncident}
              onChange={update('dateIncident')}
              error={errors.dateIncident}
              hint={t('reports.form.dateHint')}
              max={nowInput()}
              required
            />
          </div>

          <div className="flex flex-wrap gap-2 pt-2">
            <Button type="submit" loading={submitting}>
              {t('action.submit')}
            </Button>
            <Button type="button" variant="secondary" onClick={() => navigate('/reports')}>
              {t('action.cancel')}
            </Button>
          </div>
        </form>
      </Card>
    </>
  );
}
