import { useI18n } from '../i18n/I18nProvider';

/**
 * Form field. Server validation messages are English, so an invalid field shows the
 * translated hint (or a generic translated message) instead of the raw server text.
 */
export function Field({ id, label, hint, error, children }) {
  const { t } = useI18n();
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {children}
      {hint && !error && <span className="small muted">{hint}</span>}
      {error && <span className="field-error">{hint ?? t('error.VALIDATION_FAILED')}</span>}
    </div>
  );
}
