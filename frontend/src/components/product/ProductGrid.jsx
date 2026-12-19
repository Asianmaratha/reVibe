import ProductCard from './ProductCard';

export default function ProductGrid({ listings }) {
  return (
    <div className="product-grid">
      {listings.map((l) => <ProductCard key={l.id} listing={l} />)}
    </div>
  );
}
