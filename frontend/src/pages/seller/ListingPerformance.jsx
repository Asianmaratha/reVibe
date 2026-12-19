import { Link } from 'react-router-dom';
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import PageHeader from '../../components/common/PageHeader';
import ChartCard, { CHART_COLORS } from '../../components/dashboard/ChartCard';
import StatusBadge from '../../components/common/StatusBadge';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { sellerService } from '../../services';
import { formatPrice } from '../../utils/format';

const short = (t) => (t.length > 16 ? `${t.slice(0, 15)}…` : t);

export default function ListingPerformance() {
  const { data, loading, error, reload } = useFetch(() => sellerService.performance());
  const top = [...(data || [])].sort((a, b) => b.views - a.views).slice(0, 8).map((p) => ({ ...p, label: short(p.title) }));

  return (
    <>
      <PageHeader title="Listing performance" subtitle="See which listings get attention, saves and orders." />
      {loading && <SkeletonRows count={3} />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && <EmptyState title="No listings yet" message="Publish a listing to see how it performs." actionLabel="Add new listing" actionTo="/listings/new" />}
      {data && data.length > 0 && (
        <>
          <ChartCard title="Top listings by views" subtitle="Views, wishlist saves and orders">
            <ResponsiveContainer width="100%" height={300}>
              <BarChart data={top} margin={{ top: 8, right: 8, left: -12, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#ECEAE4" />
                <XAxis dataKey="label" tickLine={false} axisLine={false} interval={0} angle={-20} textAnchor="end" height={60} />
                <YAxis allowDecimals={false} tickLine={false} axisLine={false} />
                <Tooltip />
                <Legend verticalAlign="top" />
                <Bar dataKey="views" name="Views" fill={CHART_COLORS[0]} radius={[6, 6, 0, 0]} />
                <Bar dataKey="wishlistCount" name="Saves" fill={CHART_COLORS[1]} radius={[6, 6, 0, 0]} />
                <Bar dataKey="orders" name="Orders" fill={CHART_COLORS[2]} radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </ChartCard>

          <div className="card table-card">
            <div className="table-scroll">
              <table className="table">
                <thead><tr><th>Listing</th><th>Status</th><th>Price</th><th>Views</th><th>Saves</th><th>Orders</th></tr></thead>
                <tbody>
                  {data.map((p) => (
                    <tr key={p.listingId}>
                      <td><Link to={`/listings/${p.listingId}`}>{p.title}</Link></td>
                      <td><StatusBadge status={p.status} /></td>
                      <td>{formatPrice(p.price)}</td>
                      <td>{p.views}</td>
                      <td>{p.wishlistCount}</td>
                      <td>{p.orders}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </>
  );
}
