import { metaFor } from './notificationMeta';
import { timeAgo } from '../../utils/format';

/** One notification row. Used in the bell dropdown and on the full Notifications page. */
export default function NotificationItem({ notification, onOpen }) {
  const { icon: Icon, tone } = metaFor(notification.type);
  return (
    <button type="button" className={`notif-item ${notification.read ? '' : 'unread'}`} onClick={() => onOpen(notification)}>
      <span className={`notif-icon tone-${tone}`}><Icon size={18} /></span>
      <span className="notif-body">
        <span className="notif-title">{notification.title}</span>
        <span className="notif-msg">{notification.message}</span>
        <span className="notif-time">{timeAgo(notification.createdAt)}</span>
      </span>
      {!notification.read && <span className="notif-dot" aria-label="Unread" />}
    </button>
  );
}
