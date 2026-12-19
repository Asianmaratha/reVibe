import { Star } from 'lucide-react';

/** Read-only star display. With `onChange` it becomes a clickable rating picker. */
export default function Stars({ value = 0, size = 16, onChange }) {
  return (
    <span className="stars" role={onChange ? 'radiogroup' : 'img'} aria-label={`${value} out of 5 stars`}>
      {[1, 2, 3, 4, 5].map((n) => {
        const filled = n <= Math.round(value);
        const icon = <Star size={size} className={filled ? 'star filled' : 'star'} fill={filled ? 'currentColor' : 'none'} />;
        return onChange ? (
          <button type="button" key={n} className="star-btn" onClick={() => onChange(n)} aria-label={`${n} star${n > 1 ? 's' : ''}`}
            role="radio" aria-checked={n === value}>
            {icon}
          </button>
        ) : <span key={n}>{icon}</span>;
      })}
    </span>
  );
}

export function RatingLine({ rating, count, size = 14 }) {
  if (!count) return <span className="faint">No reviews yet</span>;
  return (
    <span className="rating-line">
      <Stars value={rating} size={size} />
      <b>{rating.toFixed(1)}</b>
      <span className="faint">({count})</span>
    </span>
  );
}
