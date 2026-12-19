import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { wishlistService } from '../services';
import { useAuth } from './AuthContext';
import { useToast } from './ToastContext';
import { getErrorMessage } from '../utils/format';

const WishlistContext = createContext(null);

/** Keeps the set of wishlisted listing ids so every heart icon on the page is correct. */
export function WishlistProvider({ children }) {
  const { user } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [ids, setIds] = useState(new Set());

  useEffect(() => {
    if (!user) { setIds(new Set()); return undefined; }
    let cancelled = false;
    wishlistService.ids().then((list) => !cancelled && setIds(new Set(list))).catch(() => {});
    return () => { cancelled = true; };
  }, [user]);

  const toggle = useCallback(async (listingId) => {
    if (!user) {
      toast.info('Please log in to save items to your wishlist.');
      navigate('/login', { state: { from: location.pathname + location.search } });
      return;
    }
    const has = ids.has(listingId);
    try {
      if (has) {
        await wishlistService.remove(listingId);
        setIds((s) => { const n = new Set(s); n.delete(listingId); return n; });
        toast.info('Removed from wishlist');
      } else {
        await wishlistService.add(listingId);
        setIds((s) => new Set(s).add(listingId));
        toast.success('Saved to your wishlist');
      }
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  }, [user, ids, toast, navigate, location]);

  const value = useMemo(() => ({ ids, has: (id) => ids.has(id), toggle }), [ids, toggle]);
  return <WishlistContext.Provider value={value}>{children}</WishlistContext.Provider>;
}

export function useWishlist() {
  const ctx = useContext(WishlistContext);
  if (!ctx) throw new Error('useWishlist must be used inside WishlistProvider');
  return ctx;
}
