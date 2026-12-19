import { Inbox } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { timeAgo } from '../../utils/format';

export default function AdminMessages() {
  const { data, loading, error, reload } = useFetch(() => adminService.messages());
  return (
    <>
      <PageHeader title="Contact messages" subtitle="Messages sent from the Contact us page." />
      {loading && <SkeletonRows count={3} />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && <EmptyState icon={Inbox} title="Inbox is empty" message="New messages from the contact form show up here." />}
      <div className="stack">
        {(data || []).map((m) => (
          <article key={m.id} className="card">
            <div className="spread">
              <strong>{m.name}</strong>
              <span className="faint">{timeAgo(m.createdAt)}</span>
            </div>
            <a href={`mailto:${m.email}`} className="faint">{m.email}</a>
            <p style={{ marginTop: 8, marginBottom: 0 }}>{m.message}</p>
          </article>
        ))}
      </div>
    </>
  );
}
