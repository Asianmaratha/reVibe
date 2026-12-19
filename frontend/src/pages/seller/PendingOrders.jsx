import { Receipt } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import OrderCard from '../../components/orders/OrderCard';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { orderService } from '../../services';

const OPEN = ['PENDING', 'CONFIRMED', 'SHIPPED'];

export default function PendingOrders() {
  const { data, loading, error, reload } = useFetch(() => orderService.sales());
  const open = (data || []).filter((o) => OPEN.includes(o.status));

  return (
    <>
      <PageHeader title="Pending orders" subtitle="Orders that still need action: confirm, ship and mark as delivered." />
      {loading && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {!loading && !error && open.length === 0 && (
        <EmptyState icon={Receipt} title="You are all caught up" message="There are no open orders right now." />
      )}
      <div className="stack">
        {open.map((o) => <OrderCard key={o.id} order={o} mode="seller" onChanged={reload} />)}
      </div>
    </>
  );
}
