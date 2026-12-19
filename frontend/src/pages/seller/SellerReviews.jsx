import { useState } from 'react';
import { Star } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import Pagination from '../../components/common/Pagination';
import Stars from '../../components/common/Stars';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { reviewService } from '../../services';
import { useAuth } from '../../context/AuthContext';
import { timeAgo } from '../../utils/format';

export default function SellerReviews() {
  const { user } = useAuth();
  const [page, setPage] = useState(0);
  const profile = useFetch(() => reviewService.profile(user.id), [user.id]);
  const reviews = useFetch(() => reviewService.forSeller(user.id, page, 6), [user.id, page]);
  const p = profile.data;

  return (
    <>
      <PageHeader title="Reviews & ratings" subtitle="What buyers say about you." />
      {p && (
        <div className="card rating-summary">
          <div className="big-rating">{p.reviewCount ? p.averageRating.toFixed(1) : '-'}</div>
          <div>
            <Stars value={p.averageRating} size={22} />
            <p className="muted" style={{ margin: 0 }}>{p.reviewCount} review{p.reviewCount === 1 ? '' : 's'}</p>
          </div>
        </div>
      )}
      {reviews.loading && <SkeletonRows count={3} />}
      {reviews.error && <ErrorState message={reviews.error} onRetry={reviews.reload} />}
      {reviews.data && reviews.data.content.length === 0 && (
        <EmptyState icon={Star} title="No reviews yet" message="Buyers can review you after an order is delivered." />
      )}
      <div className="stack">
        {(reviews.data?.content || []).map((r) => (
          <article key={r.id} className="card review-card">
            <div className="spread"><Stars value={r.rating} /><span className="faint">{timeAgo(r.createdAt)}</span></div>
            <p>{r.comment || 'No written review.'}</p>
            <span className="faint">{r.reviewerName} &middot; {r.listingTitle}</span>
          </article>
        ))}
      </div>
      {reviews.data && <Pagination page={reviews.data.page} totalPages={reviews.data.totalPages} onChange={setPage} />}
    </>
  );
}
