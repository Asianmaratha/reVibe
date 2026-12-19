import { Link } from 'react-router-dom';
import { PackageOpen } from 'lucide-react';

export default function EmptyState({ icon: Icon = PackageOpen, title, message, actionLabel, actionTo, onAction }) {
  return (
    <div className="empty-state">
      <div className="empty-icon"><Icon size={34} /></div>
      <h3>{title}</h3>
      {message && <p className="muted">{message}</p>}
      {actionLabel && actionTo && <Link to={actionTo} className="btn btn-primary">{actionLabel}</Link>}
      {actionLabel && onAction && <button className="btn btn-primary" onClick={onAction}>{actionLabel}</button>}
    </div>
  );
}

export function ErrorState({ message, onRetry }) {
  return (
    <div className="empty-state error">
      <h3>We could not load this</h3>
      <p className="muted">{message}</p>
      {onRetry && <button className="btn btn-outline" onClick={onRetry}>Try again</button>}
    </div>
  );
}
