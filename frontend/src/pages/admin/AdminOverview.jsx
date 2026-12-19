import { Link } from 'react-router-dom';
import { ClipboardList, Flag, IndianRupee, PackageSearch, Users } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import StatCard from '../../components/dashboard/StatCard';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { formatPrice } from '../../utils/format';

export default function AdminOverview() {
  const { data, loading, error, reload } = useFetch(() => adminService.overview());
  return (
    <>
      <PageHeader title="Admin overview" subtitle="Health of the ReVibe marketplace at a glance." />
      {loading && <SkeletonRows count={2} />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && (
        <div className="stat-grid">
          <StatCard label="Users" value={data.totalUsers} icon={Users} tone="violet" />
          <StatCard label="Listings" value={data.totalListings} icon={PackageSearch} tone="mint" hint={`${data.activeListings} active`} />
          <StatCard label="Orders" value={data.totalOrders} icon={ClipboardList} tone="blue" />
          <StatCard label="Open reports" value={data.openReports} icon={Flag} tone="coral" hint="Need review" />
          <StatCard label="Delivered value" value={formatPrice(data.deliveredValue)} icon={IndianRupee} tone="amber" />
        </div>
      )}
      <div className="quick-links">
        <Link to="/admin/reports" className="card quick"><Flag size={22} /> Review suspicious reports</Link>
        <Link to="/admin/moderation" className="card quick"><PackageSearch size={22} /> Flagged listings</Link>
        <Link to="/admin/users" className="card quick"><Users size={22} /> Manage users</Link>
      </div>
    </>
  );
}
