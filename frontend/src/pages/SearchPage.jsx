import { useCallback, useEffect, useState } from 'react';
import { api, query } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';
import { MapView, tripToRoute } from '../components/MapView';
import { TripTicket } from '../components/TripTicket';
import { Pagination } from '../components/Pagination';
import { ErrorNotice } from '../components/ErrorNotice';
import { usePointPicker } from '../lib/usePointPicker';
import { SearchFilters } from './search/SearchFilters';

const PAGE_SIZE = 10;
const EMPTY_FILTERS = { from: null, to: null, radiusKm: 3, date: '', strategy: 'earliest' };

export function buildQuery(filters, page) {
  const { from, to, radiusKm, date, strategy } = filters;
  return query({
    originLat: from?.lat,
    originLng: from?.lng,
    destinationLat: to?.lat,
    destinationLng: to?.lng,
    radiusKm: from || to ? radiusKm : undefined,
    date,
    strategy: strategy === 'nearest' && !from ? 'earliest' : strategy,
    page,
    size: PAGE_SIZE,
  });
}

/** Loads one page of results for the applied filters; stale responses are ignored. */
function useTripSearch(applied, page) {
  const [state, setState] = useState({ result: null, error: null });
  useEffect(() => {
    let current = true;
    api
      .get(`/trips${buildQuery(applied, page)}`)
      .then((result) => current && setState({ result, error: null }))
      .catch((error) => current && setState((s) => ({ ...s, error })));
    return () => {
      current = false;
    };
  }, [applied, page]);
  return state;
}

export default function SearchPage() {
  const { t } = useI18n();
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [applied, setApplied] = useState(EMPTY_FILTERS);
  const [page, setPage] = useState(0);
  const [hovered, setHovered] = useState(null);
  const { result, error } = useTripSearch(applied, page);

  const update = useCallback((field, value) => {
    setFilters((f) => {
      const next = { ...f, [field]: value };
      // Choosing a pickup point makes "nearest to me" the natural ordering.
      if (field === 'from' && value && f.strategy === 'earliest') next.strategy = 'nearest';
      return next;
    });
  }, []);
  const picker = usePointPicker(update);

  function apply() {
    setPage(0);
    setApplied(filters);
  }

  function reset() {
    setFilters(EMPTY_FILTERS);
    setApplied(EMPTY_FILTERS);
    setPage(0);
  }

  const trips = result?.content ?? [];
  const pins = [
    filters.from && { ...filters.from, kind: 'from', label: filters.from.address },
    filters.to && { ...filters.to, kind: 'to', label: filters.to.address },
  ].filter(Boolean);

  return (
    <main className="search">
      <section className="search__panel">
        <h1 className="search__title">{t('search.title')}</h1>
        <SearchFilters filters={filters} update={update} picker={picker} onApply={apply} onReset={reset} />
        <ErrorNotice error={error} />
        {result && (
          <p className="small muted" aria-live="polite">
            {t('search.found', { count: result.totalElements })}
          </p>
        )}
        {result && trips.length === 0 && <p className="empty muted">{t('search.empty')}</p>}
        <div className="ticket-list">
          {trips.map((trip) => (
            <TripTicket key={trip.id} trip={trip} active={hovered === trip.id} onHover={setHovered} />
          ))}
        </div>
        <Pagination page={page} totalPages={result?.totalPages} onChange={setPage} />
      </section>

      <section className="search__map" aria-label="map">
        {picker.mode && <p className="map__hint">{t('search.mapHint')}</p>}
        <MapView
          routes={trips.map((trip) => tripToRoute(trip, hovered === trip.id))}
          pins={pins}
          onPick={picker.mode ? picker.pick : undefined}
          onRouteClick={setHovered}
        />
      </section>
    </main>
  );
}
