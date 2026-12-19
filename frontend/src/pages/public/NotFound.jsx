import { Compass } from 'lucide-react';
import EmptyState from '../../components/common/EmptyState';

export default function NotFound() {
  return (
    <div className="container section">
      <EmptyState icon={Compass} title="Page not found" message="The page you are looking for does not exist or has moved."
        actionLabel="Back to home" actionTo="/" />
    </div>
  );
}
