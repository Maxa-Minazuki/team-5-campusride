import { useEffect, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthProvider';
import { useI18n } from '../i18n/I18nProvider';
import { useAsync } from '../lib/useAsync';
import { ErrorNotice } from '../components/ErrorNotice';
import { Field } from '../components/Field';
import { useAction } from './trip/useAction';
import { TelegramCard } from './profile/TelegramCard';

function ProfileForm() {
  const { user, setUser } = useAuth();
  const { t, lang } = useI18n();
  const faculties = useAsync(() => api.get('/faculties'), []);
  const [form, setForm] = useState({ fullName: user.fullName, phone: user.phone ?? '', facultyId: user.faculty?.id ?? '' });
  const [saved, setSaved] = useState(false);
  const { busy, error, run } = useAction();
  const fieldErrors = error?.fieldErrors?.() ?? {};

  async function submit(event) {
    event.preventDefault();
    setSaved(false);
    const updated = await run(() =>
      api.put('/users/me', {
        fullName: form.fullName.trim(),
        phone: form.phone.trim() || null,
        facultyId: form.facultyId ? Number(form.facultyId) : null,
      }),
    );
    if (updated) {
      setUser(updated);
      setSaved(true);
    }
  }

  return (
    <form className="panel stack" onSubmit={submit}>
      <p className="row">
        <strong>{user.email}</strong>
        <span className="badge">{t(`role.${user.role}`)}</span>
        {user.ratingCount > 0 && <span className="stars-inline">★ {user.rating} ({user.ratingCount})</span>}
      </p>
      <Field id="fullName" label={t('auth.fullName')} error={fieldErrors.fullName}>
        <input id="fullName" className="input" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
      </Field>
      <Field id="phone" label={t('auth.phone')} error={fieldErrors.phone}>
        <input id="phone" className="input" type="tel" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
      </Field>
      <Field id="faculty" label={t('auth.faculty')}>
        <select id="faculty" className="select" value={form.facultyId} onChange={(e) => setForm({ ...form, facultyId: e.target.value })}>
          <option value="">—</option>
          {(faculties.data ?? []).map((f) => (
            <option key={f.id} value={f.id}>{lang === 'ru' ? f.nameRu : f.nameKk}</option>
          ))}
        </select>
      </Field>
      <ErrorNotice error={error} />
      {saved && <p className="notice" role="status">{t('profile.saved')}</p>}
      <button className="btn btn--primary" disabled={busy}>{t('profile.save')}</button>
    </form>
  );
}

const EMPTY_VEHICLE = { make: '', model: '', color: '', plateNumber: '', seats: 4 };

function Vehicles() {
  const { t } = useI18n();
  const { data, reload } = useAsync(() => api.get('/vehicles/my'), []);
  const [form, setForm] = useState(EMPTY_VEHICLE);
  const { busy, error, run } = useAction();
  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  async function add(event) {
    event.preventDefault();
    const created = await run(() => api.post('/vehicles', { ...form, seats: Number(form.seats) }));
    if (created) {
      setForm(EMPTY_VEHICLE);
      reload();
    }
  }

  return (
    <section className="stack">
      <h2>{t('profile.vehicles')}</h2>
      <ul className="vehicle-list">
        {(data ?? []).map((v) => (
          <li key={v.id} className="vehicle">
            <span>{v.make} {v.model}, {v.color}</span>
            <span className="plate">{v.plateNumber}</span>
            <span className="small muted">{t('profile.vehicleSeats')}: {v.seats}</span>
            <button type="button" className="btn btn--ghost btn--small" disabled={busy}
              onClick={() => run(() => api.delete(`/vehicles/${v.id}`).then(reload))}>
              {t('profile.removeVehicle')}
            </button>
          </li>
        ))}
      </ul>
      <form className="panel stack" onSubmit={add}>
        <div className="form-grid">
          <Field id="make" label={t('profile.make')}><input id="make" className="input" required maxLength={50} value={form.make} onChange={set('make')} /></Field>
          <Field id="model" label={t('profile.model')}><input id="model" className="input" required maxLength={50} value={form.model} onChange={set('model')} /></Field>
          <Field id="color" label={t('profile.color')}><input id="color" className="input" required maxLength={30} value={form.color} onChange={set('color')} /></Field>
          <Field id="plate" label={t('profile.plate')}><input id="plate" className="input" required placeholder="123 ABC 02" value={form.plateNumber} onChange={set('plateNumber')} /></Field>
          <Field id="vseats" label={t('profile.vehicleSeats')}><input id="vseats" className="input" type="number" min={1} max={8} value={form.seats} onChange={set('seats')} /></Field>
        </div>
        <ErrorNotice error={error} />
        <button className="btn btn--primary" disabled={busy}>{t('create.addVehicle')}</button>
      </form>
    </section>
  );
}

function ReceivedRatings({ userId }) {
  const { t, formatDateTime } = useI18n();
  const { data } = useAsync(() => api.get(`/users/${userId}/ratings?size=20`), [userId]);
  return (
    <section className="stack">
      <h2>{t('profile.ratings')}</h2>
      {data?.content.length === 0 && <p className="muted">{t('profile.noRatings')}</p>}
      <ul className="review-list">
        {(data?.content ?? []).map((r) => (
          <li key={r.id} className="review">
            <span className="stars-inline">{'★'.repeat(r.score)}</span>
            <strong>{r.raterName}</strong>
            {r.comment && <p>{r.comment}</p>}
            <span className="small muted">{formatDateTime(r.createdAt)}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}

export default function ProfilePage() {
  const { user, refresh } = useAuth();
  const { t } = useI18n();
  useEffect(() => {
    refresh().catch(() => {});
  }, [refresh]);

  return (
    <main className="page profile">
      <h1>{t('profile.title')}</h1>
      <div className="profile__grid">
        <div className="stack">
          <ProfileForm key={user.id} />
          <TelegramCard />
          <ReceivedRatings userId={user.id} />
        </div>
        {user.role === 'DRIVER' && <Vehicles />}
      </div>
    </main>
  );
}
