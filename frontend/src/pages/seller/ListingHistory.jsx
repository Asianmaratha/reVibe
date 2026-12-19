import { Link } from 'react-router-dom';
import { FileClock } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { sellerService } from '../../services';
import { humanize, timeAgo } from '../../utils/format';

function parse(json) {
  try { return json ? JSON.parse(json) : {}; } catch { return {}; }
}

/** Builds "price: 1500 -> 1200" style lines from the old/new snapshots stored in listing_history. */
function changes(entry) {
  const before = parse(entry.oldValues);
  const after = parse(entry.newValues);
  const keys = [...new Set([...Object.keys(before), ...Object.keys(after)])];
  return keys
    .filter((k) => String(before[k] ?? '') !== String(after[k] ?? ''))
    .map((k) => ({ key: k, from: before[k], to: after[k] }));
}

export default function ListingHistory() {
  const { data, loading, error, reload } = useFetch(() => sellerService.history());
  return (
    <>
      <PageHeader title="Listing history" subtitle="Every change to your listings is recorded here, newest first." />
      {loading && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && <EmptyState icon={FileClock} title="No history yet" message="Changes appear here as you create and edit listings." />}
      <ol className="timeline">
        {(data || []).map((h) => (
          <li key={h.id} className="timeline-item">
            <span className={`timeline-dot type-${h.changeType}`} />
            <div className="card">
              <div className="spread">
                <strong>{humanize(h.changeType)}</strong>
                <span className="faint">{timeAgo(h.createdAt)}</span>
              </div>
              <Link to={`/listings/${h.listingId}`}>{h.listingTitle}</Link>
              <span className="faint"> &middot; by {h.changedBy}</span>
              <ul className="change-list">
                {changes(h).map((c) => (
                  <li key={c.key}>
                    <b>{humanize(c.key)}:</b>{' '}
                    {c.from !== undefined && <span className="old">{String(c.from)}</span>}
                    {c.from !== undefined && c.to !== undefined && ' → '}
                    {c.to !== undefined && <span className="new">{String(c.to)}</span>}
                  </li>
                ))}
              </ul>
            </div>
          </li>
        ))}
      </ol>
    </>
  );
}
