import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';
import { useRealtime } from '../realtime/RealtimeProvider';
import { useAsync } from '../lib/useAsync';
import { Pagination } from '../components/Pagination';

export default function NotificationsPage() {
  const { t, formatDateTime } = useI18n();
  const { subscribe, setUnread } = useRealtime();
  const [page, setPage] = useState(0);
  const { data, reload } = useAsync(() => api.get(`/notifications?page=${page}&size=20`), [page]);

  useEffect(() => subscribe('notification', () => reload()), [subscribe, reload]);

  async function readAll() {
    await api.post('/notifications/read-all');
    setUnread(0);
    reload();
  }

  async function open(n) {
    if (!n.read) {
      await api.post(`/notifications/${n.id}/read`).catch(() => {});
      setUnread((c) => Math.max(0, c - 1));
    }
  }

  const items = data?.content ?? [];
  return (
    <main className="page page--narrow">
      <div className="row row--between">
        <h1>{t('notifications.title')}</h1>
        {items.some((n) => !n.read) && (
          <button type="button" className="btn btn--ghost btn--small" onClick={readAll}>
            {t('notifications.readAll')}
          </button>
        )}
      </div>
      {data && items.length === 0 && <p className="empty muted">{t('notifications.empty')}</p>}
      <ul className="notif-list">
        {items.map((n) => (
          <li key={n.id}>
            <Link to={n.tripId ? `/trips/${n.tripId}` : '#'} className={`notif ${n.read ? '' : 'notif--unread'}`} onClick={() => open(n)}>
              <span>{t(`notif.${n.type}`, { actor: n.actorName ?? '' })}</span>
              <time className="small muted">{formatDateTime(n.createdAt)}</time>
            </Link>
          </li>
        ))}
      </ul>
      <Pagination page={page} totalPages={data?.totalPages} onChange={setPage} />
    </main>
  );
}
