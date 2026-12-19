import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowRight, BadgeCheck, Camera, HandCoins, Leaf, Lock, MessageCircle, PackageCheck, Search, ShieldCheck, Sparkles,
  Star, Tag, Truck, Users,
} from 'lucide-react';
import SearchBar from '../../components/product/SearchBar';
import ProductGrid from '../../components/product/ProductGrid';
import CategoryCard from '../../components/category/CategoryCard';
import { SkeletonGrid } from '../../components/common/SkeletonLoader';
import { ErrorState } from '../../components/common/EmptyState';
import SafeImage from '../../components/common/SafeImage';
import Stars from '../../components/common/Stars';
import useFetch from '../../hooks/useFetch';
import { api, contactService, listingService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { formatPrice, getErrorMessage, timeAgo } from '../../utils/format';

function HeroCollage({ listings }) {
  const picks = listings.slice(0, 3);
  if (picks.length < 3) {
    return (
      <div className="hero-art" aria-hidden="true">
        <div className="art-blob b1" /><div className="art-blob b2" />
        <div className="art-card c1"><Tag size={30} /></div>
        <div className="art-card c2"><Leaf size={30} /></div>
        <div className="art-card c3"><Sparkles size={30} /></div>
      </div>
    );
  }
  return (
    <div className="hero-art">
      <div className="art-blob b1" /><div className="art-blob b2" />
      {picks.map((l, i) => (
        <Link key={l.id} to={`/listings/${l.id}`} className={`collage-card c${i + 1}`}>
          <SafeImage src={l.primaryImage} alt={l.title} />
          <div className="collage-info"><span>{l.title}</span><b>{formatPrice(l.price)}</b></div>
        </Link>
      ))}
      <div className="float-chip chip-a"><Leaf size={16} /> Give it a second life</div>
      <div className="float-chip chip-b"><ShieldCheck size={16} /> Verified sellers</div>
    </div>
  );
}

function ProductSection({ eyebrow, title, subtitle, state, to }) {
  const { data, loading, error, reload } = state;
  if (!loading && !error && (!data || data.length === 0)) return null;
  return (
    <section className="section-tight">
      <div className="container">
        <div className="section-head">
          <div>
            <span className="eyebrow">{eyebrow}</span>
            <h2>{title}</h2>
            <p>{subtitle}</p>
          </div>
          <Link to={to} className="btn btn-ghost">View all <ArrowRight size={16} /></Link>
        </div>
        {loading && <SkeletonGrid count={4} />}
        {error && <ErrorState message={error} onRetry={reload} />}
        {data && <ProductGrid listings={data} />}
      </div>
    </section>
  );
}

function Newsletter() {
  const toast = useToast();
  const [email, setEmail] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await contactService.subscribe(email);
      toast.success(res.message);
      setEmail('');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="section-tight">
      <div className="container">
        <div className="newsletter">
          <div>
            <h2>Get the best finds in your inbox</h2>
            <p>Fresh deals and new arrivals, once a week. No spam, unsubscribe anytime.</p>
          </div>
          <form onSubmit={submit} className="newsletter-form">
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@example.com"
              aria-label="Email address" />
            <button className="btn btn-secondary" disabled={busy}>{busy ? 'Subscribing...' : 'Subscribe'}</button>
          </form>
        </div>
      </div>
    </section>
  );
}

export default function Home() {
  const navigate = useNavigate();
  const categories = useFetch(() => listingService.categories());
  const featured = useFetch(() => listingService.featured());
  const recent = useFetch(() => listingService.recent());
  const trending = useFetch(() => listingService.trending());
  const testimonials = useFetch(() => api.get('/reviews/featured').then((r) => r.data));

  const goSearch = ({ q, category }) => {
    const params = new URLSearchParams();
    if (q) params.set('q', q);
    if (category) params.set('category', category);
    navigate(`/explore?${params.toString()}`);
  };

  return (
    <>
      <section className="hero">
        <div className="container hero-grid">
          <div className="hero-copy">
            <span className="eyebrow"><Sparkles size={14} /> The smart way to buy and sell pre-loved</span>
            <h1>Give Pre-Loved Products a <span className="gradient-text">New Life.</span></h1>
            <p className="hero-sub">
              Discover amazing pre-owned finds, sell what you no longer need, and make every purchase meaningful.
            </p>
            <SearchBar categories={categories.data || []} onSearch={goSearch} />
            <div className="row-wrap hero-cta">
              <Link to="/explore" className="btn btn-primary btn-lg">Explore Now <ArrowRight size={18} /></Link>
              <Link to="/listings/new" className="btn btn-outline btn-lg">Start Selling</Link>
            </div>
            <ul className="hero-points">
              <li><BadgeCheck size={16} /> Cash on Delivery</li>
              <li><ShieldCheck size={16} /> Report &amp; moderation</li>
              <li><Leaf size={16} /> Good for the planet</li>
            </ul>
          </div>
          <HeroCollage listings={featured.data || []} />
        </div>
      </section>

      <section className="section-tight">
        <div className="container">
          <div className="section-head">
            <div>
              <span className="eyebrow">Browse by interest</span>
              <h2>Popular categories</h2>
              <p>Everything you need, from phones to furniture.</p>
            </div>
            <Link to="/categories" className="btn btn-ghost">All categories <ArrowRight size={16} /></Link>
          </div>
          {categories.error && <ErrorState message={categories.error} onRetry={categories.reload} />}
          {categories.loading && <div className="skeleton skeleton-row" style={{ height: 120 }} />}
          {categories.data && (
            <div className="category-grid">
              {categories.data.map((c) => <CategoryCard key={c.id} category={c} />)}
            </div>
          )}
        </div>
      </section>

      <ProductSection eyebrow="Most viewed" title="Featured products" subtitle="Loved by the ReVibe community."
        state={featured} to="/explore?sort=popular" />
      <ProductSection eyebrow="Just in" title="Recently listed" subtitle="Fresh arrivals from sellers near you."
        state={recent} to="/explore?sort=newest" />
      <ProductSection eyebrow="Best savings" title="Trending deals" subtitle="Biggest discounts compared to the original price."
        state={trending} to="/explore?sort=price_asc" />

      <section className="section">
        <div className="container">
          <div className="center section-intro">
            <span className="eyebrow">Simple &amp; quick</span>
            <h2>How ReVibe works</h2>
            <p className="muted">Three easy steps from browsing to your doorstep.</p>
          </div>
          <div className="steps-grid">
            {[
              { icon: Search, title: 'Find what you love', text: 'Search and filter by category, price, condition and location to find the perfect pre-owned item.' },
              { icon: MessageCircle, title: 'Check and order', text: 'Read the details, check the seller rating, then place a Cash on Delivery order in a minute.' },
              { icon: PackageCheck, title: 'Receive and review', text: 'Pay the seller when you receive the product, then rate your experience to help others.' },
            ].map((s, i) => (
              <div className="step-card" key={s.title}>
                <span className="step-num">{i + 1}</span>
                <div className="step-icon"><s.icon size={26} /></div>
                <h3>{s.title}</h3>
                <p className="muted">{s.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section why">
        <div className="container">
          <div className="center section-intro">
            <span className="eyebrow">Why ReVibe</span>
            <h2>A marketplace built on trust</h2>
          </div>
          <div className="feature-grid">
            {[
              { icon: HandCoins, title: 'Save more', text: 'Quality products at a fraction of the original price.' },
              { icon: Camera, title: 'Real photos', text: 'Sellers upload their own photos, so you see the actual item.' },
              { icon: Leaf, title: 'Sustainable', text: 'Every reused product means less waste and a smaller footprint.' },
              { icon: Users, title: 'Rated sellers', text: 'Ratings and reviews come only from buyers with a delivered order.' },
            ].map((f) => (
              <div className="feature-card" key={f.title}>
                <div className="feature-icon"><f.icon size={24} /></div>
                <h3>{f.title}</h3>
                <p className="muted">{f.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section-tight">
        <div className="container">
          <div className="trust-panel">
            <div>
              <span className="eyebrow">Trust &amp; safety</span>
              <h2>Shop with confidence</h2>
              <p className="muted">
                We built safety into every step. You pay only on delivery, suspicious listings can be reported in one click,
                and our moderators review every report.
              </p>
              <Link to="/about#safety" className="btn btn-primary">Learn how we keep you safe</Link>
            </div>
            <ul className="trust-list">
              <li><Truck size={20} /> <div><b>Cash on Delivery</b><span>No online payment details needed.</span></div></li>
              <li><ShieldCheck size={20} /> <div><b>Listing moderation</b><span>Reported listings are reviewed by admins.</span></div></li>
              <li><Lock size={20} /> <div><b>Private by design</b><span>Contact details are shown to logged-in users only.</span></div></li>
            </ul>
          </div>
        </div>
      </section>

      {testimonials.data && testimonials.data.length > 0 && (
        <section className="section">
          <div className="container">
            <div className="center section-intro">
              <span className="eyebrow">Community reviews</span>
              <h2>What buyers say about sellers</h2>
              <p className="muted">Real reviews, written by buyers after a delivered order.</p>
            </div>
            <div className="testimonial-grid">
              {testimonials.data.map((r) => (
                <figure className="testimonial" key={r.id}>
                  <Stars value={r.rating} size={18} />
                  <blockquote>&ldquo;{r.comment || 'Great experience!'}&rdquo;</blockquote>
                  <figcaption>
                    <b>{r.reviewerName}</b>
                    <span className="faint">bought from {r.sellerName} &middot; {timeAgo(r.createdAt)}</span>
                  </figcaption>
                </figure>
              ))}
            </div>
          </div>
        </section>
      )}

      <Newsletter />
    </>
  );
}
