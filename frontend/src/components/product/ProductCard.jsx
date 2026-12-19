import { Link } from 'react-router-dom';
import { Heart, MapPin } from 'lucide-react';
import SafeImage from '../common/SafeImage';
import { RatingLine } from '../common/Stars';
import { useWishlist } from '../../context/WishlistContext';
import { useAuth } from '../../context/AuthContext';
import { conditionLabel } from '../../utils/constants';
import { formatPrice } from '../../utils/format';

export default function ProductCard({ listing }) {
  const { has, toggle } = useWishlist();
  const { user } = useAuth();
  const saved = has(listing.id);
  const isOwn = user?.id === listing.sellerId;
  const unavailable = listing.status !== 'ACTIVE';

  return (
    <article className="product-card">
      <Link to={`/listings/${listing.id}`} className="product-media" aria-label={listing.title}>
        <SafeImage src={listing.primaryImage} alt={listing.title} />
        <span className={`cond-pill cond-${listing.condition}`}>{conditionLabel(listing.condition)}</span>
        {listing.discountPercent && <span className="discount-pill">{listing.discountPercent}% OFF</span>}
        {unavailable && <span className="sold-overlay">{listing.status === 'SOLD' ? 'Sold' : 'Reserved'}</span>}
      </Link>

      {!isOwn && (
        <button className={`wish-btn ${saved ? 'saved' : ''}`} onClick={() => toggle(listing.id)}
          aria-label={saved ? 'Remove from wishlist' : 'Add to wishlist'} aria-pressed={saved}>
          <Heart size={18} fill={saved ? 'currentColor' : 'none'} />
        </button>
      )}

      <div className="product-body">
        <span className="product-cat">{listing.categoryName}</span>
        <Link to={`/listings/${listing.id}`} className="product-title">{listing.title}</Link>
        <div className="price-row">
          <span className="price">{formatPrice(listing.price)}</span>
          {listing.originalPrice && Number(listing.originalPrice) > Number(listing.price) && (
            <span className="price-old">{formatPrice(listing.originalPrice)}</span>
          )}
        </div>
        <div className="product-meta">
          <span className="meta-item"><MapPin size={14} /> {listing.location}</span>
        </div>
        <div className="product-seller">
          <Link to={`/sellers/${listing.sellerId}`} className="seller-name">{listing.sellerName}</Link>
          <RatingLine rating={listing.sellerRating} count={listing.sellerReviewCount} size={13} />
        </div>
      </div>
    </article>
  );
}
