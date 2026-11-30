import { useI18n } from '../i18n/I18nProvider';

export function Price({ value }) {
  const { t } = useI18n();
  if (value === 0) return <span className="price">{t('common.free')}</span>;
  return <span className="price">{t('common.tenge', { value: value.toLocaleString('ru-RU') })}</span>;
}
