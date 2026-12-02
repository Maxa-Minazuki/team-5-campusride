import { useState } from 'react';
import { api } from '../../api/client';
import { useI18n } from '../../i18n/I18nProvider';
import { useAsync } from '../../lib/useAsync';
import { Icon } from '../../components/Icon';
import { ErrorNotice } from '../../components/ErrorNotice';
import { useAction } from '../trip/useAction';

/** Connects the account to the Telegram bot: the site opens t.me/<bot>?start=<one-time code>. */
export function TelegramCard() {
  const { t } = useI18n();
  const { data, reload } = useAsync(() => api.get('/telegram'), []);
  const { busy, error, run } = useAction();
  const [waiting, setWaiting] = useState(false);

  async function connect() {
    const link = await run(() => api.post('/telegram/link'));
    if (link) {
      window.open(link.url, '_blank', 'noopener');
      setWaiting(true);
    }
  }

  if (!data) return null;
  return (
    <section className="panel stack telegram">
      <h2 className="row">
        <span className="telegram__icon"><Icon name="chat" size={20} /></span> {t('telegram.title')}
      </h2>
      <p className="muted">{t('telegram.text')}</p>
      {!data.available && <p className="notice notice--warn">{t('telegram.unavailable')}</p>}
      {data.available && data.linked && (
        <div className="row">
          <span className="notice">{t('telegram.linked')}</span>
          <button type="button" className="btn btn--ghost btn--small" disabled={busy}
            onClick={() => run(() => api.delete('/telegram/link').then(reload))}>
            {t('telegram.disconnect')}
          </button>
        </div>
      )}
      {data.available && !data.linked && (
        <>
          <button type="button" className="btn btn--primary" disabled={busy} onClick={connect}>
            {t('telegram.connect')} @{data.botUsername}
          </button>
          {waiting && (
            <p className="small muted" role="status">
              {t('telegram.waiting')}{' '}
              <button type="button" className="link-button" onClick={reload}>↻</button>
            </p>
          )}
        </>
      )}
      <ErrorNotice error={error} />
    </section>
  );
}
