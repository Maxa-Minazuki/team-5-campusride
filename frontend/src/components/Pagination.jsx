import { useI18n } from '../i18n/I18nProvider';

export function Pagination({ page, totalPages, onChange }) {
  const { t } = useI18n();
  if (!totalPages || totalPages <= 1) return null;
  return (
    <nav className="row pagination" aria-label="pagination">
      <button type="button" className="btn btn--ghost btn--small" disabled={page === 0} onClick={() => onChange(page - 1)}>
        {t('common.prev')}
      </button>
      <span className="small muted">{t('common.page', { page: page + 1, total: totalPages })}</span>
      <button
        type="button"
        className="btn btn--ghost btn--small"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        {t('common.next')}
      </button>
    </nav>
  );
}
