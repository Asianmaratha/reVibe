import { useState } from 'react';
import { Search } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import Pagination from '../../components/common/Pagination';
import ConfirmationModal from '../../components/common/ConfirmationModal';
import { SkeletonRows } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import useDebounce from '../../hooks/useDebounce';
import { adminService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { formatDate, getErrorMessage } from '../../utils/format';

export default function AdminUsers() {
  const toast = useToast();
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);
  const [target, setTarget] = useState(null);
  const [busy, setBusy] = useState(false);
  const dq = useDebounce(q);
  const { data, loading, error, reload } = useFetch(() => adminService.users({ q: dq, page, size: 10 }), [dq, page]);

  const toggle = async () => {
    setBusy(true);
    try {
      await adminService.setUserEnabled(target.id, !target.enabled);
      toast.success(target.enabled ? 'User disabled.' : 'User enabled.');
      reload();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
      setTarget(null);
    }
  };

  return (
    <>
      <PageHeader title="User management" subtitle="Search users and disable accounts that break the rules." />
      <label className="search-inline">
        <Search size={18} />
        <input type="search" placeholder="Search by name or email" value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
      </label>

      {loading && !data && <SkeletonRows />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && <EmptyState title="No users found" message="Try a different search." />}
      {data && data.content.length > 0 && (
        <div className="card table-card">
          <div className="table-scroll">
            <table className="table">
              <thead><tr><th>Name</th><th>Email</th><th>City</th><th>Role</th><th>Joined</th><th>Status</th><th /></tr></thead>
              <tbody>
                {data.content.map((u) => (
                  <tr key={u.id}>
                    <td><b>{u.fullName}</b></td>
                    <td>{u.email}</td>
                    <td>{u.city || '-'}</td>
                    <td><span className={`badge ${u.role === 'ADMIN' ? 'badge-violet' : 'badge-gray'}`}>{u.role}</span></td>
                    <td>{formatDate(u.createdAt)}</td>
                    <td><span className={`badge ${u.enabled ? 'badge-green' : 'badge-red'}`}>{u.enabled ? 'Active' : 'Disabled'}</span></td>
                    <td className="right">
                      {u.role !== 'ADMIN' && (
                        <button className={`btn btn-sm ${u.enabled ? 'btn-outline-danger' : 'btn-outline'}`} onClick={() => setTarget(u)}>
                          {u.enabled ? 'Disable' : 'Enable'}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}

      {target && (
        <ConfirmationModal title={target.enabled ? 'Disable this user?' : 'Enable this user?'} danger={target.enabled} busy={busy}
          confirmLabel={target.enabled ? 'Disable user' : 'Enable user'}
          message={target.enabled ? `${target.fullName} will not be able to log in until you enable the account again.` : `${target.fullName} will be able to log in again.`}
          onConfirm={toggle} onCancel={() => setTarget(null)} />
      )}
    </>
  );
}
