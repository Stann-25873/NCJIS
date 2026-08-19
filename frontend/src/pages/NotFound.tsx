import { Link } from 'react-router-dom';
import { ExclamationTriangleIcon } from '@heroicons/react/24/outline';
import { useI18n } from '@/i18n/LanguageContext';
import { Button } from '@/components/ui';

export default function NotFound() {
  const { t } = useI18n();

  return (
    <div className="flex min-h-[60vh] flex-col items-center justify-center gap-3 text-center">
      <ExclamationTriangleIcon className="h-12 w-12 text-amber-500" />
      <p className="text-4xl font-semibold text-slate-900">404</p>
      <p className="text-lg font-medium text-slate-800">{t('notFound.title')}</p>
      <p className="max-w-sm text-sm text-slate-500">{t('notFound.message')}</p>
      <Link to="/" className="mt-2">
        <Button>{t('nav.dashboard')}</Button>
      </Link>
    </div>
  );
}
