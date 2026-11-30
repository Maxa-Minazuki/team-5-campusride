import { describe, expect, it } from 'vitest';
import { dictionaries } from './dictionaries';
import { translate } from './I18nProvider';
import { formatDateTime, formatDay, formatTime } from './dates';

describe('translations', () => {
  it('has the same keys in Kazakh and Russian', () => {
    const kk = Object.keys(dictionaries.kk).sort();
    const ru = Object.keys(dictionaries.ru).sort();
    expect(ru).toEqual(kk);
  });

  it('fills placeholders and falls back to the key', () => {
    expect(translate('ru', 'trip.seatsLeft', { count: 2 })).toBe('Свободно мест: 2');
    expect(translate('kk', 'unknown.key')).toBe('unknown.key');
  });

  it('translates every backend error code shown to users', () => {
    ['TRIP_FULL', 'ALREADY_BOOKED', 'OWN_TRIP', 'TOO_EARLY_TO_START', 'NETWORK'].forEach((code) => {
      expect(dictionaries.kk[`error.${code}`]).toBeTruthy();
      expect(dictionaries.ru[`error.${code}`]).toBeTruthy();
    });
  });
});

describe('dates in Almaty time', () => {
  // 2026-12-07 03:10 UTC is Monday 08:10 in Almaty (UTC+5).
  const iso = '2026-12-07T03:10:00Z';

  it('formats time and day without relying on browser locale data', () => {
    expect(formatTime(iso)).toBe('08:10');
    expect(formatDay('kk', iso)).toBe('дс, 7 жел');
    expect(formatDay('ru', iso)).toBe('пн, 7 дек');
  });

  it('switches the date when Almaty is already on the next day', () => {
    expect(formatDateTime('ru', '2026-12-31T20:30:00Z')).toBe('1 янв, 01:30');
  });
});
