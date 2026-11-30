import { useState } from 'react';
import { api } from '../../api/client';
import { useI18n } from '../../i18n/I18nProvider';
import { StatusBadge } from '../../components/StatusBadge';
import { ErrorNotice } from '../../components/ErrorNotice';
import { Price } from '../../components/Price';
import { useAction } from './useAction';

const MAX_SEATS_PER_BOOKING = 4;
const EDITABLE = ['OPEN', 'FULL'];

export function PassengerActions({ trip, viewer, onChanged }) {
  const { t } = useI18n();
  const { busy, error, run } = useAction();
  const [seats, setSeats] = useState(1);
  const maxSeats = Math.min(MAX_SEATS_PER_BOOKING, trip.availableSeats);

  if (viewer.booking) {
    return (
      <section className="panel panel--outline stack">
        <h2>{t('trip.myBooking')}</h2>
        <p className="row">
          <StatusBadge status={viewer.booking.status} />
          <span>{t('trip.seats')}: {viewer.booking.seats}</span>
        </p>
        {viewer.booking.status === 'PENDING' && <p className="notice">{t('trip.booked')}</p>}
        <ErrorNotice error={error} />
        {EDITABLE.includes(trip.status) && (
          <button
            type="button"
            className="btn btn--danger"
            disabled={busy}
            onClick={() => run(() => api.post(`/bookings/${viewer.booking.id}/cancel`).then(onChanged))}
          >
            {t('trip.cancelBooking')}
          </button>
        )}
      </section>
    );
  }

  if (!viewer.canBook) return null;

  return (
    <section className="panel panel--outline stack">
      <h2>{t('trip.book')}</h2>
      <div className="row">
        <div className="field">
          <label htmlFor="seats">{t('trip.seats')}</label>
          <select id="seats" className="select" value={seats} onChange={(e) => setSeats(Number(e.target.value))}>
            {Array.from({ length: maxSeats }, (_, i) => i + 1).map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </select>
        </div>
        <p className="book-total">
          <Price value={trip.pricePerSeat * seats} />
        </p>
      </div>
      <ErrorNotice error={error} />
      <button
        type="button"
        className="btn btn--primary btn--block"
        disabled={busy}
        onClick={() => run(() => api.post(`/trips/${trip.id}/bookings`, { seats }).then(onChanged))}
      >
        {t('trip.book')}
      </button>
    </section>
  );
}
