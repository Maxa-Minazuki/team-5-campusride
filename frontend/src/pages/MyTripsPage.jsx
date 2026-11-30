import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthProvider';
import { useI18n } from '../i18n/I18nProvider';
import { useAsync } from '../lib/useAsync';
import { TripTicket } from '../components/TripTicket';
import { StatusBadge } from '../components/StatusBadge';
import { Pagination } from '../components/Pagination';
import { ErrorNotice } from '../components/ErrorNotice';

function BookingsTab() {
  const { t, formatDateTime } = useI18n();
  const [page, setPage] = useState(0);
  const { data, error } = useAsync(() => api.get(`/bookings/my?page=${page}&size=10`), [page]);
  if (error) return <ErrorNotice error={error} />;
  if (!data) return <p className="muted">{t('common.loading')}</p>;
  if (data.content.length === 0) {
    return (
      <div className="empty">
        <p>{t('my.noBookings')}</p>
        <Link to="/trips" className="btn btn--primary">{t('nav.search')}</Link>
      </div>
    );
  }
  return (
    <>
      <ul className="booking-list">
        {data.content.map((b) => (
          <li key={b.id}>
            <Link to={`/trips/${b.tripId}`} className="booking-row">
              <span className="booking-row__time">{formatDateTime(b.trip.departureTime)}</span>
              <span className="booking-row__route">
                {b.trip.originAddress} — {b.trip.destinationAddress}
              </span>
              <span className="small muted">{b.trip.driverName}</span>
              <span className="row">
                <StatusBadge status={b.status} />
                {b.status === 'CONFIRMED' && b.trip.status !== 'OPEN' && b.trip.status !== 'FULL' && (
                  <StatusBadge status={b.trip.status} />
                )}
              </span>
            </Link>
          </li>
        ))}
      </ul>
      <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />
    </>
  );
}

function DrivingTab() {
  const { t } = useI18n();
  const [page, setPage] = useState(0);
  const { data, error } = useAsync(() => api.get(`/trips/my?page=${page}&size=10`), [page]);
  if (error) return <ErrorNotice error={error} />;
  if (!data) return <p className="muted">{t('common.loading')}</p>;
  if (data.content.length === 0) {
    return (
      <div className="empty">
        <p>{t('my.noTrips')}</p>
        <Link to="/trips/new" className="btn btn--primary">{t('nav.create')}</Link>
      </div>
    );
  }
  return (
    <>
      <div className="ticket-list">
        {data.content.map((trip) => (
          <TripTicket key={trip.id} trip={trip} showStatus />
        ))}
      </div>
      <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />
    </>
  );
}

export default function MyTripsPage() {
  const { user } = useAuth();
  const { t } = useI18n();
  const isDriver = user.role === 'DRIVER';
  const [tab, setTab] = useState(isDriver ? 'driving' : 'bookings');

  return (
    <main className="page">
      <h1>{t('my.title')}</h1>
      <div className="tabs" role="tablist">
        {isDriver && (
          <button type="button" role="tab" className="tab" aria-selected={tab === 'driving'} onClick={() => setTab('driving')}>
            {t('my.driving')}
          </button>
        )}
        <button type="button" role="tab" className="tab" aria-selected={tab === 'bookings'} onClick={() => setTab('bookings')}>
          {t('my.bookings')}
        </button>
      </div>
      {tab === 'driving' ? <DrivingTab /> : <BookingsTab />}
    </main>
  );
}
