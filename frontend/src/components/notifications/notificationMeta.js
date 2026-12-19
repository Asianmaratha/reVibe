import { Inbox, PackageCheck, ShieldAlert, ShoppingBag, Sparkles, Star, Truck, Wallet, CheckCircle2, XCircle } from 'lucide-react';

/** Icon + colour for every notification type the server can send. */
const META = {
  WELCOME: { icon: Sparkles, tone: 'primary', toast: 'info' },
  ORDER_PLACED: { icon: ShoppingBag, tone: 'primary', toast: 'success' },
  NEW_ORDER: { icon: Inbox, tone: 'accent', toast: 'success' },
  ORDER_CONFIRMED: { icon: CheckCircle2, tone: 'success', toast: 'success' },
  ORDER_SHIPPED: { icon: Truck, tone: 'primary', toast: 'success' },
  ORDER_DELIVERED: { icon: PackageCheck, tone: 'success', toast: 'success' },
  SALE_COMPLETED: { icon: Wallet, tone: 'success', toast: 'success' },
  ORDER_CANCELLED: { icon: XCircle, tone: 'danger', toast: 'error' },
  NEW_REVIEW: { icon: Star, tone: 'warning', toast: 'info' },
  LISTING_REMOVED: { icon: ShieldAlert, tone: 'danger', toast: 'error' },
};

const FALLBACK = { icon: Inbox, tone: 'primary', toast: 'info' };

export const metaFor = (type) => META[type] || FALLBACK;
export const toastTypeFor = (type) => metaFor(type).toast;
