import { Link } from 'react-router-dom';
import { useI18n } from '../i18n/I18nProvider';
import { SeatDots } from './SeatDots';
import { Price } from './Price';
import { StatusBadge } from './StatusBadge';
import { Avatar } from './Avatar';

export function formatDistance(t, meters) {
  if (meters === null || meters === undefined) return null;
  const KM = 1000;
  return meters < KM
    ? t('common.m', { value: Math.round(meters) })
    : t('common.km', { value: (meters / KM).toFixed(1) });
}

/**
 * The signature element of the interface: a trip shown as a ticket stub with the
 * departure time, a route line from the mint origin to the amber destination and seat dots.
 */
export function TripTicket({ trip, active = false, onHover, showStatus = false }) {
  const { t, formatTime, formatDay } = useI18n();
  const distance = formatDistance(t, trip.distanceMeters);

  return (
    <Link
      to={`/trips/${trip.id}`}
      className={`ticket${active ? ' ticket--active' : ''}`}
      onMouseEnter={() => onHover?.(trip.id)}
      onMouseLeave={() => onHover?.(null)}
      onFocus={() => onHover?.(trip.id)}
      onBlur={() => onHover?.(null)}
    >
      <div className="ticket__time">
        <span className="ticket__clock">{formatTime(trip.departureTime)}</span>
        <span className="ticket__day">{formatDay(trip.departureTime)}</span>
      </div>

      <ol className="route" aria-label={`${trip.origin.address} — ${trip.destination.address}`}>
        <li className="route__stop route__stop--from">{trip.origin.address}</li>
        <li className="route__stop route__stop--to">{trip.destination.address}</li>
      </ol>

      <div className="ticket__price">
        <Price value={trip.pricePerSeat} />
        <span className="small muted">{t('trip.perSeat')}</span>
      </div>

      <div className="ticket__foot">
        <span className="ticket__driver driver-chip">
          <Avatar name={trip.driver.fullName} size="sm" />
          {trip.driver.fullName}
          {trip.driver.ratingCount > 0 && <span className="stars-inline">★ {trip.driver.rating}</span>}
        </span>
        <span className="muted small">
          {trip.vehicle.make} {trip.vehicle.model}
        </span>
        {distance && <span className="ticket__distance small">{t('trip.away', { distance })}</span>}
        <span className="ticket__seats">
          {showStatus && <StatusBadge status={trip.status} />}
          <SeatDots total={trip.totalSeats} free={trip.availableSeats} />
        </span>
      </div>
    </Link>
  );
}
