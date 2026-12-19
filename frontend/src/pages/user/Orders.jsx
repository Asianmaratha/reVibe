import { useState } from 'react';
import { ClipboardList, ShoppingBag } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import OrderCard from '../../components/orders/OrderCard';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { orderService } from '../../services';
import { ORDER_STATUSES } from '../../utils/constants';
import { humanize } from '../../utils/format';

/** mode="purchases": orders I placed (buyer). mode="sales": orders other people placed on my listings (seller). */
export default function Orders({ mode }) {
  const isSales = mode === 'sales';
  const [filter, setFilter] = useState('ALL');
  const { data, loading, error, reload } = useFetch(() => (isSales ? orderService.sales() : orderService.purchases()), [mode]);

  const list = (data || []).filter((o) => filter === 'ALL' || o.status === filter);

  return (
    <>
      <PageHeader title={isSales ? 'My orders' : 'My purchases'}
        subtitle={isSales ? 'Orders buyers placed on your listings. Move them forward as you confirm, ship and deliver.'
          : 'Track everything you have bought. Payment is Cash on Delivery.'} />

      <div className="chip-row" role="tablist" aria-label="Filter by status">
        {['ALL', ...ORDER_STATUSES].map((s) => (
          <button key={s} className={`chip ${filter === s ? 'active' : ''}`} onClick={() => setFilter(s)}>
            {s === 'ALL' ? 'All' : humanize(s)}
          </button>
        ))}
      </div>

      {loading && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {!loading && !error && list.length === 0 && (
        isSales
          ? <EmptyState icon={ClipboardList} title="No orders yet" message="When someone buys your product, the order shows up here." actionLabel="Add a listing" actionTo="/listings/new" />
          : <EmptyState icon={ShoppingBag} title="No purchases yet" message="Your orders will appear here after you buy something." actionLabel="Explore products" actionTo="/explore" />
      )}
      <div className="stack">
        {list.map((o) => <OrderCard key={o.id} order={o} mode={isSales ? 'seller' : 'buyer'} onChanged={reload} />)}
      </div>
    </>
  );
}
