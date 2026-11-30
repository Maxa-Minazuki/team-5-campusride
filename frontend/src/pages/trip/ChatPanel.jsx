import { useEffect, useRef, useState } from 'react';
import { api } from '../../api/client';
import { useAuth } from '../../auth/AuthProvider';
import { useI18n } from '../../i18n/I18nProvider';
import { useRealtime } from '../../realtime/RealtimeProvider';
import { ErrorNotice } from '../../components/ErrorNotice';

const HISTORY_SIZE = 50;
const OPEN_STATUSES = ['OPEN', 'FULL', 'IN_PROGRESS'];

/** System messages arrive as "CODE|actor" and are translated here. */
export function systemText(t, content) {
  const [code, actor] = content.split('|');
  return t(`chat.${code}`, { actor: actor ?? '' });
}

export function ChatPanel({ trip }) {
  const { user } = useAuth();
  const { t, formatTime } = useI18n();
  const { subscribe } = useRealtime();
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState('');
  const [error, setError] = useState(null);
  const listRef = useRef(null);
  const open = OPEN_STATUSES.includes(trip.status);

  useEffect(() => {
    api
      .get(`/trips/${trip.id}/messages?size=${HISTORY_SIZE}`)
      .then((page) => setMessages([...page.content].reverse()))
      .catch(setError);
  }, [trip.id, trip.status]);

  // New messages are pushed by the server mediator; duplicates (own REST echo) are skipped by id.
  useEffect(
    () =>
      subscribe('chat', (message) => {
        if (message.tripId !== trip.id) return;
        setMessages((list) => (list.some((m) => m.id === message.id) ? list : [...list, message]));
      }),
    [subscribe, trip.id],
  );

  useEffect(() => {
    listRef.current?.scrollTo({ top: listRef.current.scrollHeight });
  }, [messages]);

  async function send(event) {
    event.preventDefault();
    const body = text.trim();
    if (!body) return;
    setError(null);
    try {
      const saved = await api.post(`/trips/${trip.id}/messages`, { text: body });
      setText('');
      setMessages((list) => (list.some((m) => m.id === saved.id) ? list : [...list, saved]));
    } catch (err) {
      setError(err);
    }
  }

  return (
    <section className="panel chat">
      <h2>{t('chat.title')}</h2>
      <ol className="chat__list" ref={listRef} aria-live="polite">
        {messages.length === 0 && <li className="muted small">{t('chat.empty')}</li>}
        {messages.map((m) =>
          m.system ? (
            <li key={m.id} className="chat__system">{systemText(t, m.content)}</li>
          ) : (
            <li key={m.id} className={`chat__msg ${m.senderId === user.id ? 'chat__msg--mine' : ''}`}>
              {m.senderId !== user.id && <span className="chat__author">{m.senderName}</span>}
              <span>{m.content}</span>
              <time className="chat__time">{formatTime(m.createdAt)}</time>
            </li>
          ),
        )}
      </ol>
      <ErrorNotice error={error} />
      {open ? (
        <form className="chat__form" onSubmit={send}>
          <label htmlFor="chat-input" className="visually-hidden">{t('chat.placeholder')}</label>
          <input
            id="chat-input"
            className="input"
            maxLength={1000}
            placeholder={t('chat.placeholder')}
            value={text}
            onChange={(e) => setText(e.target.value)}
          />
          <button className="btn btn--primary" disabled={!text.trim()}>
            {t('chat.send')}
          </button>
        </form>
      ) : (
        <p className="small muted">{t('chat.closed')}</p>
      )}
    </section>
  );
}
