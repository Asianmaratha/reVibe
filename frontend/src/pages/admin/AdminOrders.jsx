import { useState } from 'react';
import PageHeader from '../../components/common/PageHeader';
import OrderCard from '../../components/orders/OrderCard';
import Pagination from '../../components/common/Pagination';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';

export default function AdminOrders() {
  const [page, setPage] = useState(0);
  const { data, loading, error, reload } = useFetch(() => adminService.orders({ page, size: 8 }), [page]);
  return (
    <>
      <PageHeader title="Order management" subtitle="Every order on the platform (read only)." />
      {loading && !data && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && <EmptyState title="No orders yet" />}
      <div className="stack">
        {(data?.content || []).map((o) => <OrderCard key={o.id} order={o} mode="admin" />)}
      </div>
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}
    </>
  );
}
