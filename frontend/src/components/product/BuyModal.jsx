import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';
import { Banknote } from 'lucide-react';
import { Modal } from '../common/ConfirmationModal';
import { orderService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { useAuth } from '../../context/AuthContext';
import { formatPrice, getErrorMessage } from '../../utils/format';

export default function BuyModal({ listing, onClose, onUnavailable }) {
  const toast = useToast();
  const navigate = useNavigate();
  const { user } = useAuth();
  const [busy, setBusy] = useState(false);
  const { register, handleSubmit, formState: { errors } } = useForm({
    defaultValues: { deliveryAddress: '', buyerPhone: user?.phone || '', note: '' },
  });

  const submit = async (values) => {
    setBusy(true);
    try {
      await orderService.create({ ...values, listingId: listing.id });
      toast.success('Order placed! The seller will confirm it shortly.');
      onClose();
      navigate('/orders/purchases');
    } catch (err) {
      toast.error(getErrorMessage(err));
      if (err?.response?.status === 409) { onClose(); onUnavailable?.(); }
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title="Confirm your order" onClose={onClose} width={520}>
      <form onSubmit={handleSubmit(submit)} className="stack" noValidate>
        <div className="order-summary">
          <span>{listing.title}</span>
          <strong>{formatPrice(listing.price)}</strong>
        </div>
        <div className="info-box">
          <Banknote size={18} />
          <span><b>Cash on Delivery / offline payment.</b> No money is charged online. You pay the seller directly when you receive the item.</span>
        </div>
        <div className="field">
          <label htmlFor="b-address">Delivery address</label>
          <textarea id="b-address" rows={3} placeholder="House no, street, city, PIN code"
            {...register('deliveryAddress', {
              required: 'Delivery address is required',
              minLength: { value: 10, message: 'Please enter a complete address (at least 10 characters)' },
              maxLength: { value: 500, message: 'Address is too long' },
            })} />
          {errors.deliveryAddress && <span className="field-error">{errors.deliveryAddress.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="b-phone">Phone number</label>
          <input id="b-phone" type="tel" placeholder="9876543210"
            {...register('buyerPhone', {
              required: 'Phone number is required',
              pattern: { value: /^[0-9+\- ]{7,20}$/, message: 'Enter a valid phone number' },
            })} />
          {errors.buyerPhone && <span className="field-error">{errors.buyerPhone.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="b-note">Note for the seller (optional)</label>
          <input id="b-note" type="text" maxLength={500} placeholder="Preferred delivery time, etc." {...register('note')} />
        </div>
        <div className="modal-actions">
          <button type="button" className="btn btn-outline" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Placing order...' : 'Place order'}</button>
        </div>
      </form>
    </Modal>
  );
}
