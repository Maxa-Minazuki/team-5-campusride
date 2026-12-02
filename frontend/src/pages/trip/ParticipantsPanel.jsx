import { useState } from 'react';
import { api } from '../../api/client';
import { useAuth } from '../../auth/AuthProvider';
import { useI18n } from '../../i18n/I18nProvider';
import { useAsync } from '../../lib/useAsync';
import { Avatar } from '../../components/Avatar';
import { Icon } from '../../components/Icon';
import { ErrorNotice } from '../../components/ErrorNotice';
import { ComplaintDialog } from './ComplaintDialog';
import { useAction } from './useAction';

function ShareBox({ tripId }) {
  const { t } = useI18n();
  const { busy, error, run } = useAction();
  const [link, setLink] = useState(null);
  const [copied, setCopied] = useState(false);

  async function share() {
    const result = await run(() => api.post(`/trips/${tripId}/share`));
    if (result) setLink(`${window.location.origin}/s/${result.token}`);
  }

  async function copy() {
    try {
      await navigator.clipboard.writeText(link);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  }

  return (
    <div className="share">
      {!link ? (
        <button type="button" className="btn btn--ghost btn--block" disabled={busy} onClick={share}>
          <Icon name="route" size={18} /> {t('share.button')}
        </button>
      ) : (
        <>
          <p className="small muted">{t('share.hint')}</p>
          <div className="share__row">
            <input className="input share__link" readOnly value={link} aria-label={t('share.button')} onFocus={(e) => e.target.select()} />
            <button type="button" className="btn btn--primary btn--small" onClick={copy}>
              {copied ? t('share.copied') : t('share.copy')}
            </button>
          </div>
          <a className="small" href={link} target="_blank" rel="noreferrer">{link.replace(/^https?:\/\//, '')}</a>
        </>
      )}
      <ErrorNotice error={error} />
    </div>
  );
}

/** Who rides together, with safety tools: report a participant, share the trip with a friend. */
export function ParticipantsPanel({ trip }) {
  const { user } = useAuth();
  const { t } = useI18n();
  const { data } = useAsync(() => api.get(`/trips/${trip.id}/participants`), [trip.id, trip.status]);
  const [target, setTarget] = useState(null);
  const [sentTo, setSentTo] = useState([]);

  return (
    <section className="panel panel--outline stack participants">
      <h2>
        <Icon name="shield" size={22} /> {t('participants.title')}
      </h2>
      <ul className="people">
        {(data ?? []).map((p) => (
          <li key={p.id} className="person">
            <Avatar name={p.fullName} />
            <span className="person__text">
              <strong>{p.fullName}</strong>
              <span className="small muted">
                {p.id === user.id ? t('participants.you') : t(p.tripRole === 'DRIVER' ? 'participants.driver' : 'participants.passenger')}
                {p.rating > 0 && <span className="stars-inline">★ {p.rating}</span>}
              </span>
            </span>
            {p.id !== user.id && !sentTo.includes(p.id) && (
              <button type="button" className="btn btn--ghost btn--small person__report" onClick={() => setTarget(p)}>
                {t('complaint.open')}
              </button>
            )}
          </li>
        ))}
      </ul>
      {sentTo.length > 0 && <p className="notice" role="status">{t('complaint.sent')}</p>}
      <ShareBox tripId={trip.id} />
      {target && (
        <ComplaintDialog
          tripId={trip.id}
          person={target}
          onClose={() => setTarget(null)}
          onSent={(id) => {
            setSentTo((list) => [...list, id]);
            setTarget(null);
          }}
        />
      )}
    </section>
  );
}
