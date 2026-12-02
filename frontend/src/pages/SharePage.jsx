import { Link, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';
import { useAsync } from '../lib/useAsync';
import { MapView } from '../components/MapView';
import { StatusBadge } from '../components/StatusBadge';
import { Avatar } from '../components/Avatar';
import { Icon } from '../components/Icon';

/** Public page opened from a share link: no login, no contact data. */
export default function SharePage() {
  const { token } = useParams();
  const { t, formatTime, formatDay } = useI18n();
  const { data, error, loading } = useAsync(() => api.get(`/public/trips/${encodeURIComponent(token)}`), [token]);

  if (loading && !data) return <p className="page muted">{t('common.loading')}</p>;
  if (error || !data) {
    return (
      <main className="page page--narrow empty">
        <h1>{t('share.notFound')}</h1>
        <Link to="/" className="btn btn--primary">{t('common.home')}</Link>
      </main>
    );
  }

  const route = {
    id: 'shared',
    highlighted: true,
    from: { lat: data.originLat, lng: data.originLng, label: data.originAddress },
    to: { lat: data.destinationLat, lng: data.destinationLng, label: data.destinationAddress },
  };

  return (
    <main className="page shared">
      <p className="shared__note">
        <Icon name="shield" size={20} /> {t('share.pageNote')}
      </p>
      <h1>{t('share.pageTitle')}</h1>
      <div className="trip__grid">
        <MapView className="map--trip" routes={[route]} />
        <section className="panel stack">
          <div className="row">
            <span className="trip__clock shared__clock">{formatTime(data.departureTime)}</span>
            <span className="muted">{formatDay(data.departureTime)}</span>
            <StatusBadge status={data.status} />
          </div>
          <ol className="route route--large">
            <li className="route__stop route__stop--from">{data.originAddress}</li>
            <li className="route__stop route__stop--to">{data.destinationAddress}</li>
          </ol>
          <div className="person">
            <Avatar name={data.driverName} size="lg" />
            <span className="person__text">
              <strong>{data.driverName}</strong>
              <span className="small muted">
                {t('trip.driver')}
                {data.driverRating > 0 && <span className="stars-inline">★ {data.driverRating}</span>}
              </span>
            </span>
          </div>
          <p>
            {data.vehicle}, {data.vehicleColor}
            <span className="plate">{data.plateNumber}</span>
          </p>
          <p className="small muted">{t('share.seatsTaken', { count: data.seatsTaken })}</p>
        </section>
      </div>
    </main>
  );
}
