import { useState } from 'react';
import { Trash2 } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import Pagination from '../../components/common/Pagination';
import Stars from '../../components/common/Stars';
import ConfirmationModal from '../../components/common/ConfirmationModal';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { formatDate, getErrorMessage } from '../../utils/format';

export default function AdminReviews() {
  const toast = useToast();
  const [page, setPage] = useState(0);
  const [target, setTarget] = useState(null);
  const [busy, setBusy] = useState(false);
  const { data, loading, error, reload } = useFetch(() => adminService.reviews({ page, size: 8 }), [page]);

  const remove = async () => {
    setBusy(true);
    try {
      await adminService.deleteReview(target.id);
      toast.success('Review deleted.');
      reload();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
      setTarget(null);
    }
  };

  return (
    <>
      <PageHeader title="Review management" subtitle="Remove reviews that are abusive or break the rules." />
      {loading && !data && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && <EmptyState title="No reviews yet" />}
      <div className="stack">
        {(data?.content || []).map((r) => (
          <article key={r.id} className="card review-card">
            <div className="spread">
              <Stars value={r.rating} />
              <button className="btn btn-outline-danger btn-sm" onClick={() => setTarget(r)}><Trash2 size={14} /> Delete</button>
            </div>
            <p>{r.comment || 'No written review.'}</p>
            <span className="faint">{r.reviewerName} reviewed {r.sellerName} &middot; {r.listingTitle} &middot; {formatDate(r.createdAt)}</span>
          </article>
        ))}
      </div>
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}
      {target && (
        <ConfirmationModal title="Delete this review?" danger busy={busy} confirmLabel="Delete review"
          message="The review is removed permanently and the seller's rating is recalculated." onConfirm={remove} onCancel={() => setTarget(null)} />
      )}
    </>
  );
}
