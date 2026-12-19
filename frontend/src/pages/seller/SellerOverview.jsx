import { Link } from 'react-router-dom';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { Eye, IndianRupee, PackageCheck, PackageSearch, Receipt, Star } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import StatCard from '../../components/dashboard/StatCard';
import ChartCard, { CHART_COLORS } from '../../components/dashboard/ChartCard';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { sellerService } from '../../services';
import { formatPrice } from '../../utils/format';

export default function SellerOverview() {
  const overview = useFetch(() => sellerService.overview());
  const analytics = useFetch(() => sellerService.analytics());
  const o = overview.data;
  const months = analytics.data?.monthly || [];
  const hasSales = months.some((m) => m.orders > 0);

  return (
    <>
      <PageHeader title="Seller overview" subtitle="A quick look at how your shop is doing."
        action={<Link to="/listings/new" className="btn btn-primary">Add new listing</Link>} />
      {overview.loading && <SkeletonRows count={2} />}
      {overview.error && <ErrorState message={overview.error} onRetry={overview.reload} />}
      {o && (
        <div className="stat-grid">
          <StatCard label="Active listings" value={o.activeListings} icon={PackageSearch} tone="violet" />
          <StatCard label="Sold products" value={o.soldProducts} icon={PackageCheck} tone="mint" />
          <StatCard label="Pending orders" value={o.pendingOrders} icon={Receipt} tone="coral" hint="Need your attention" />
          <StatCard label="Delivered revenue" value={formatPrice(o.totalRevenue)} icon={IndianRupee} tone="amber" />
          <StatCard label="Total views" value={o.totalViews} icon={Eye} tone="blue" />
          <StatCard label="Rating" value={o.reviewCount ? `${o.averageRating.toFixed(1)} / 5` : 'No reviews'} icon={Star} tone="pink" hint={`${o.reviewCount} reviews`} />
        </div>
      )}
      <ChartCard title="Orders in the last 6 months" subtitle="Excludes cancelled orders"
        empty={!analytics.loading && !hasSales ? 'No orders yet. Your chart appears after your first sale.' : null}>
        <ResponsiveContainer width="100%" height={260}>
          <BarChart data={months} margin={{ top: 8, right: 8, left: -16, bottom: 0 }}>
            <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#ECEAE4" />
            <XAxis dataKey="month" tickLine={false} axisLine={false} />
            <YAxis allowDecimals={false} tickLine={false} axisLine={false} />
            <Tooltip cursor={{ fill: '#F1EFFE' }} />
            <Bar dataKey="orders" name="Orders" fill={CHART_COLORS[0]} radius={[8, 8, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      </ChartCard>
    </>
  );
}
