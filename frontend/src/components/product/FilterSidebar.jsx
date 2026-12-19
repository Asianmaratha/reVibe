import { useEffect, useState } from 'react';
import { RotateCcw } from 'lucide-react';
import useDebounce from '../../hooks/useDebounce';
import { CONDITIONS } from '../../utils/constants';

/**
 * Filters for the Explore page. The URL is the single source of truth, so this component receives the current
 * filters and calls onChange(partial). Price and location are debounced to avoid one request per keystroke.
 */
export default function FilterSidebar({ filters, categories, onChange, onReset }) {
  const [minPrice, setMinPrice] = useState(filters.minPrice);
  const [maxPrice, setMaxPrice] = useState(filters.maxPrice);
  const [location, setLocation] = useState(filters.location);
  const dMin = useDebounce(minPrice);
  const dMax = useDebounce(maxPrice);
  const dLoc = useDebounce(location);

  // keep inputs in sync when the URL changes from outside (reset button, back button)
  useEffect(() => { setMinPrice(filters.minPrice); }, [filters.minPrice]);
  useEffect(() => { setMaxPrice(filters.maxPrice); }, [filters.maxPrice]);
  useEffect(() => { setLocation(filters.location); }, [filters.location]);

  useEffect(() => { if (dMin !== filters.minPrice) onChange({ minPrice: dMin }); /* eslint-disable-next-line */ }, [dMin]);
  useEffect(() => { if (dMax !== filters.maxPrice) onChange({ maxPrice: dMax }); /* eslint-disable-next-line */ }, [dMax]);
  useEffect(() => { if (dLoc !== filters.location) onChange({ location: dLoc }); /* eslint-disable-next-line */ }, [dLoc]);

  return (
    <aside className="filters" aria-label="Filters">
      <div className="spread">
        <h3>Filters</h3>
        <button className="link-btn row" onClick={onReset}><RotateCcw size={14} /> Reset</button>
      </div>

      <div className="filter-group">
        <label className="filter-label" htmlFor="f-category">Category</label>
        <select id="f-category" value={filters.category} onChange={(e) => onChange({ category: e.target.value })}>
          <option value="">All categories</option>
          {categories.map((c) => <option key={c.id} value={c.slug}>{c.name}</option>)}
        </select>
      </div>

      <div className="filter-group">
        <span className="filter-label">Price (INR)</span>
        <div className="price-inputs">
          <input type="number" min="0" placeholder="Min" value={minPrice} onChange={(e) => setMinPrice(e.target.value)}
            aria-label="Minimum price" />
          <span>to</span>
          <input type="number" min="0" placeholder="Max" value={maxPrice} onChange={(e) => setMaxPrice(e.target.value)}
            aria-label="Maximum price" />
        </div>
      </div>

      <div className="filter-group">
        <span className="filter-label">Condition</span>
        <div className="chip-row">
          <button className={`chip ${filters.condition === '' ? 'active' : ''}`} onClick={() => onChange({ condition: '' })}>Any</button>
          {CONDITIONS.map((c) => (
            <button key={c.value} className={`chip ${filters.condition === c.value ? 'active' : ''}`}
              onClick={() => onChange({ condition: c.value })}>
              {c.label}
            </button>
          ))}
        </div>
      </div>

      <div className="filter-group">
        <label className="filter-label" htmlFor="f-location">Location</label>
        <input id="f-location" type="text" placeholder="e.g. Mumbai" value={location} onChange={(e) => setLocation(e.target.value)} />
      </div>
    </aside>
  );
}
