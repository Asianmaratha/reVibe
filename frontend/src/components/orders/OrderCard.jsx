import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, MapPin, Phone, Star } from 'lucide-react';
import SafeImage from '../common/SafeImage';
import StatusBadge from '../common/StatusBadge';
import ConfirmationModal from '../common/ConfirmationModal';
import ReviewModal from './ReviewModal';
import { orderService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { NEXT_ORDER_STATUS } from '../../utils/constants';
import { formatDate, formatPrice, getErrorMessage, humanize } from '../../utils/format';

const STEPS = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED'];
const ACTION_LABEL = { CONFIRMED: 'Confirm order', SHIPPED: 'Mark as shipped', DELIVERED: 'Mark as delivered', CANCELLED: 'Cancel order' };

function Tracker({ status }) {
  if (status === 'CANCELLED') return <div className="tracker cancelled">This order was cancelled</div>;
  const current = STEPS.indexOf(status);
  return (
    <ol className="tracker" aria-label="Order progress">
      {STEPS.map((s, i) => (
        <li key={s} className={i <= current ? 'done' : ''}>
          <span className="dot">{i < current || status === 'DELIVERED' ? <Check size={12} /> : i + 1}</span>
          <span className="tracker-label">{humanize(s)}</span>
        </li>
      ))}
    </ol>
  );
}

/**
 * One order. `mode` decides who is looking at it:
 *  buyer  - can cancel early and write a review after delivery
 *  seller - moves the order forward (confirm, ship, deliver) and sees the buyer's delivery details
 *  admin  - read only
 */
export default function OrderCard({ order, mode, onChanged }) {
  const toast = useToast();
  const [confirm, setConfirm] = useState(null);
  const [busy, setBusy] = useState(false);
  const [reviewing, setReviewing] = useState(false);

  let actions = [];
  if (mode === 'seller') actions = NEXT_ORDER_STATUS[order.status];
  if (mode === 'buyer' && (order.status === 'PENDING' || order.status === 'CONFIRMED')) actions = ['CANCELLED'];

  const apply = async (status) => {
    setBusy(true);
    try {
      await orderService.setStatus(order.id, status);
      toast.success(`Order ${humanize(status).toLowerCase()}.`);
      setConfirm(null);
      onChanged?.();
    } catch (err) {
      toast.error(getErrorMessage(err));
      setConfirm(null);
      onChanged?.();
    } finally {
      setBusy(false);
    }
  };

  return (
    <article className="card order-card">
      <div className="order-top">
        <Link to={`/listings/${order.listingId}`} className="order-thumb"><SafeImage src={order.listingImage} alt={order.listingTitle} /></Link>
        <div className="order-main">
          <div className="spread">
            <Link to={`/listings/${order.listingId}`} className="order-title">{order.listingTitle}</Link>
            <StatusBadge status={order.status} />
          </div>
          <div className="price">{formatPrice(order.price)} <span className="faint">&middot; {order.paymentMethod}</span></div>
          <div className="faint">
            Order #{order.id} &middot; {formatDate(order.createdAt)} &middot;{' '}
            {mode === 'buyer' ? <>Seller: <Link to={`/sellers/${order.sellerId}`}>{order.sellerName}</Link></> : `Buyer: ${order.buyerName}`}
            {mode === 'admin' && <> &middot; Seller: {order.sellerName}</>}
          </div>
        </div>
      </div>

      <Tracker status={order.status} />

      {mode !== 'admin' && (
        <div className="order-details">
          <span className="row"><MapPin size={15} /> {order.deliveryAddress}</span>
          <span className="row"><Phone size={15} /> {order.buyerPhone}</span>
          {order.note && <span className="faint">Note: {order.note}</span>}
        </div>
      )}

      {(actions.length > 0 || (mode === 'buyer' && (order.canReview || order.reviewed))) && (
        <div className="order-actions">
          {actions.map((s) => (
            <button key={s} className={`btn btn-sm ${s === 'CANCELLED' ? 'btn-outline-danger' : 'btn-primary'}`}
              onClick={() => (s === 'CANCELLED' ? setConfirm(s) : apply(s))} disabled={busy}>
              {ACTION_LABEL[s]}
            </button>
          ))}
          {mode === 'buyer' && order.canReview && (
            <button className="btn btn-secondary btn-sm" onClick={() => setReviewing(true)}><Star size={14} /> Write a review</button>
          )}
          {mode === 'buyer' && order.reviewed && <span className="badge badge-green">Reviewed</span>}
        </div>
      )}

      {confirm && (
        <ConfirmationModal title="Cancel this order?" danger busy={busy} confirmLabel="Yes, cancel order"
          message="The product will become available again for other buyers. This cannot be undone."
          onConfirm={() => apply('CANCELLED')} onCancel={() => setConfirm(null)} />
      )}
      {reviewing && <ReviewModal order={order} onClose={() => setReviewing(false)} onDone={() => onChanged?.()} />}
    </article>
  );
}
