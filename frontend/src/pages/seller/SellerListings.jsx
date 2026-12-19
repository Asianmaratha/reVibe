import { Link } from 'react-router-dom';
import { Eye, PackageCheck, PackageSearch, Pencil } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import SafeImage from '../../components/common/SafeImage';
import StatusBadge from '../../components/common/StatusBadge';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { listingService } from '../../services';
import { formatDate, formatPrice } from '../../utils/format';

/** mode="active" shows ACTIVE listings, mode="sold" shows SOLD ones. */
export default function SellerListings({ mode }) {
  const sold = mode === 'sold';
  const { data, loading, error, reload } = useFetch(() => listingService.mine(sold ? 'SOLD' : 'ACTIVE'), [mode]);

  return (
    <>
      <PageHeader title={sold ? 'Sold products' : 'Active listings'}
        subtitle={sold ? 'Items that found a new home.' : 'Listings that buyers can see and order right now.'}
        action={!sold && <Link to="/listings/new" className="btn btn-primary">Add new listing</Link>} />
      {loading && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && (
        <EmptyState icon={sold ? PackageCheck : PackageSearch} title={sold ? 'Nothing sold yet' : 'No active listings'}
          message={sold ? 'Sold items appear here after an order is delivered.' : 'Publish a listing to start selling.'}
          actionLabel={sold ? undefined : 'Add new listing'} actionTo={sold ? undefined : '/listings/new'} />
      )}
      <div className="stack">
        {(data || []).map((l) => (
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
                <span>Listed {formatDate(l.createdAt)}</span>
              </div>
            </div>
            {!sold && <div className="row-actions"><Link to={`/listings/${l.id}/edit`} className="btn btn-outline btn-sm"><Pencil size={14} /> Edit</Link></div>}
          </article>
        ))}
      </div>
    </>
  );
}
