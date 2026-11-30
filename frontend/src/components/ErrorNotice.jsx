import { useI18n } from '../i18n/I18nProvider';

export function ErrorNotice({ error }) {
  const { errorText } = useI18n();
  if (!error) return null;
  return (
    <p className="notice notice--error" role="alert">
      {errorText(error)}
    </p>
  );
}
