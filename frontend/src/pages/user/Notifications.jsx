import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import Pagination from '../../components/common/Pagination';
import NotificationItem from '../../components/notifications/NotificationItem';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { useNotifications } from '../../context/NotificationContext';
import { notificationService } from '../../services';

export default function Notifications() {
  const [page, setPage] = useState(0);
  const navigate = useNavigate();
  const { unread, version, markRead, markAllRead } = useNotifications();
  const { data, loading, error, reload } = useFetch(() => notificationService.list(page, 15), [page, version]);

  const openItem = (n) => {
    if (!n.read) markRead(n.id);
    if (n.link) navigate(n.link);
  };

  return (
    <>
      <PageHeader title="Notifications" subtitle="Updates about your orders, sales, reviews and listings."
        action={(
          <button className="btn btn-outline btn-sm" onClick={markAllRead} disabled={unread === 0}>
            <CheckCheck size={16} /> Mark all as read
          </button>
        )} />

      {loading && !data && <SkeletonRows count={4} />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && (
        <EmptyState icon={Bell} title="No notifications yet"
          message="When you buy, sell or get a review, you will see it here." actionLabel="Browse items" actionTo="/explore" />
      )}
      {data && data.content.length > 0 && (
        <div className="notif-page-list">
          {data.content.map((n) => <NotificationItem key={n.id} notification={n} onOpen={openItem} />)}
        </div>
      )}
      {data && <Pagination page={page} totalPages={data.totalPages} onChange={setPage} />}
    </>
  );
}
