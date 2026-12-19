import { Link } from 'react-router-dom';
import { ClipboardList, Heart, ListChecks, PackageSearch, PlusCircle, ShoppingBag, Star, Store } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import StatCard from '../../components/dashboard/StatCard';
import OrderCard from '../../components/orders/OrderCard';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { authService, orderService } from '../../services';
import { useAuth } from '../../context/AuthContext';

export default function UserDashboard() {
  const { user } = useAuth();
  const summary = useFetch(() => authService.dashboard());
  const purchases = useFetch(() => orderService.purchases());

  const s = summary.data;
  return (
    <>
      <PageHeader title={`Hello, ${user.fullName.split(' ')[0]}`} subtitle="Here is what is happening with your account."
        action={<Link to="/listings/new" className="btn btn-primary"><PlusCircle size={18} /> Add new listing</Link>} />

      {summary.error && <ErrorState message={summary.error} onRetry={summary.reload} />}
      {summary.loading && <SkeletonRows count={2} />}
      {s && (
        <div className="stat-grid">
          <StatCard label="My listings" value={s.myListings} icon={ListChecks} tone="violet" hint={`${s.activeListings} active`} />
          <StatCard label="Open sales" value={s.openSales} icon={ClipboardList} tone="coral" hint="Orders to handle" />
          <StatCard label="My purchases" value={s.purchases} icon={ShoppingBag} tone="mint" />
          <StatCard label="Wishlist" value={s.wishlistItems} icon={Heart} tone="pink" />
          <StatCard label="Reviews written" value={s.reviewsWritten} icon={Star} tone="amber" />
        </div>
      )}

      <div className="quick-links">
        <Link to="/explore" className="card quick"><PackageSearch size={22} /> Explore products</Link>
        <Link to="/seller" className="card quick"><Store size={22} /> Open seller hub</Link>
        <Link to="/orders/sales" className="card quick"><ClipboardList size={22} /> Manage my orders</Link>
      </div>

      <h2 className="mt">Recent purchases</h2>
      {purchases.loading && <SkeletonRows count={2} />}
      {purchases.error && <ErrorState message={purchases.error} onRetry={purchases.reload} />}
      {purchases.data && purchases.data.length === 0 && <p className="muted">You have not bought anything yet. <Link to="/explore">Start exploring</Link></p>}
      <div className="stack">
        {(purchases.data || []).slice(0, 3).map((o) => <OrderCard key={o.id} order={o} mode="buyer" onChanged={purchases.reload} />)}
      </div>
    </>
  );
}
