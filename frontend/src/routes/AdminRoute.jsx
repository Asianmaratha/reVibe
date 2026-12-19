import { Link, Navigate, Outlet, useLocation } from 'react-router-dom';
import { ShieldOff } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import LoadingSpinner from '../components/common/LoadingSpinner';
import EmptyState from '../components/common/EmptyState';

/** Only users with role ADMIN may open the admin panel. (The API enforces this again on the server.) */
export default function AdminRoute({ children }) {
  const { isAuthenticated, isAdmin, loading } = useAuth();
  const location = useLocation();

  if (loading) return <LoadingSpinner fullPage />;
  if (!isAuthenticated) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (!isAdmin) {
    return (
      <div className="container section">
        <EmptyState icon={ShieldOff} title="Admins only"
          message="You do not have permission to view this page." actionLabel="Go to home" actionTo="/" />
        <p className="center"><Link to="/dashboard">Back to my dashboard</Link></p>
      </div>
    );
  }
  return children ?? <Outlet />;
}
