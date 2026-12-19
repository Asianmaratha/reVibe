import { Heart } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import ProductGrid from '../../components/product/ProductGrid';
import { SkeletonGrid } from '../../components/common/SkeletonLoader';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { wishlistService } from '../../services';
import { useWishlist } from '../../context/WishlistContext';

export default function Wishlist() {
  const { ids } = useWishlist();
  const { data, loading, error, reload } = useFetch(() => wishlistService.list());
  // the heart on a card removes the item from the shared set, so hiding unsaved items makes the page update instantly
  const items = (data || []).filter((l) => ids.has(l.id));

  return (
    <>
      <PageHeader title="My wishlist" subtitle="Products you saved for later." />
      {loading && <SkeletonGrid count={4} />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {!loading && !error && items.length === 0 && (
        <EmptyState icon={Heart} title="Your wishlist is empty" message="Tap the heart on any product to save it here."
          actionLabel="Explore products" actionTo="/explore" />
      )}
      {items.length > 0 && <ProductGrid listings={items} />}
    </>
  );
}
