import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Star } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import Stars from '../../components/common/Stars';
import ReviewModal from '../../components/orders/ReviewModal';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { orderService, reviewService } from '../../services';
import { formatDate } from '../../utils/format';

export default function MyReviews() {
  const [reviewing, setReviewing] = useState(null);
  const reviews = useFetch(() => reviewService.mine());
  const purchases = useFetch(() => orderService.purchases());
  const waiting = (purchases.data || []).filter((o) => o.canReview);

  const refresh = () => { reviews.reload(); purchases.reload(); };

  return (
    <>
      <PageHeader title="My reviews" subtitle="Reviews you wrote about sellers." />

      {waiting.length > 0 && (
        <section className="card highlight">
          <h3>Waiting for your review</h3>
          <div className="stack">
            {waiting.map((o) => (
              <div key={o.id} className="spread">
                <span>{o.listingTitle} <span className="faint">from {o.sellerName}</span></span>
                <button className="btn btn-secondary btn-sm" onClick={() => setReviewing(o)}><Star size={14} /> Review</button>
              </div>
            ))}
          </div>
        </section>
      )}

      {reviews.loading && <SkeletonRows count={3} />}
      {reviews.error && <ErrorState message={reviews.error} onRetry={reviews.reload} />}
      {reviews.data && reviews.data.length === 0 && !reviews.loading && (
        <EmptyState icon={Star} title="No reviews yet" message="After an order is delivered you can rate the seller here."
          actionLabel="View my purchases" actionTo="/orders/purchases" />
      )}
      <div className="stack">
        {(reviews.data || []).map((r) => (
          <article key={r.id} className="card review-card">
            <div className="spread"><Stars value={r.rating} /><span className="faint">{formatDate(r.createdAt)}</span></div>
            <p>{r.comment || 'No written review.'}</p>
            <span className="faint">For <Link to={`/sellers/${r.sellerId}`}>{r.sellerName}</Link> &middot; {r.listingTitle}</span>
          </article>
        ))}
      </div>

      {reviewing && <ReviewModal order={reviewing} onClose={() => setReviewing(null)} onDone={refresh} />}
    </>
  );
}
