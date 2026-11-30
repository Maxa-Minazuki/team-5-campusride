import { useState } from 'react';
import { api } from '../../api/client';
import { useI18n } from '../../i18n/I18nProvider';
import { useAsync } from '../../lib/useAsync';
import { ErrorNotice } from '../../components/ErrorNotice';
import { useAction } from './useAction';

const SCORES = [1, 2, 3, 4, 5];

function StarInput({ value, onChange, name }) {
  return (
    <div className="stars" role="radiogroup" aria-label={name}>
      {SCORES.map((score) => (
        <label key={score} className={score <= value ? 'is-on' : ''}>
          <input type="radio" name={name} value={score} checked={value === score} onChange={() => onChange(score)} />
          <span aria-hidden="true">★</span>
          <span className="visually-hidden">{score}</span>
        </label>
      ))}
    </div>
  );
}

function RateRow({ tripId, participant, onRated }) {
  const { t } = useI18n();
  const [score, setScore] = useState(5);
  const [comment, setComment] = useState('');
  const { busy, error, run } = useAction();

  return (
    <li className="rate-row stack">
      <strong>{participant.fullName}</strong>
      <StarInput value={score} onChange={setScore} name={`score-${participant.id}`} />
      <input
        className="input"
        maxLength={500}
        placeholder={t('rating.comment')}
        aria-label={t('rating.comment')}
        value={comment}
        onChange={(e) => setComment(e.target.value)}
      />
      <ErrorNotice error={error} />
      <button
        type="button"
        className="btn btn--primary btn--small"
        disabled={busy}
        onClick={() =>
          run(() =>
            api.post(`/trips/${tripId}/ratings`, { rateeId: participant.id, score, comment: comment.trim() || null }),
          ).then((saved) => saved && onRated())
        }
      >
        {t('rating.send')}
      </button>
    </li>
  );
}

export function RatingPanel({ tripId }) {
  const { t } = useI18n();
  const { data, reload } = useAsync(() => api.get(`/trips/${tripId}/participants`), [tripId]);
  const toRate = (data ?? []).filter((p) => p.canBeRated);
  const rated = (data ?? []).filter((p) => p.ratedByMe);
  if (!data || (toRate.length === 0 && rated.length === 0)) return null;

  return (
    <section className="panel panel--outline">
      <h2>{t('rating.title')}</h2>
      <ul className="rate-list">
        {toRate.map((p) => (
          <RateRow key={p.id} tripId={tripId} participant={p} onRated={reload} />
        ))}
        {rated.map((p) => (
          <li key={p.id} className="row">
            <strong>{p.fullName}</strong>
            <span className="badge badge--CONFIRMED">{t('rating.done')}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}
