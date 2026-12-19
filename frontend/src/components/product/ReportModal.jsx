import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Modal } from '../common/ConfirmationModal';
import { listingService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { REPORT_REASONS } from '../../utils/constants';
import { getErrorMessage } from '../../utils/format';

export default function ReportModal({ listingId, onClose }) {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const { register, handleSubmit, formState: { errors } } = useForm({ defaultValues: { reason: '', details: '' } });

  const submit = async (values) => {
    setBusy(true);
    try {
      const res = await listingService.report(listingId, values);
      toast.success(res.message);
      onClose();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title="Report this listing" onClose={onClose}>
      <form onSubmit={handleSubmit(submit)} className="stack" noValidate>
        <div className="field">
          <label htmlFor="r-reason">Why are you reporting it?</label>
          <select id="r-reason" {...register('reason', { required: 'Please select a reason' })}>
            <option value="">Select a reason</option>
            {REPORT_REASONS.map((r) => <option key={r} value={r}>{r}</option>)}
          </select>
          {errors.reason && <span className="field-error">{errors.reason.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="r-details">Details (optional)</label>
          <textarea id="r-details" rows={4} maxLength={1000} placeholder="Tell us what looks wrong"
            {...register('details', { maxLength: { value: 1000, message: 'Details are too long' } })} />
        </div>
        <div className="modal-actions">
          <button type="button" className="btn btn-outline" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn btn-danger" disabled={busy}>{busy ? 'Sending...' : 'Submit report'}</button>
        </div>
      </form>
    </Modal>
  );
}
