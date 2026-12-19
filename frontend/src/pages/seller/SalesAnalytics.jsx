import {
  Bar, CartesianGrid, Cell, ComposedChart, Legend, Line, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import PageHeader from '../../components/common/PageHeader';
import ChartCard, { CHART_COLORS } from '../../components/dashboard/ChartCard';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { sellerService } from '../../services';
import { formatPrice, humanize } from '../../utils/format';

export default function SalesAnalytics() {
  const { data, loading, error, reload } = useFetch(() => sellerService.analytics());
  const hasSales = data?.monthly.some((m) => m.orders > 0);
  const statusData = (data?.listingsByStatus || []).map((s) => ({ name: humanize(s.name), value: s.count }));

  return (
    <>
      <PageHeader title="Sales analytics" subtitle="Orders and order value for the last 6 months (cancelled orders are not counted)." />
      {loading && <SkeletonRows count={3} />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && (
        <div className="chart-grid">
          <ChartCard title="Orders and value by month" empty={!hasSales ? 'No orders in the last 6 months.' : null}>
            <ResponsiveContainer width="100%" height={300}>
              <ComposedChart data={data.monthly} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#ECEAE4" />
                <XAxis dataKey="month" tickLine={false} axisLine={false} />
                <YAxis yAxisId="left" allowDecimals={false} tickLine={false} axisLine={false} />
                <YAxis yAxisId="right" orientation="right" tickLine={false} axisLine={false} tickFormatter={(v) => `${Math.round(v / 1000)}k`} />
                <Tooltip formatter={(v, name) => (name === 'Order value' ? formatPrice(v) : v)} />
                <Legend />
                <Bar yAxisId="left" dataKey="orders" name="Orders" fill={CHART_COLORS[0]} radius={[8, 8, 0, 0]} />
                <Line yAxisId="right" type="monotone" dataKey="revenue" name="Order value" stroke={CHART_COLORS[1]} strokeWidth={3} dot={{ r: 4 }} />
              </ComposedChart>
            </ResponsiveContainer>
          </ChartCard>

          <ChartCard title="My listings by status" empty={statusData.length === 0 ? 'No listings yet.' : null}>
            <ResponsiveContainer width="100%" height={300}>
              <PieChart>
                <Pie data={statusData} dataKey="value" nameKey="name" innerRadius={60} outerRadius={100} paddingAngle={3}>
                  {statusData.map((s, i) => <Cell key={s.name} fill={CHART_COLORS[i % CHART_COLORS.length]} />)}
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
