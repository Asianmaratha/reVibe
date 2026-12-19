import {
  Bar, BarChart, CartesianGrid, Cell, Legend, Line, LineChart, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import PageHeader from '../../components/common/PageHeader';
import ChartCard, { CHART_COLORS } from '../../components/dashboard/ChartCard';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { formatPrice, humanize } from '../../utils/format';

export default function AdminAnalytics() {
  const { data, loading, error, reload } = useFetch(() => adminService.analytics());
  const byCategory = [...(data?.listingsByCategory || [])].sort((a, b) => b.count - a.count);
  const byStatus = (data?.ordersByStatus || []).map((s) => ({ name: humanize(s.name), value: s.count }));
  const hasOrders = data?.ordersByMonth.some((m) => m.orders > 0);

  return (
    <>
      <PageHeader title="Platform analytics" subtitle="Orders, sign-ups and inventory for the last 6 months." />
      {loading && <SkeletonRows count={3} />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && (
        <div className="chart-grid">
          <ChartCard title="Orders by month" subtitle="Cancelled orders excluded" empty={!hasOrders ? 'No orders in this period.' : null}>
            <ResponsiveContainer width="100%" height={280}>
              <BarChart data={data.ordersByMonth} margin={{ top: 8, right: 8, left: -12, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#ECEAE4" />
                <XAxis dataKey="month" tickLine={false} axisLine={false} />
                <YAxis allowDecimals={false} tickLine={false} axisLine={false} />
                <Tooltip formatter={(v, name) => (name === 'Order value' ? formatPrice(v) : v)} />
                <Bar dataKey="orders" name="Orders" fill={CHART_COLORS[0]} radius={[8, 8, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </ChartCard>

          <ChartCard title="New users by month">
            <ResponsiveContainer width="100%" height={280}>
              <LineChart data={data.signupsByMonth} margin={{ top: 8, right: 8, left: -12, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#ECEAE4" />
                <XAxis dataKey="name" tickLine={false} axisLine={false} />
                <YAxis allowDecimals={false} tickLine={false} axisLine={false} />
                <Tooltip />
                <Line type="monotone" dataKey="count" name="New users" stroke={CHART_COLORS[2]} strokeWidth={3} dot={{ r: 4 }} />
              </LineChart>
            </ResponsiveContainer>
          </ChartCard>

          <ChartCard title="Listings by category" empty={byCategory.length === 0 ? 'No listings yet.' : null}>
            <ResponsiveContainer width="100%" height={Math.max(260, byCategory.length * 34)}>
              <BarChart data={byCategory} layout="vertical" margin={{ top: 8, right: 16, left: 24, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" horizontal={false} stroke="#ECEAE4" />
                <XAxis type="number" allowDecimals={false} tickLine={false} axisLine={false} />
                <YAxis type="category" dataKey="name" width={110} tickLine={false} axisLine={false} />
                <Tooltip />
                <Bar dataKey="count" name="Listings" fill={CHART_COLORS[1]} radius={[0, 8, 8, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </ChartCard>

          <ChartCard title="Orders by status" empty={byStatus.length === 0 ? 'No orders yet.' : null}>
            <ResponsiveContainer width="100%" height={280}>
              <PieChart>
                <Pie data={byStatus} dataKey="value" nameKey="name" innerRadius={60} outerRadius={100} paddingAngle={3}>
                  {byStatus.map((s, i) => <Cell key={s.name} fill={CHART_COLORS[i % CHART_COLORS.length]} />)}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </ChartCard>
        </div>
      )}
    </>
  );
}
