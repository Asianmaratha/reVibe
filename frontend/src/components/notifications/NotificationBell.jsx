import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Bell, BellOff, CheckCheck } from 'lucide-react';
import NotificationItem from './NotificationItem';
import { useNotifications } from '../../context/NotificationContext';

/** The bell in the navbar: unread badge + a small panel with the latest messages. */
export default function NotificationBell() {
  const { unread, items, markRead, markAllRead } = useNotifications();
  const [open, setOpen] = useState(false);
  const ref = useRef(null);
  const navigate = useNavigate();
  const location = useLocation();

  useEffect(() => { setOpen(false); }, [location.pathname]);

  useEffect(() => {
    const close = (e) => { if (ref.current && !ref.current.contains(e.target)) setOpen(false); };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const openItem = (n) => {
    if (!n.read) markRead(n.id);
    setOpen(false);
    if (n.link) navigate(n.link);
  };

  return (
    <div className="bell-wrap" ref={ref}>
      <button type="button" className="icon-btn bell-btn" onClick={() => setOpen((o) => !o)}
        aria-label={unread > 0 ? `Notifications, ${unread} unread` : 'Notifications'}
        aria-haspopup="true" aria-expanded={open} title="Notifications">
        <Bell size={20} />
        {unread > 0 && <span className="bell-badge">{unread > 9 ? '9+' : unread}</span>}
      </button>

      {open && (
        <div className="notif-panel" role="region" aria-label="Notifications">
          <div className="notif-panel-head">
            <strong>Notifications</strong>
            <button type="button" className="notif-link" onClick={markAllRead} disabled={unread === 0}>
              <CheckCheck size={15} /> Mark all as read
            </button>
          </div>
          <div className="notif-list">
            {items.length === 0 ? (
              <div className="notif-empty"><BellOff size={26} /><p>You are all caught up.</p></div>
            ) : items.slice(0, 6).map((n) => <NotificationItem key={n.id} notification={n} onOpen={openItem} />)}
          </div>
          <Link to="/notifications" className="notif-panel-foot">See all notifications</Link>
        </div>
      )}
    </div>
  );
}
