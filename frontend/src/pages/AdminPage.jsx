import { useState } from 'react';
import { api } from '../api/client';
import { useI18n } from '../i18n/I18nProvider';
import { useAsync } from '../lib/useAsync';
import { Pagination } from '../components/Pagination';
import { ErrorNotice } from '../components/ErrorNotice';
import { useAction } from './trip/useAction';
import { ComplaintsPanel } from './admin/ComplaintsPanel';

function Counter({ title, values, labelPrefix }) {
  const { t } = useI18n();
  const total = Object.values(values).reduce((sum, n) => sum + n, 0);
  return (
    <section className="panel counter">
      <h2 className="small muted">{title}</h2>
      <p className="counter__total">{total}</p>
      <ul className="counter__list small">
        {Object.entries(values).map(([key, n]) => (
          <li key={key}>
            <span>{t(`${labelPrefix}.${key}`)}</span>
            <strong>{n}</strong>
          </li>
        ))}
      </ul>
    </section>
  );
}

export default function AdminPage() {
  const { t, formatDateTime } = useI18n();
  const stats = useAsync(() => api.get('/admin/stats'), []);
  const [page, setPage] = useState(0);
  const users = useAsync(() => api.get(`/admin/users?page=${page}&size=20`), [page]);
  const { busy, error, run } = useAction();

  const toggle = (u) =>
    run(() => api.patch(`/admin/users/${u.id}/status`, { enabled: !u.enabled }).then(users.reload));

  return (
    <main className="page">
      <h1>{t('admin.title')}</h1>
      {stats.data && (
        <div className="counters">
          <Counter title={t('admin.users')} values={stats.data.usersByRole} labelPrefix="role" />
          <Counter title={t('admin.trips')} values={stats.data.tripsByStatus} labelPrefix="status" />
          <Counter title={t('admin.bookings')} values={stats.data.bookingsByStatus} labelPrefix="status" />
          <section className="panel counter">
            <h2 className="small muted">{t('admin.ratings')}</h2>
            <p className="counter__total">{stats.data.ratings}</p>
          </section>
          <section className={`panel counter ${stats.data.openComplaints > 0 ? 'counter--alert' : ''}`}>
            <h2 className="small muted">{t('admin.openComplaints')}</h2>
            <p className="counter__total">{stats.data.openComplaints}</p>
          </section>
        </div>
      )}
      <ComplaintsPanel onChanged={() => { stats.reload(); users.reload(); }} />
      <h2>{t('admin.users')}</h2>
      <ErrorNotice error={error} />
      <div className="table-wrap">
        <table className="table">
          <thead>
            <tr>
              <th>{t('admin.name')}</th>
              <th>E-mail</th>
              <th>{t('admin.role')}</th>
              <th>{t('admin.registered')}</th>
              <th />
            </tr>
          </thead>
          <tbody>
            {(users.data?.content ?? []).map((u) => (
              <tr key={u.id}>
                <td>{u.fullName}</td>
                <td>{u.email}</td>
                <td>{t(`role.${u.role}`)}</td>
                <td className="small muted">{formatDateTime(u.createdAt)}</td>
                <td>
                  {u.role !== 'ADMIN' && (
                    <button type="button" className={`btn btn--small ${u.enabled ? 'btn--danger' : 'btn--ghost'}`}
                      disabled={busy} onClick={() => toggle(u)}>
                      {u.enabled ? t('admin.block') : t('admin.unblock')}
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Pagination page={page} totalPages={users.data?.totalPages} onChange={setPage} />
    </main>
  );
}
