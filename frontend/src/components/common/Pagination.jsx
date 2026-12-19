import { ChevronLeft, ChevronRight } from 'lucide-react';

/** `page` is 0-based (same as the backend). */
export default function Pagination({ page, totalPages, onChange }) {
  if (!totalPages || totalPages <= 1) return null;

  const pages = [];
  const start = Math.max(0, Math.min(page - 2, totalPages - 5));
  const end = Math.min(totalPages, start + 5);
  for (let i = start; i < end; i += 1) pages.push(i);

  return (
    <nav className="pagination" aria-label="Pagination">
      <button className="page-btn" disabled={page === 0} onClick={() => onChange(page - 1)} aria-label="Previous page">
        <ChevronLeft size={18} />
      </button>
      {start > 0 && (<><button className="page-btn" onClick={() => onChange(0)}>1</button><span className="page-gap">…</span></>)}
      {pages.map((p) => (
        <button key={p} className={`page-btn ${p === page ? 'active' : ''}`} onClick={() => onChange(p)}
          aria-current={p === page ? 'page' : undefined}>
          {p + 1}
        </button>
      ))}
      {end < totalPages && (
        <><span className="page-gap">…</span><button className="page-btn" onClick={() => onChange(totalPages - 1)}>{totalPages}</button></>
      )}
      <button className="page-btn" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)} aria-label="Next page">
        <ChevronRight size={18} />
      </button>
    </nav>
  );
}
