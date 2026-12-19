import CategoryCard from '../../components/category/CategoryCard';
import { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { listingService } from '../../services';

export default function Categories() {
  const { data, loading, error, reload } = useFetch(() => listingService.categories());
  return (
    <div className="container section-tight">
      <div className="page-head center">
        <span className="eyebrow">Browse</span>
        <h1 className="h-lg">All categories</h1>
        <p className="muted">Pick a category to see what is available right now.</p>
      </div>
      {error && <ErrorState message={error} onRetry={reload} />}
      {loading && <div className="category-grid large">{Array.from({ length: 10 }, (_, i) => <div key={i} className="skeleton skeleton-cat" />)}</div>}
      {data && <div className="category-grid large">{data.map((c) => <CategoryCard key={c.id} category={c} large />)}</div>}
    </div>
  );
}
