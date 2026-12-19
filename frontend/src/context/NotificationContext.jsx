import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { notificationService } from '../services';
import { useAuth } from './AuthContext';
import { useToast } from './ToastContext';
import { toastTypeFor } from '../components/notifications/notificationMeta';

const NotificationContext = createContext(null);

const POLL_MS = 30000;

/**
 * Keeps the unread count and the latest notifications up to date.
 *  - It asks the server every 30 seconds, when the tab gets focus, and right after the user buys / ships / reviews
 *    something (the api.js interceptor sends the "revibe:notifications-changed" event).
 *  - A pop-up alert is shown for every NEW unread notification. Old ones are not shown again after a reload,
 *    only a single "you have N unread" message.
 */
export function NotificationProvider({ children }) {
  const { user } = useAuth();
  const toast = useToast();
  const userId = user?.id ?? null;

  const [unread, setUnread] = useState(0);
  const [items, setItems] = useState([]);
  const [version, setVersion] = useState(0); // goes up when something changed, so open pages can reload
  const lastSeenId = useRef(null); // null = first load after login (no pop-ups for old messages)
  const generation = useRef(0);
  const busy = useRef(false);
  const again = useRef(false);

  const refresh = useCallback(async () => {
    if (generation.current === 0) return;
    if (busy.current) { again.current = true; return; }
    busy.current = true;
    const gen = generation.current;
    try {
      const [countData, page] = await Promise.all([notificationService.unreadCount(), notificationService.list(0, 8)]);
      if (gen !== generation.current) return;
      const content = page.content || [];
      setUnread(countData.count);
      setItems(content);

      if (lastSeenId.current === null) {
        if (countData.count > 0) {
          toast.info(`You have ${countData.count} unread notification${countData.count === 1 ? '' : 's'}.`);
        }
      } else {
        const fresh = content.filter((n) => !n.read && n.id > lastSeenId.current)
          .sort((a, b) => a.id - b.id).slice(-3);
        fresh.forEach((n) => toast[toastTypeFor(n.type)](`${n.title}: ${n.message}`));
        if (fresh.length > 0) setVersion((v) => v + 1);
      }
      lastSeenId.current = Math.max(lastSeenId.current ?? 0, ...content.map((n) => n.id));
    } catch {
      // a failed check is not worth bothering the user, the next check will try again
    } finally {
      busy.current = false;
      if (again.current) { again.current = false; refresh(); }
    }
  }, [toast]);

  useEffect(() => {
    generation.current += 1;
    lastSeenId.current = null;
    busy.current = false;
    again.current = false;
    setUnread(0);
    setItems([]);
    if (userId === null) { generation.current = 0; return undefined; }

    refresh();
    const timer = setInterval(refresh, POLL_MS);
    const onChanged = () => setTimeout(refresh, 300);
    const onFocus = () => refresh();
    window.addEventListener('revibe:notifications-changed', onChanged);
    window.addEventListener('focus', onFocus);
    return () => {
      clearInterval(timer);
      window.removeEventListener('revibe:notifications-changed', onChanged);
      window.removeEventListener('focus', onFocus);
    };
  }, [userId, refresh]);

  const markRead = useCallback(async (id) => {
    try { await notificationService.markRead(id); } catch { /* refresh below shows the real state */ }
    await refresh();
    setVersion((v) => v + 1);
  }, [refresh]);

  const markAllRead = useCallback(async () => {
    try { await notificationService.markAllRead(); } catch { /* refresh below shows the real state */ }
    await refresh();
    setVersion((v) => v + 1);
  }, [refresh]);

  const value = useMemo(() => ({ unread, items, version, refresh, markRead, markAllRead }),
    [unread, items, version, refresh, markRead, markAllRead]);

  return <NotificationContext.Provider value={value}>{children}</NotificationContext.Provider>;
}

export function useNotifications() {
  const ctx = useContext(NotificationContext);
  if (!ctx) throw new Error('useNotifications must be used inside NotificationProvider');
  return ctx;
}
