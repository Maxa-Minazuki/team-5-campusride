import { useI18n } from '../../i18n/I18nProvider';
import { AddressPicker } from '../../components/AddressPicker';

const RADIUS_OPTIONS = [1, 3, 5, 10, 20];

export function SearchFilters({ filters, update, picker, onApply, onReset }) {
  const { t } = useI18n();

  return (
    <form
      className="search__form"
      onSubmit={(event) => {
        event.preventDefault();
        onApply();
      }}
    >
      <AddressPicker
        kind="from"
        label={t('search.from')}
        placeholder={t('search.fromPlaceholder')}
        value={filters.from}
        onChange={(v) => update('from', v)}
        onPickOnMap={() => picker.toggle('from')}
        picking={picker.mode === 'from'}
      />
      <AddressPicker
        kind="to"
        label={t('search.to')}
        placeholder={t('search.fromPlaceholder')}
        value={filters.to}
        onChange={(v) => update('to', v)}
        onPickOnMap={() => picker.toggle('to')}
        picking={picker.mode === 'to'}
      />
      <div className="search__options">
        <div className="field">
          <label htmlFor="radius">{t('search.radius')}</label>
          <select
            id="radius"
            className="select"
            value={filters.radiusKm}
            onChange={(e) => update('radiusKm', Number(e.target.value))}
          >
            {RADIUS_OPTIONS.map((km) => (
              <option key={km} value={km}>
                {t('common.km', { value: km })}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="date">{t('search.date')}</label>
          <input id="date" type="date" className="input" value={filters.date}
            onChange={(e) => update('date', e.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="strategy">{t('search.sort')}</label>
          <select id="strategy" className="select" value={filters.strategy}
            onChange={(e) => update('strategy', e.target.value)}>
            <option value="nearest" disabled={!filters.from}>{t('search.sort.nearest')}</option>
            <option value="earliest">{t('search.sort.earliest')}</option>
            <option value="faculty">{t('search.sort.faculty')}</option>
          </select>
        </div>
      </div>
      <div className="row">
        <button className="btn btn--primary">{t('search.submit')}</button>
        <button type="button" className="btn btn--ghost" onClick={onReset}>
          {t('search.reset')}
        </button>
      </div>
    </form>
  );
}
