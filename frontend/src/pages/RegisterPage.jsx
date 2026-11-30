import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../auth/AuthProvider';
import { useI18n } from '../i18n/I18nProvider';
import { api } from '../api/client';
import { ErrorNotice } from '../components/ErrorNotice';
import { Field } from '../components/Field';

export default function RegisterPage() {
  const { register } = useAuth();
  const { t, lang } = useI18n();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [faculties, setFaculties] = useState([]);
  const [form, setForm] = useState({
    email: '',
    password: '',
    fullName: '',
    role: params.get('role') === 'DRIVER' ? 'DRIVER' : 'PASSENGER',
    facultyId: '',
    phone: '',
  });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api.get('/faculties').then(setFaculties).catch(() => setFaculties([]));
  }, []);

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value });
  const fieldErrors = error?.fieldErrors?.() ?? {};

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const user = await register({
        ...form,
        email: form.email.trim(),
        facultyId: form.facultyId ? Number(form.facultyId) : null,
        phone: form.phone.trim() || null,
      });
      navigate(user.role === 'DRIVER' ? '/profile' : '/trips', { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="page page--narrow">
      <h1>{t('auth.registerTitle')}</h1>
      <form className="stack" onSubmit={submit} noValidate>
        <fieldset className="role-switch">
          <legend>{t('auth.role')}</legend>
          {['PASSENGER', 'DRIVER'].map((role) => (
            <label key={role} className={`role-switch__option ${form.role === role ? 'is-on' : ''}`}>
              <input type="radio" name="role" value={role} checked={form.role === role} onChange={set('role')} />
              {t(role === 'DRIVER' ? 'auth.roleDriver' : 'auth.rolePassenger')}
            </label>
          ))}
        </fieldset>
        <Field id="fullName" label={t('auth.fullName')} error={fieldErrors.fullName}>
          <input id="fullName" className="input" autoComplete="name" value={form.fullName} onChange={set('fullName')} />
        </Field>
        <Field id="email" label={t('auth.email')} error={fieldErrors.email}>
          <input
            id="email"
            className="input"
            type="email"
            autoComplete="email"
            placeholder="name@campus.edu.kz"
            value={form.email}
            onChange={set('email')}
          />
        </Field>
        <Field id="password" label={t('auth.password')} hint={t('auth.passwordHint')} error={fieldErrors.password}>
          <input
            id="password"
            className="input"
            type="password"
            autoComplete="new-password"
            value={form.password}
            onChange={set('password')}
          />
        </Field>
        <Field id="facultyId" label={t('auth.faculty')}>
          <select id="facultyId" className="select" value={form.facultyId} onChange={set('facultyId')}>
            <option value="">—</option>
            {faculties.map((f) => (
              <option key={f.id} value={f.id}>
                {lang === 'ru' ? f.nameRu : f.nameKk}
              </option>
            ))}
          </select>
        </Field>
        <Field id="phone" label={t('auth.phone')} error={fieldErrors.phone}>
          <input id="phone" className="input" type="tel" placeholder="+77011234567" value={form.phone} onChange={set('phone')} />
        </Field>
        <ErrorNotice error={error} />
        <button className="btn btn--primary btn--block" disabled={busy}>
          {t('auth.submitRegister')}
        </button>
        <p className="small muted">
          {t('auth.haveAccount')} <Link to="/login">{t('nav.login')}</Link>
        </p>
      </form>
    </main>
  );
}
