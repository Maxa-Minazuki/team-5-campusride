import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';
import { useAsync } from '../lib/useAsync';
import { usePointPicker } from '../lib/usePointPicker';
import { AddressPicker } from '../components/AddressPicker';
import { MapView } from '../components/MapView';
import { ErrorNotice } from '../components/ErrorNotice';
import { Field } from '../components/Field';

const MIN_LEAD_MINUTES = 15;
const DEFAULT_LEAD_HOURS = 2;
const MS_PER_MINUTE = 60_000;

/** Value for an <input type="datetime-local"> in the browser's time zone. */
function localInputValue(date) {
  const shifted = new Date(date.getTime() - date.getTimezoneOffset() * MS_PER_MINUTE);
  return shifted.toISOString().slice(0, 16);
}

export default function CreateTripPage() {
  const { t } = useI18n();
  const navigate = useNavigate();
  const vehicles = useAsync(() => api.get('/vehicles/my'), []);
  const [form, setForm] = useState(() => ({
    vehicleId: '',
    from: null,
    to: null,
    departure: localInputValue(new Date(Date.now() + DEFAULT_LEAD_HOURS * 60 * MS_PER_MINUTE)),
    seats: 3,
    price: 400,
    notes: '',
  }));
  const [minDeparture] = useState(() => localInputValue(new Date(Date.now() + MIN_LEAD_MINUTES * MS_PER_MINUTE)));
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (field, value) => setForm((f) => ({ ...f, [field]: value }));
  const picker = usePointPicker((kind, place) => set(kind, place));

  const list = vehicles.data ?? [];
  const vehicle = list.find((v) => String(v.id) === String(form.vehicleId)) ?? list[0];
  const maxSeats = vehicle?.seats ?? 4;
  const fieldErrors = error?.fieldErrors?.() ?? {};

  async function submit(event) {
    event.preventDefault();
    if (!form.from || !form.to) {
      setError({ message: t('create.pointMissing') });
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const trip = await api.post('/trips', {
        vehicleId: vehicle.id,
        originAddress: form.from.address,
        originLat: form.from.lat,
        originLng: form.from.lng,
        destinationAddress: form.to.address,
        destinationLat: form.to.lat,
        destinationLng: form.to.lng,
        departureTime: new Date(form.departure).toISOString(),
        seats: Math.min(Number(form.seats), maxSeats),
        pricePerSeat: Number(form.price),
        notes: form.notes.trim() || null,
      });
      navigate(`/trips/${trip.id}`);
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  if (vehicles.loading) return <p className="page muted">{t('common.loading')}</p>;
  if (list.length === 0) {
    return (
      <main className="page page--narrow empty">
        <h1>{t('create.title')}</h1>
        <p>{t('create.noVehicle')}</p>
        <Link to="/profile" className="btn btn--primary">{t('create.addVehicle')}</Link>
      </main>
    );
  }

  const pins = [
    form.from && { ...form.from, kind: 'from', label: form.from.address },
    form.to && { ...form.to, kind: 'to', label: form.to.address },
  ].filter(Boolean);

  return (
    <main className="page create">
      <h1>{t('create.title')}</h1>
      <div className="create__grid">
        <form className="stack" onSubmit={submit}>
          <AddressPicker kind="from" label={t('create.fromAddress')} placeholder={t('search.fromPlaceholder')}
            value={form.from} onChange={(v) => set('from', v)}
            onPickOnMap={() => picker.toggle('from')} picking={picker.mode === 'from'} />
          <AddressPicker kind="to" label={t('create.toAddress')} placeholder={t('search.fromPlaceholder')}
            value={form.to} onChange={(v) => set('to', v)}
            onPickOnMap={() => picker.toggle('to')} picking={picker.mode === 'to'} />
          <div className="form-grid">
            <Field id="vehicle" label={t('create.vehicle')}>
              <select id="vehicle" className="select" value={vehicle.id} onChange={(e) => set('vehicleId', e.target.value)}>
                {list.map((v) => (
                  <option key={v.id} value={v.id}>{v.make} {v.model}, {v.plateNumber}</option>
                ))}
              </select>
            </Field>
            <Field id="departure" label={t('create.departure')} error={fieldErrors.departureTime}>
              <input id="departure" type="datetime-local" className="input" min={minDeparture}
                value={form.departure} onChange={(e) => set('departure', e.target.value)} required />
            </Field>
            <Field id="seats" label={t('create.seats')} error={fieldErrors.seats}>
              <input id="seats" type="number" className="input" min={1} max={maxSeats}
                value={form.seats} onChange={(e) => set('seats', e.target.value)} required />
            </Field>
            <Field id="price" label={t('create.price')} error={fieldErrors.pricePerSeat}>
              <input id="price" type="number" className="input" min={0} max={100000} step={50}
                value={form.price} onChange={(e) => set('price', e.target.value)} required />
            </Field>
          </div>
          <Field id="notes" label={t('create.notes')}>
            <textarea id="notes" className="textarea" maxLength={500} value={form.notes}
              onChange={(e) => set('notes', e.target.value)} />
          </Field>
          <ErrorNotice error={error} />
          <button className="btn btn--primary" disabled={busy}>{t('create.submit')}</button>
        </form>
        <div className="create__map">
          <p className="small muted">{picker.mode ? t('search.mapHint') : t('create.pickOnMap')}</p>
          <MapView className="map--create" pins={pins} onPick={picker.mode ? picker.pick : undefined} />
        </div>
      </div>
    </main>
  );
}
