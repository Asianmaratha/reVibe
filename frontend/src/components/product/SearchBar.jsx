import { useState } from 'react';
import { Search } from 'lucide-react';

/** Search box with an optional category dropdown. Used in the hero and at the top of Explore. */
export default function SearchBar({ categories = [], initialQuery = '', initialCategory = '', onSearch, compact = false }) {
  const [q, setQ] = useState(initialQuery);
  const [category, setCategory] = useState(initialCategory);

  const submit = (e) => {
    e.preventDefault();
    onSearch({ q: q.trim(), category });
  };

  return (
    <form className={`searchbar ${compact ? 'compact' : ''}`} onSubmit={submit} role="search">
      <Search size={20} className="searchbar-icon" />
      <input type="search" value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search phones, laptops, sofas..."
        aria-label="Search products" />
      {categories.length > 0 && (
        <select value={category} onChange={(e) => setCategory(e.target.value)} aria-label="Category">
          <option value="">All categories</option>
          {categories.map((c) => <option key={c.id} value={c.slug}>{c.name}</option>)}
        </select>
      )}
      <button type="submit" className="btn btn-primary">Search</button>
    </form>
  );
}
