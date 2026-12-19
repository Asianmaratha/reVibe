import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, Flag, Trash2, X } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import ConfirmationModal from '../../components/common/ConfirmationModal';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { getErrorMessage, humanize, timeAgo } from '../../utils/format';

const FILTERS = ['OPEN', 'REVIEWED', 'DISMISSED', ''];

export default function AdminReports() {
  const toast = useToast();
  const [status, setStatus] = useState('OPEN');
  const [page, setPage] = useState(0);
  const [removeTarget, setRemoveTarget] = useState(null);
  const [busy, setBusy] = useState(false);
  const { data, loading, error, reload } = useFetch(() => adminService.reports({ status, page, size: 8 }), [status, page]);

  const resolve = async (report, newStatus, removeListing = false) => {
    setBusy(true);
    try {
      await adminService.resolveReport(report.id, newStatus, removeListing);
      toast.success(removeListing ? 'Listing removed and report resolved.' : 'Report updated.');
      reload();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
      setRemoveTarget(null);
    }
  };

  return (
    <>
      <PageHeader title="Suspicious listing reports" subtitle="Reports submitted by users. Review each one and take action." />
      <div className="chip-row">
        {FILTERS.map((f) => (
          <button key={f || 'all'} className={`chip ${status === f ? 'active' : ''}`} onClick={() => { setStatus(f); setPage(0); }}>
            {f ? humanize(f) : 'All'}
          </button>
        ))}
      </div>

      {loading && !data && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && <EmptyState icon={Flag} title="No reports here" message="Nothing to review for this filter." />}
      <div className="stack">
        {(data?.content || []).map((r) => (
          <article key={r.id} className="card report-card">
            <div className="spread">
              <div>
                <span className="badge badge-red">{r.reason}</span>{' '}
                <StatusBadge status={r.status} />
              </div>
              <span className="faint">{timeAgo(r.createdAt)}</span>
            </div>
            <p style={{ margin: '8px 0' }}>{r.details || <span className="faint">No details provided.</span>}</p>
            <div className="faint">
              Listing: <Link to={`/listings/${r.listingId}`}>{r.listingTitle}</Link> ({humanize(r.listingStatus)}) &middot; Reported by {r.reporterName}
            </div>
            {r.status === 'OPEN' && (
              <div className="order-actions">
                <button className="btn btn-outline btn-sm" disabled={busy} onClick={() => resolve(r, 'DISMISSED')}><X size={14} /> Dismiss</button>
                <button className="btn btn-outline btn-sm" disabled={busy} onClick={() => resolve(r, 'REVIEWED')}><Check size={14} /> Mark reviewed</button>
                {!['REMOVED', 'DELETED', 'SOLD', 'RESERVED'].includes(r.listingStatus) && (
                  <button className="btn btn-outline-danger btn-sm" disabled={busy} onClick={() => setRemoveTarget(r)}><Trash2 size={14} /> Remove listing</button>
                )}
              </div>
            )}
          </article>
        ))}
      </div>
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}

      {removeTarget && (
        <ConfirmationModal title="Remove this listing?" danger busy={busy} confirmLabel="Remove listing"
          message={`"${removeTarget.listingTitle}" will be hidden from the marketplace and this report will be marked as reviewed.`}
          onConfirm={() => resolve(removeTarget, 'REVIEWED', true)} onCancel={() => setRemoveTarget(null)} />
      )}
    </>
  );
}
