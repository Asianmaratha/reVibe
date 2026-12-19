import { Link } from 'react-router-dom';
import { ArrowUpRight } from 'lucide-react';
import { categoryIcon, categoryTheme } from './categoryTheme';

export default function CategoryCard({ category, large = false }) {
  const Icon = categoryIcon(category.icon);
  const theme = categoryTheme(category.slug);
  return (
    <Link to={`/explore?category=${category.slug}`} className={`category-card ${large ? 'large' : ''}`}
      style={{ '--cat-bg': theme.bg, '--cat-fg': theme.fg }}>
      <span className="category-icon"><Icon size={large ? 30 : 26} /></span>
      <span className="category-name">{category.name}</span>
      <span className="category-count">
        {category.listingCount} {category.listingCount === 1 ? 'item' : 'items'}
      </span>
      {large && category.description && <span className="category-desc">{category.description}</span>}
      <ArrowUpRight className="category-arrow" size={18} />
    </Link>
  );
}
