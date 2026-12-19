import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  Calendar, Eye, Flag, Heart, Info, Mail, MapPin, Pencil, Phone, ShieldCheck, ShoppingBag, Tag,
} from 'lucide-react';
import ImageGallery from '../../components/product/ImageGallery';
import ProductGrid from '../../components/product/ProductGrid';
import BuyModal from '../../components/product/BuyModal';
import ReportModal from '../../components/product/ReportModal';
import StatusBadge from '../../components/common/StatusBadge';
import { RatingLine } from '../../components/common/Stars';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { listingService } from '../../services';
import { useAuth } from '../../context/AuthContext';
import { useWishlist } from '../../context/WishlistContext';
import { conditionLabel } from '../../utils/constants';
import { formatDate, formatPrice, humanize } from '../../utils/format';

const VERDICT_TEXT = {
  BELOW_AVERAGE: 'Priced below similar listings',
  FAIR: 'Priced in line with similar listings',
  ABOVE_AVERAGE: 'Priced above similar listings',
  NOT_ENOUGH_DATA: 'Not enough similar listings to compare yet',
};

export default function ProductDetails() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();
  const { has, toggle } = useWishlist();
  const [buying, setBuying] = useState(false);
  const [reporting, setReporting] = useState(false);
  const [showContact, setShowContact] = useState(false);

  const listing = useFetch(() => listingService.get(id), [id]);
  const similar = useFetch(() => listingService.similar(id), [id]);
  const insight = useFetch(() => listingService.priceInsight(id), [id]);

  if (listing.loading) return <LoadingSpinner fullPage />;
  if (listing.error || !listing.data) {
    const notFound = listing.error?.toLowerCase().includes('not found');
    return (
      <div className="container section">
        {notFound
          ? <EmptyState title="Listing not found" message="This product may have been removed or sold." actionLabel="Browse products" actionTo="/explore" />
          : <ErrorState message={listing.error} onRetry={listing.reload} />}
      </div>
    );
  }

  const l = listing.data;
  const saved = has(l.id);
  const needLogin = (action) => {
    navigate('/login', { state: { from: `/listings/${l.id}` } });
    return action;
  };

  const startBuy = () => (isAuthenticated ? setBuying(true) : needLogin());
  const startReport = () => (isAuthenticated ? setReporting(true) : needLogin());
  const openContact = () => (isAuthenticated ? setShowContact((s) => !s) : needLogin());

  return (
    <div className="container section-tight">
      <nav className="breadcrumbs" aria-label="Breadcrumb">
        <Link to="/">Home</Link> / <Link to="/explore">Explore</Link> / <Link to={`/explore?category=${l.categorySlug}`}>{l.categoryName}</Link> / <span>{l.title}</span>
      </nav>

      <div className="details-grid">
        <ImageGallery images={l.images} title={l.title} />

        <div className="details-info">
          <div className="row-wrap">
            <span className={`cond-tag cond-${l.condition}`}>{conditionLabel(l.condition)}</span>
            <span className="badge badge-gray"><Tag size={12} /> {l.categoryName}</span>
            {l.status !== 'ACTIVE' && <StatusBadge status={l.status} />}
          </div>
          <h1 className="details-title">{l.title}</h1>

          <div className="price-row big">
            <span className="price">{formatPrice(l.price)}</span>
            {l.originalPrice && Number(l.originalPrice) > Number(l.price) && (
              <>
                <span className="price-old">{formatPrice(l.originalPrice)}</span>
                <span className="discount-tag">{l.discountPercent}% off</span>
              </>
            )}
          </div>

          <ul className="meta-list">
            <li><MapPin size={16} /> {l.location}</li>
            <li><Calendar size={16} /> Listed on {formatDate(l.createdAt)}</li>
            <li><Eye size={16} /> {l.viewCount} views</li>
            <li><Heart size={16} /> {l.wishlistCount} saved</li>
          </ul>

          {l.status !== 'ACTIVE' && (
            <div className="info-box warn"><Info size={18} /><span>
              This product is {humanize(l.status).toLowerCase()} and cannot be purchased right now.
            </span></div>
          )}

          <div className="action-row">
            {l.owner ? (
              <Link to={`/listings/${l.id}/edit`} className="btn btn-primary btn-lg"><Pencil size={18} /> Edit your listing</Link>
            ) : (
              <button className="btn btn-primary btn-lg" onClick={startBuy} disabled={!l.canBuy}>
                <ShoppingBag size={18} /> {l.canBuy ? 'Buy Now' : 'Unavailable'}
              </button>
            )}
            {!l.owner && (
              <button className={`btn btn-outline btn-lg ${saved ? 'is-saved' : ''}`} onClick={() => toggle(l.id)} aria-pressed={saved}>
                <Heart size={18} fill={saved ? 'currentColor' : 'none'} /> {saved ? 'Saved' : 'Add to Wishlist'}
              </button>
            )}
          </div>

          <section className="seller-card">
            <div className="seller-head">
              <span className="avatar">{l.seller.fullName.split(' ').map((p) => p[0]).slice(0, 2).join('')}</span>
              <div>
                <Link to={`/sellers/${l.seller.id}`} className="seller-link">{l.seller.fullName}</Link>
                <div><RatingLine rating={l.seller.averageRating} count={l.seller.reviewCount} /></div>
                <span className="faint">{l.seller.city ? `${l.seller.city} · ` : ''}Member since {formatDate(l.seller.memberSince)}</span>
              </div>
            </div>
            {!l.owner && (
              <>
                <button className="btn btn-outline btn-block" onClick={openContact}>
                  {showContact ? 'Hide contact details' : 'Contact seller'}
                </button>
                {showContact && (
                  <div className="contact-box">
                    {l.seller.contactEmail && <a href={`mailto:${l.seller.contactEmail}`}><Mail size={16} /> {l.seller.contactEmail}</a>}
                    {l.seller.contactPhone
                      ? <a href={`tel:${l.seller.contactPhone}`}><Phone size={16} /> {l.seller.contactPhone}</a>
                      : <span className="faint">The seller has not added a phone number.</span>}
                    <span className="faint">Stay safe: meet in public places and pay only on delivery.</span>
                  </div>
                )}
              </>
            )}
          </section>

          {!l.owner && (
            <button className="link-btn report-link" onClick={startReport}><Flag size={14} /> Report this listing</button>
          )}
        </div>
      </div>

      <div className="details-lower">
        <section className="card">
          <h3>Description</h3>
          <p className="desc">{l.description}</p>
        </section>

        {insight.data && (
          <aside className="card insight-card">
            <h3><ShieldCheck size={18} /> Price check</h3>
            <p className={`verdict verdict-${insight.data.verdict}`}>{VERDICT_TEXT[insight.data.verdict]}</p>
            {insight.data.averagePrice && (
              <p className="muted">
                Similar listings average {formatPrice(insight.data.averagePrice)} (range {formatPrice(insight.data.minPrice)} to {formatPrice(insight.data.maxPrice)}, based on {insight.data.sampleSize} items).
              </p>
            )}
            <p className="faint">This is a simple rule-based comparison, not an AI prediction. AI price estimation is planned for a future version.</p>
          </aside>
        )}
      </div>

      {similar.data && similar.data.length > 0 && (
        <section className="section-tight">
          <h2>Similar products</h2>
          <p className="muted">Same category, closest in price.</p>
          <ProductGrid listings={similar.data} />
        </section>
      )}

      {buying && <BuyModal listing={l} onClose={() => setBuying(false)} onUnavailable={listing.reload} />}
      {reporting && <ReportModal listingId={l.id} onClose={() => setReporting(false)} />}
    </div>
  );
}
