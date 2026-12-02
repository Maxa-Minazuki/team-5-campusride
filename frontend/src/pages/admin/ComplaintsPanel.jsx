import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../api/client';
import { useI18n } from '../../i18n/I18nProvider';
import { useAsync } from '../../lib/useAsync';
import { Avatar } from '../../components/Avatar';
import { ErrorNotice } from '../../components/ErrorNotice';
import { useAction } from '../trip/useAction';

/** Safety queue for administrators: review a complaint, block the reported person if needed. */
export function ComplaintsPanel({ onChanged }) {
  const { t, formatDateTime } = useI18n();
  const [status, setStatus] = useState('OPEN');
  const { data, reload } = useAsync(() => api.get(`/admin/complaints?status=${status}&size=20`), [status]);
  const { busy, error, run } = useAction();

  const act = (call) => run(() => call().then(() => {
    reload();
    onChanged?.();
  }));
  const items = data?.content ?? [];

  return (
    <section className="stack complaints">
      <h2>{t('admin.complaints')}</h2>
      <div className="tabs" role="tablist">
        {['OPEN', 'RESOLVED'].map((s) => (
          <button key={s} type="button" role="tab" className="tab" aria-selected={status === s} onClick={() => setStatus(s)}>
            {t(s === 'OPEN' ? 'admin.tabOpen' : 'admin.tabResolved')}
          </button>
        ))}
      </div>
      <ErrorNotice error={error} />
      {data && items.length === 0 && <p className="empty muted">{t('admin.noComplaints')}</p>}
      <ul className="complaint-list">
        {items.map((c) => (
          <li key={c.id} className="complaint">
            <div className="complaint__people">
              <Avatar name={c.reporter.fullName} size="sm" />
              <strong>{c.reporter.fullName}</strong>
              <span className="complaint__arrow" aria-label={t('admin.reported')}>→</span>
              <Avatar name={c.reported.fullName} size="sm" />
              <strong>{c.reported.fullName}</strong>
              <span className="badge badge--PENDING">{t(`reason.${c.reason}`)}</span>
            </div>
            {c.comment && <p className="complaint__comment">«{c.comment}»</p>}
            <div className="row small muted">
              <span>{formatDateTime(c.createdAt)}</span>
              <Link to={`/trips/${c.tripId}`}>#{c.tripId}</Link>
              <span>{t('admin.received', { count: c.reported.complaints })}</span>
              {!c.reported.enabled && <span className="badge badge--CANCELLED">{t('admin.blocked')}</span>}
            </div>
            {c.status === 'OPEN' && (
              <div className="row">
                <button type="button" className="btn btn--primary btn--small" disabled={busy}
                  onClick={() => act(() => api.post(`/admin/complaints/${c.id}/resolve`))}>
                  {t('admin.resolve')}
                </button>
                {c.reported.enabled && (
                  <button type="button" className="btn btn--danger btn--small" disabled={busy}
                    onClick={() => act(() => api.patch(`/admin/users/${c.reported.id}/status`, { enabled: false }))}>
                    {t('admin.blockReported')}
                  </button>
                )}
              </div>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}
