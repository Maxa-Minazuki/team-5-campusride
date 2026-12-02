import { useEffect } from 'react';
import { api } from '../../api/client';
import { useI18n } from '../../i18n/I18nProvider';
import { useRealtime } from '../../realtime/RealtimeProvider';
import { useAsync } from '../../lib/useAsync';
import { StatusBadge } from '../../components/StatusBadge';
import { Avatar } from '../../components/Avatar';
import { ErrorNotice } from '../../components/ErrorNotice';
import { useAction } from './useAction';

const EDITABLE = ['OPEN', 'FULL'];

export function DriverPanel({ trip, onChanged }) {
  const { t, formatDateTime } = useI18n();
  const { subscribe } = useRealtime();
  const { busy, error, run } = useAction();
  const requests = useAsync(() => api.get(`/trips/${trip.id}/bookings`), [trip.id, trip.status, trip.availableSeats]);
  const reloadRequests = requests.reload;

  useEffect(
    () => subscribe('notification', (n) => n.tripId === trip.id && reloadRequests()),
    [subscribe, trip.id, reloadRequests],
  );

  const act = (path, confirmText) => {
    if (confirmText && !window.confirm(confirmText)) return;
    run(() => api.post(path).then(() => {
      onChanged();
      reloadRequests();
    }));
  };

  const editable = EDITABLE.includes(trip.status);
  const list = requests.data ?? [];

  return (
    <section className="panel panel--outline stack">
      <p className="notice">{t('trip.yourTrip')}</p>
      <h2>{t('trip.requests')}</h2>
      {list.length === 0 && <p className="muted small">{t('trip.noRequests')}</p>}
      <ul className="requests">
        {list.map((b) => (
          <li key={b.id} className="request">
            <Avatar name={b.passenger.fullName} />
            <div className="request__who">
              <strong>{b.passenger.fullName}</strong>
              <div className="small muted">
                {t('trip.seats')}: {b.seats}, {formatDateTime(b.createdAt)}
              </div>
            </div>
            {b.status === 'PENDING' && editable ? (
              <div className="row">
                <button type="button" className="btn btn--primary btn--small" disabled={busy}
                  onClick={() => act(`/bookings/${b.id}/confirm`)}>
                  {t('trip.confirm')}
                </button>
                <button type="button" className="btn btn--ghost btn--small" disabled={busy}
                  onClick={() => act(`/bookings/${b.id}/reject`)}>
                  {t('trip.reject')}
                </button>
              </div>
            ) : (
              <StatusBadge status={b.status} />
            )}
          </li>
        ))}
      </ul>
      <ErrorNotice error={error} />
      <div className="row">
        {editable && (
          <button type="button" className="btn btn--primary" disabled={busy} onClick={() => act(`/trips/${trip.id}/start`)}>
            {t('trip.start')}
          </button>
        )}
        {trip.status === 'IN_PROGRESS' && (
          <button type="button" className="btn btn--primary" disabled={busy} onClick={() => act(`/trips/${trip.id}/complete`)}>
            {t('trip.complete')}
          </button>
        )}
        {editable && (
          <button type="button" className="btn btn--danger" disabled={busy}
            onClick={() => act(`/trips/${trip.id}/cancel`, t('trip.cancelConfirm'))}>
            {t('trip.cancel')}
          </button>
        )}
      </div>
      {editable && <p className="small muted">{t('trip.startHint')}</p>}
    </section>
  );
}
