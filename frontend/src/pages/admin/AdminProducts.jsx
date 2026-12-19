import { useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, Search } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import Pagination from '../../components/common/Pagination';
import SafeImage from '../../components/common/SafeImage';
import StatusBadge from '../../components/common/StatusBadge';
import ConfirmationModal from '../../components/common/ConfirmationModal';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import useDebounce from '../../hooks/useDebounce';
import { adminService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { formatPrice, getErrorMessage, humanize } from '../../utils/format';

const STATUSES = ['', 'ACTIVE', 'RESERVED', 'SOLD', 'INACTIVE', 'REMOVED'];

/**
 * mode="all"     -> Product management: every listing, search and filter.
 * mode="flagged" -> Listing moderation: only listings with open reports or rule-based risk flags.
 */
export default function AdminProducts({ mode }) {
  const flaggedMode = mode === 'flagged';
  const toast = useToast();
  const [q, setQ] = useState('');
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const [target, setTarget] = useState(null); // { listing, status }
  const [busy, setBusy] = useState(false);
  const dq = useDebounce(q);

  const { data, loading, error, reload } = useFetch(
    () => adminService.listings({ q: dq, status, page: flaggedMode ? 0 : page, size: flaggedMode ? 100 : 10 }),
    [dq, status, page, mode],
  );

  const rows = (data?.content || []).filter((l) => !flaggedMode || l.openReports > 0 || l.riskFlags.length > 0);

  const apply = async () => {
    setBusy(true);
    try {
      await adminService.moderate(target.listing.id, target.status);
      toast.success(`Listing set to ${humanize(target.status).toLowerCase()}.`);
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
      <PageHeader title={flaggedMode ? 'Listing moderation' : 'Product management'}
        subtitle={flaggedMode
          ? 'Listings with open user reports or simple rule-based risk flags (checked from the 100 newest matches). These flags are plain rules, not an AI model.'
          : 'All listings on the platform.'} />

      <div className="toolbar">
        <label className="search-inline">
          <Search size={18} />
          <input type="search" placeholder="Search by title" value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
        </label>
        <select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }} aria-label="Filter by status">
          {STATUSES.map((s) => <option key={s} value={s}>{s ? humanize(s) : 'All statuses'}</option>)}
        </select>
      </div>

      {loading && !data && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && rows.length === 0 && (
        <EmptyState title={flaggedMode ? 'Nothing to moderate' : 'No listings found'}
          message={flaggedMode ? 'No listings have open reports or risk flags.' : 'Try a different search or filter.'} />
      )}
      {rows.length > 0 && (
        <div className="card table-card">
          <div className="table-scroll">
            <table className="table">
              <thead><tr><th>Listing</th><th>Seller</th><th>Price</th><th>Status</th><th>Flags</th><th /></tr></thead>
              <tbody>
                {rows.map((l) => (
                  <tr key={l.id}>
                    <td>
                      <div className="row">
                        <span className="mini-thumb"><SafeImage src={l.image} alt="" /></span>
                        <div><Link to={`/listings/${l.id}`}><b>{l.title}</b></Link><div className="faint">{l.category}</div></div>
                      </div>
                    </td>
                    <td>{l.sellerName}</td>
                    <td>{formatPrice(l.price)}</td>
                    <td><StatusBadge status={l.status} /></td>
                    <td>
                      {l.openReports > 0 && <span className="badge badge-red">{l.openReports} report{l.openReports > 1 ? 's' : ''}</span>}
                      {l.riskFlags.map((f) => <div key={f} className="flag-line"><AlertTriangle size={13} /> {f}</div>)}
                      {l.openReports === 0 && l.riskFlags.length === 0 && <span className="faint">-</span>}
                    </td>
                    <td className="right">
                      <div className="row-actions">
                        {(l.status === 'INACTIVE' || l.status === 'REMOVED') && (
                          <button className="btn btn-outline btn-sm" onClick={() => setTarget({ listing: l, status: 'ACTIVE' })}>Restore</button>
                        )}
                        {l.status === 'ACTIVE' && (
                          <button className="btn btn-outline btn-sm" onClick={() => setTarget({ listing: l, status: 'INACTIVE' })}>Pause</button>
                        )}
                        {(l.status === 'ACTIVE' || l.status === 'INACTIVE') && (
                          <button className="btn btn-outline-danger btn-sm" onClick={() => setTarget({ listing: l, status: 'REMOVED' })}>Remove</button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
      {data && !flaggedMode && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}

      {target && (
        <ConfirmationModal title={`${target.status === 'REMOVED' ? 'Remove' : target.status === 'ACTIVE' ? 'Restore' : 'Pause'} this listing?`}
          danger={target.status === 'REMOVED'} busy={busy} confirmLabel="Confirm"
          message={`"${target.listing.title}" will be set to ${humanize(target.status).toLowerCase()}. The change is saved in the listing history.`}
          onConfirm={apply} onCancel={() => setTarget(null)} />
      )}
    </>
  );
}
