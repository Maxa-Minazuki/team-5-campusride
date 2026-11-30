import { useCallback, useState } from 'react';
import { api, query } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';
import { shorten } from '../components/AddressPicker';

const COORD_DIGITS = 5;

/**
 * "Pick a point on the map" mode. The clicked point gets an address from reverse
 * geocoding; if the provider is unavailable the coordinates themselves are used.
 */
export function usePointPicker(onPicked) {
  const { lang } = useI18n();
  const [mode, setMode] = useState(null);

  const toggle = useCallback((kind) => setMode((current) => (current === kind ? null : kind)), []);

  const pick = useCallback(
    async ({ lat, lng }) => {
      const kind = mode;
      setMode(null);
      const fallback = `${lat.toFixed(COORD_DIGITS)}, ${lng.toFixed(COORD_DIGITS)}`;
      onPicked(kind, { address: fallback, lat, lng });
      try {
        const place = await api.get(`/geo/reverse${query({ lat, lng, lang })}`);
        if (place?.label) onPicked(kind, { address: shorten(place.label), lat, lng });
      } catch {
        /* keep the coordinate label */
      }
    },
    [mode, lang, onPicked],
  );

  return { mode, toggle, pick };
}
