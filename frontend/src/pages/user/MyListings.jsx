import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Eye, History, Pause, Pencil, Play, PlusCircle, Trash2 } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import SafeImage from '../../components/common/SafeImage';
import StatusBadge from '../../components/common/StatusBadge';
import ConfirmationModal from '../../components/common/ConfirmationModal';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { listingService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { formatDate, formatPrice, getErrorMessage, humanize } from '../../utils/format';

const FILTERS = ['ALL', 'ACTIVE', 'RESERVED', 'SOLD', 'INACTIVE', 'REMOVED'];

export default function MyListings() {
  const toast = useToast();
  const [filter, setFilter] = useState('ALL');
  const [confirm, setConfirm] = useState(null); // { type: 'delete' | 'sold', listing }
  const [busy, setBusy] = useState(false);
  const { data, loading, error, reload } = useFetch(() => listingService.mine(filter === 'ALL' ? '' : filter), [filter]);

  const run = async (fn, successMessage) => {
    setBusy(true);
    try {
      await fn();
      toast.success(successMessage);
      reload();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
      setConfirm(null);
    }
  };

  const setStatus = (l, status, msg) => run(() => listingService.setStatus(l.id, status), msg);

  return (
    <>
      <PageHeader title="My listings" subtitle="Manage everything you are selling."
        action={<Link to="/listings/new" className="btn btn-primary"><PlusCircle size={18} /> Add new listing</Link>} />

      <div className="chip-row">
        {FILTERS.map((f) => (
          <button key={f} className={`chip ${filter === f ? 'active' : ''}`} onClick={() => setFilter(f)}>
            {f === 'ALL' ? 'All' : humanize(f)}
          </button>
        ))}
      </div>

      {loading && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {!loading && !error && data?.length === 0 && (
        <EmptyState title="No listings here" message="Create a listing and reach thousands of buyers."
          actionLabel="Add new listing" actionTo="/listings/new" />
      )}

      <div className="stack">
        {(data || []).map((l) => {
          const editable = l.status === 'ACTIVE' || l.status === 'INACTIVE';
          return (
            <article key={l.id} className="card listing-row">
              <Link to={`/listings/${l.id}`} className="order-thumb"><SafeImage src={l.primaryImage} alt={l.title} /></Link>
              <div className="listing-row-main">
                <div className="spread">
                  <Link to={`/listings/${l.id}`} className="order-title">{l.title}</Link>
                  <StatusBadge status={l.status} />
                </div>
                <div className="price">{formatPrice(l.price)}</div>
                <div className="faint row-wrap">
                  <span className="row"><Eye size={14} /> {l.viewCount} views</span>
                  <span>{l.categoryName}</span>
                  <span>Listed {formatDate(l.createdAt)}</span>
                </div>
              </div>
              <div className="row-actions">
                {editable && <Link to={`/listings/${l.id}/edit`} className="btn btn-outline btn-sm"><Pencil size={14} /> Edit</Link>}
                {l.status === 'ACTIVE' && (
                  <>
                    <button className="btn btn-outline btn-sm" onClick={() => setConfirm({ type: 'sold', listing: l })}><CheckCircle2 size={14} /> Mark sold</button>
                    <button className="btn btn-outline btn-sm" disabled={busy} onClick={() => setStatus(l, 'INACTIVE', 'Listing paused.')}><Pause size={14} /> Pause</button>
                  </>
                )}
                {l.status === 'INACTIVE' && (
                  <button className="btn btn-outline btn-sm" disabled={busy} onClick={() => setStatus(l, 'ACTIVE', 'Listing is live again.')}><Play size={14} /> Activate</button>
                )}
                <Link to="/seller/history" className="btn btn-ghost btn-sm" title="Listing history"><History size={14} /></Link>
                {l.status !== 'RESERVED' && l.status !== 'REMOVED' && (
                  <button className="btn btn-outline-danger btn-sm" onClick={() => setConfirm({ type: 'delete', listing: l })}><Trash2 size={14} /></button>
                )}
              </div>
            </article>
          );
        })}
      </div>

      {confirm?.type === 'delete' && (
        <ConfirmationModal title="Delete this listing?" danger busy={busy} confirmLabel="Delete listing"
          message={`"${confirm.listing.title}" will be removed from the marketplace and from every wishlist. Past orders are kept.`}
          onConfirm={() => run(() => listingService.remove(confirm.listing.id), 'Listing deleted.')} onCancel={() => setConfirm(null)} />
      )}
      {confirm?.type === 'sold' && (
        <ConfirmationModal title="Mark as sold?" busy={busy} confirmLabel="Mark as sold"
          message={`"${confirm.listing.title}" will no longer be available to buyers.`}
          onConfirm={() => setStatus(confirm.listing, 'SOLD', 'Marked as sold.')} onCancel={() => setConfirm(null)} />
      )}
    </>
  );
}
