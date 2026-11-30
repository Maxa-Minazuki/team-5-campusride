import { useEffect, useId, useRef, useState } from 'react';
import { api, query } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';

const MIN_QUERY = 3;
const DEBOUNCE_MS = 500;

/**
 * Address input with suggestions from the backend geocoding API.
 * value: { address, lat, lng } | null. The map can also set the value from outside.
 */
export function AddressPicker({ label, value, onChange, placeholder, kind = 'from', onPickOnMap, picking }) {
  const { t, lang } = useI18n();
  const id = useId();
  const [text, setText] = useState(value?.address ?? '');
  const [syncedAddress, setSyncedAddress] = useState(value?.address);
  const [suggestions, setSuggestions] = useState([]);
  const [open, setOpen] = useState(false);
  const typed = useRef(false);

  // A point picked on the map changes the value from outside: show its address.
  if (value?.address !== syncedAddress) {
    setSyncedAddress(value?.address);
    setText(value?.address ?? '');
  }

  const searchable = text.trim().length >= MIN_QUERY;
  const visible = searchable ? suggestions : [];

  useEffect(() => {
    if (!typed.current || !searchable) return undefined;
    const timer = setTimeout(() => {
      api
        .get(`/geo/search${query({ q: text.trim(), lang })}`)
        .then((places) => {
          setSuggestions(places);
          setOpen(true);
        })
        .catch(() => setSuggestions([]));
    }, DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [text, lang, searchable]);

  function choose(place) {
    typed.current = false;
    setOpen(false);
    onChange({ address: shorten(place.label), lat: place.lat, lng: place.lng });
  }

  return (
    <div className="field address">
      <label htmlFor={id}>
        <span className={`dot dot--${kind}`} aria-hidden="true" /> {label}
      </label>
      <div className="address__row">
        <input
          id={id}
          className="input"
          value={text}
          placeholder={placeholder}
          autoComplete="off"
          role="combobox"
          aria-expanded={open && visible.length > 0}
          aria-controls={`${id}-list`}
          onChange={(e) => {
            typed.current = true;
            setText(e.target.value);
            if (!e.target.value) onChange(null);
          }}
          onBlur={() => setTimeout(() => setOpen(false), 150)}
        />
        {onPickOnMap && (
          <button
            type="button"
            className={`btn btn--small ${picking ? 'btn--primary' : 'btn--ghost'}`}
            onClick={onPickOnMap}
            aria-pressed={picking}
          >
            {t(kind === 'to' ? 'search.pickTo' : 'search.pickFrom')}
          </button>
        )}
      </div>
      {open && visible.length > 0 && (
        <ul className="address__list" id={`${id}-list`} role="listbox">
          {visible.map((place) => (
            <li key={`${place.lat},${place.lng}`} role="option" aria-selected="false">
              <button type="button" onMouseDown={(e) => e.preventDefault()} onClick={() => choose(place)}>
                {place.label}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

/** Nominatim labels are long; the first three parts are enough to recognise the place. */
const LABEL_PARTS = 3;

export function shorten(label) {
  return label.split(',').slice(0, LABEL_PARTS).join(',').trim();
}
