import { useCallback, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { SlidersHorizontal, SearchX } from 'lucide-react';
import FilterSidebar from '../../components/product/FilterSidebar';
import SearchBar from '../../components/product/SearchBar';
import ProductGrid from '../../components/product/ProductGrid';
import Pagination from '../../components/common/Pagination';
import { SkeletonGrid } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { listingService } from '../../services';
import { SORT_OPTIONS } from '../../utils/constants';

const PAGE_SIZE = 12;

/** The URL (?q=...&category=...) is the single source of truth, so results can be bookmarked and shared. */
export default function Explore() {
  const [params, setParams] = useSearchParams();
  const [showFilters, setShowFilters] = useState(false);

  const filters = useMemo(() => ({
    q: params.get('q') || '',
    category: params.get('category') || '',
    minPrice: params.get('minPrice') || '',
    maxPrice: params.get('maxPrice') || '',
    condition: params.get('condition') || '',
    location: params.get('location') || '',
    sort: params.get('sort') || 'newest',
    page: Number(params.get('page') || 0),
  }), [params]);

  const categories = useFetch(() => listingService.categories());
  const results = useFetch(() => listingService.search({ ...filters, size: PAGE_SIZE }), [params.toString()]);

  const update = useCallback((partial) => {
    setParams((prev) => {
      const next = new URLSearchParams(prev);
      Object.entries(partial).forEach(([k, v]) => {
        if (v === '' || v === null || v === undefined) next.delete(k); else next.set(k, v);
      });
      if (!('page' in partial)) next.delete('page');
      return next;
    }, { replace: true });
  }, [setParams]);

  const reset = () => setParams({}, { replace: true });
  const activeCategory = categories.data?.find((c) => c.slug === filters.category);
  const page = results.data;

  return (
    <div className="container section-tight">
      <div className="page-head">
        <h1 className="h-lg">{filters.q ? `Results for "${filters.q}"` : activeCategory ? activeCategory.name : 'Explore products'}</h1>
        <p className="muted">Pre-owned finds, checked and rated by the community.</p>
      </div>

      <SearchBar key={`${filters.q}|${filters.category}`} categories={categories.data || []} initialQuery={filters.q}
        initialCategory={filters.category} onSearch={({ q, category }) => update({ q, category })} compact />

      <div className="explore-layout">
        <button className="btn btn-outline filter-toggle" onClick={() => setShowFilters((s) => !s)}>
          <SlidersHorizontal size={16} /> {showFilters ? 'Hide filters' : 'Show filters'}
        </button>
        <div className={`filters-wrap ${showFilters ? 'open' : ''}`}>
          <FilterSidebar filters={filters} categories={categories.data || []} onChange={update} onReset={reset} />
        </div>

        <section className="results">
          <div className="results-bar">
            <span className="muted">
              {results.loading && !page ? 'Searching...' : `${page?.totalElements ?? 0} item${page?.totalElements === 1 ? '' : 's'} found`}
            </span>
            <label className="sort-select">
              <span className="visually-hidden">Sort by</span>
              <select value={filters.sort} onChange={(e) => update({ sort: e.target.value })}>
                {SORT_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
              </select>
            </label>
          </div>

          {results.loading && <SkeletonGrid count={6} />}
          {!results.loading && results.error && <ErrorState message={results.error} onRetry={results.reload} />}
          {!results.loading && !results.error && page && page.content.length === 0 && (
            <EmptyState icon={SearchX} title="No products match your search"
              message="Try removing a filter or searching with different words." actionLabel="Clear all filters" onAction={reset} />
          )}
          {!results.loading && page && page.content.length > 0 && (
            <>
              <ProductGrid listings={page.content} />
              <Pagination page={page.page} totalPages={page.totalPages} onChange={(p) => { update({ page: p }); window.scrollTo({ top: 0, behavior: 'smooth' }); }} />
            </>
          )}
        </section>
      </div>
    </div>
  );
}
