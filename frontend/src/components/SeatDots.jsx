import { useI18n } from '../i18n/I18nProvider';

/** Seats as dots: filled = taken, hollow = free. */
export function SeatDots({ total, free }) {
  const { t } = useI18n();
  const label = free > 0 ? t('trip.seatsLeft', { count: free }) : t('trip.full');
  return (
    <span className="seats" title={label}>
      <span className="seats__dots" aria-hidden="true">
        {Array.from({ length: total }, (_, i) => (
          <span key={i} className={`seat ${i < total - free ? 'seat--taken' : 'seat--free'}`} />
        ))}
      </span>
      <span className="seats__label">{label}</span>
    </span>
  );
}
