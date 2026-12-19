import { useState } from 'react';
import { Modal } from '../common/ConfirmationModal';
import Stars from '../common/Stars';
import { reviewService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { getErrorMessage } from '../../utils/format';

export default function ReviewModal({ order, onClose, onDone }) {
  const toast = useToast();
  const [rating, setRating] = useState(0);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    if (rating < 1) { setError('Please select a rating from 1 to 5 stars.'); return; }
    setBusy(true);
    try {
      await reviewService.create({ orderId: order.id, rating, comment });
      toast.success('Thanks for your review!');
      onDone();
      onClose();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title={`Review ${order.sellerName}`} onClose={onClose}>
      <form onSubmit={submit} className="stack">
        <p className="muted">How was your experience buying <b>{order.listingTitle}</b>?</p>
        <div className="field">
          <span className="filter-label">Your rating</span>
          <Stars value={rating} size={32} onChange={(n) => { setRating(n); setError(''); }} />
          {error && <span className="field-error">{error}</span>}
        </div>
        <div className="field">
          <label htmlFor="rv-comment">Your review (optional)</label>
          <textarea id="rv-comment" rows={4} maxLength={1000} value={comment} onChange={(e) => setComment(e.target.value)}
            placeholder="Was the item as described? How was the seller?" />
        </div>
        <div className="modal-actions">
          <button type="button" className="btn btn-outline" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Submitting...' : 'Submit review'}</button>
        </div>
      </form>
    </Modal>
  );
}
