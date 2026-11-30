import { createContext, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import { useAuth } from '../auth/AuthProvider';
import { api } from '../api/client';

const RealtimeContext = createContext(null);
const RECONNECT_DELAY_MS = 4000;

function socketUrl() {
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  return `${protocol}//${window.location.host}/ws`;
}

/**
 * One STOMP connection per logged-in user. The server delivers only to personal queues:
 * /user/queue/chat and /user/queue/notifications.
 */
export function RealtimeProvider({ children }) {
  const { token } = useAuth();
  const [unread, setUnread] = useState(0);
  const listeners = useRef({ chat: new Set(), notification: new Set() });

  useEffect(() => {
    if (!token) return undefined;
    api.get('/notifications/unread-count').then((r) => setUnread(r.count)).catch(() => {});

    const client = new Client({
      brokerURL: socketUrl(),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: RECONNECT_DELAY_MS,
      onConnect: () => {
        client.subscribe('/user/queue/chat', (frame) => {
          const message = JSON.parse(frame.body);
          listeners.current.chat.forEach((fn) => fn(message));
        });
        client.subscribe('/user/queue/notifications', (frame) => {
          const notification = JSON.parse(frame.body);
          setUnread((count) => count + 1);
          listeners.current.notification.forEach((fn) => fn(notification));
        });
      },
    });
    client.activate();
    return () => {
      client.deactivate();
      setUnread(0);
    };
  }, [token]);

  const value = useMemo(
    () => ({
      unread,
      setUnread,
      subscribe(kind, fn) {
        listeners.current[kind].add(fn);
        return () => listeners.current[kind].delete(fn);
      },
    }),
    [unread],
  );
  return <RealtimeContext.Provider value={value}>{children}</RealtimeContext.Provider>;
}

export function useRealtime() {
  const context = useContext(RealtimeContext);
  if (!context) throw new Error('useRealtime must be used inside RealtimeProvider');
  return context;
}
