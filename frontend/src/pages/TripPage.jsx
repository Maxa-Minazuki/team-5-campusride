import { useEffect } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';
import { useRealtime } from '../realtime/RealtimeProvider';
import { useAsync } from '../lib/useAsync';
import { MapView, tripToRoute } from '../components/MapView';
import { SeatDots } from '../components/SeatDots';
import { Price } from '../components/Price';
import { StatusBadge } from '../components/StatusBadge';
import { ErrorNotice } from '../components/ErrorNotice';
import { PassengerActions } from './trip/PassengerActions';
import { DriverPanel } from './trip/DriverPanel';
import { ChatPanel } from './trip/ChatPanel';
import { RatingPanel } from './trip/RatingPanel';
import { ParticipantsPanel } from './trip/ParticipantsPanel';
import { Avatar } from '../components/Avatar';

export default function TripPage() {
  const { id } = useParams();
  const { t, lang, formatTime, formatDay } = useI18n();
  const { subscribe } = useRealtime();
  const { data, error, loading, reload } = useAsync(() => api.get(`/trips/${id}`), [id]);

  // Booking decisions and lifecycle changes of this trip arrive as notifications.
  useEffect(
    () => subscribe('notification', (n) => String(n.tripId) === id && reload()),
    [subscribe, id, reload],
  );

  if (loading && !data) return <p className="page muted">{t('common.loading')}</p>;
  if (error?.status === 404) {
    return (
      <main className="page page--narrow empty">
        <h1>{t('trip.notFound')}</h1>
        <Link to="/trips">{t('trip.back')}</Link>
      </main>
    );
  }
  if (error) return <main className="page"><ErrorNotice error={error} /></main>;

  const { trip, viewer } = data;
  const faculty = trip.driver.faculty && (lang === 'ru' ? trip.driver.faculty.nameRu : trip.driver.faculty.nameKk);

  return (
    <main className="page trip">
      <Link to="/trips" className="small">
        {t('trip.back')}
      </Link>

      <header className="trip__head">
        <div className="trip__when">
          <span className="trip__clock">{formatTime(trip.departureTime)}</span>
          <span className="muted">{formatDay(trip.departureTime)}</span>
        </div>
        <ol className="route route--large">
          <li className="route__stop route__stop--from">{trip.origin.address}</li>
          <li className="route__stop route__stop--to">{trip.destination.address}</li>
        </ol>
        <div className="trip__meta">
          <StatusBadge status={trip.status} />
          <Price value={trip.pricePerSeat} />
          <span className="small muted">{t('trip.perSeat')}</span>
          <SeatDots total={trip.totalSeats} free={trip.availableSeats} />
        </div>
      </header>

      <div className="trip__grid">
        <div className="stack">
          <MapView className="map--trip" routes={[tripToRoute(trip, true)]} />
          <section className="panel driver-card">
            <h2 className="small muted">{t('trip.driver')}</h2>
            <p className="driver-card__name">
              <Avatar name={trip.driver.fullName} />
              {trip.driver.fullName}
              {trip.driver.ratingCount > 0 && (
                <span className="stars-inline">
                  ★ {trip.driver.rating} <span className="muted small">{t('rating.count', { count: trip.driver.ratingCount })}</span>
                </span>
              )}
            </p>
            {faculty && <p className="small muted">{faculty}</p>}
            <h2 className="small muted">{t('trip.car')}</h2>
            <p>
              {trip.vehicle.make} {trip.vehicle.model}, {trip.vehicle.color}
              <span className="plate">{trip.vehicle.plateNumber}</span>
            </p>
            {trip.notes && (
              <>
                <h2 className="small muted">{t('trip.notes')}</h2>
                <p>{trip.notes}</p>
              </>
            )}
          </section>
        </div>

        <div className="stack">
          {viewer.driver ? (
            <DriverPanel trip={trip} onChanged={reload} />
          ) : (
            <PassengerActions trip={trip} viewer={viewer} onChanged={reload} />
          )}
          {viewer.canChat && <ChatPanel trip={trip} />}
          {viewer.canChat && <ParticipantsPanel trip={trip} />}
          {viewer.canChat && trip.status === 'COMPLETED' && <RatingPanel tripId={trip.id} />}
        </div>
      </div>
    </main>
  );
}
