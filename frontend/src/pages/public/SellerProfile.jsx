import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Calendar, MapPin, PackageSearch } from 'lucide-react';
import ProductGrid from '../../components/product/ProductGrid';
import Pagination from '../../components/common/Pagination';
import Stars, { RatingLine } from '../../components/common/Stars';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { listingService, reviewService } from '../../services';
import { formatDate, timeAgo } from '../../utils/format';

/** Public page of a seller: rating, active listings and reviews. No email or phone is shown here. */
export default function SellerProfile() {
  const { id } = useParams();
  const [reviewPage, setReviewPage] = useState(0);
  const profile = useFetch(() => reviewService.profile(id), [id]);
  const listings = useFetch(() => listingService.search({ sellerId: id, size: 12 }), [id]);
  const reviews = useFetch(() => reviewService.forSeller(id, reviewPage, 5), [id, reviewPage]);

  if (profile.loading) return <LoadingSpinner fullPage />;
  if (profile.error) {
    return <div className="container section"><ErrorState message={profile.error} onRetry={profile.reload} /></div>;
  }
  const p = profile.data;

  return (
    <div className="container section-tight">
      <section className="card profile-head">
        <span className="avatar xl">{p.fullName.split(' ').map((x) => x[0]).slice(0, 2).join('')}</span>
        <div>
          <h1 className="h-md">{p.fullName}</h1>
          <RatingLine rating={p.averageRating} count={p.reviewCount} size={16} />
          <div className="row-wrap muted" style={{ marginTop: 8 }}>
            {p.city && <span className="row"><MapPin size={15} /> {p.city}</span>}
            <span className="row"><Calendar size={15} /> Member since {formatDate(p.memberSince)}</span>
            <span className="row"><PackageSearch size={15} /> {p.activeListings} active listing{p.activeListings === 1 ? '' : 's'}</span>
          </div>
        </div>
      </section>

      <h2 className="mt">Listings by {p.fullName.split(' ')[0]}</h2>
      {listings.data && listings.data.content.length > 0
        ? <ProductGrid listings={listings.data.content} />
        : !listings.loading && <EmptyState title="No active listings" message="This seller has nothing for sale right now." />}

      <h2 className="mt">Reviews</h2>
      {reviews.data && reviews.data.content.length > 0 ? (
        <div className="stack">
          {reviews.data.content.map((r) => (
            <article key={r.id} className="card review-card">
              <div className="spread"><Stars value={r.rating} /><span className="faint">{timeAgo(r.createdAt)}</span></div>
              <p>{r.comment || 'No written review.'}</p>
              <span className="faint">{r.reviewerName} &middot; for {r.listingTitle}</span>
            </article>
          ))}
          <Pagination page={reviews.data.page} totalPages={reviews.data.totalPages} onChange={setReviewPage} />
        </div>
      ) : !reviews.loading && <EmptyState title="No reviews yet" message="Reviews appear here after buyers receive their orders." />}
    </div>
  );
}
