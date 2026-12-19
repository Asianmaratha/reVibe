import { describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import ProductCard from '../components/product/ProductCard';

const toggle = vi.fn();
const wish = { has: () => false, toggle };
const auth = { user: { id: 99 } };
vi.mock('../context/WishlistContext', () => ({ useWishlist: () => wish }));
vi.mock('../context/AuthContext', () => ({ useAuth: () => auth }));

const listing = {
  id: 7, title: 'Used Guitar', price: 8000, originalPrice: 16000, discountPercent: 50, condition: 'GOOD',
  location: 'Pune', status: 'ACTIVE', primaryImage: 'https://example.com/a.jpg', categoryName: 'Music',
  sellerId: 3, sellerName: 'Ravi', sellerRating: 4.5, sellerReviewCount: 2,
};
const setup = (l = listing) => render(<MemoryRouter><ProductCard listing={l} /></MemoryRouter>);

describe('ProductCard', () => {
  it('shows title, price, discount and location', () => {
    setup();
    expect(screen.getAllByText('Used Guitar').length).toBeGreaterThan(0);
    expect(screen.getByText('50% OFF')).toBeInTheDocument();
    expect(screen.getByText(/8,000/)).toBeInTheDocument();
    expect(screen.getByText(/Pune/)).toBeInTheDocument();
  });

  it('toggles wishlist when the heart is clicked', () => {
    setup();
    fireEvent.click(screen.getByRole('button', { name: 'Add to wishlist' }));
    expect(toggle).toHaveBeenCalledWith(7);
  });

  it('hides the heart on your own listing and marks sold items', () => {
    setup({ ...listing, sellerId: 99, status: 'SOLD' });
    expect(screen.queryByRole('button', { name: /wishlist/i })).not.toBeInTheDocument();
    expect(screen.getByText('Sold')).toBeInTheDocument();
  });
});
