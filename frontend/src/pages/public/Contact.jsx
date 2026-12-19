import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Clock, Mail, MessageSquare } from 'lucide-react';
import { contactService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { getErrorMessage } from '../../utils/format';

export default function Contact() {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const { register, handleSubmit, reset, formState: { errors } } = useForm({ defaultValues: { name: '', email: '', message: '' } });

  const submit = async (values) => {
    setBusy(true);
    try {
      const res = await contactService.send(values);
      toast.success(res.message);
      reset();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="container section-tight">
      <div className="page-head center">
        <span className="eyebrow">Contact us</span>
        <h1 className="h-lg">We would love to hear from you</h1>
        <p className="muted">Questions, feedback or a problem with an order? Send us a message.</p>
      </div>

      <div className="contact-grid">
        <div className="card contact-info">
          <h3>Get in touch</h3>
          <p className="row"><Mail size={18} /> support@revibe.example</p>
          <p className="row"><Clock size={18} /> We reply within 1 to 2 working days</p>
          <p className="row"><MessageSquare size={18} /> For urgent safety issues, use &ldquo;Report this listing&rdquo; on the product page.</p>
        </div>

        <form className="card stack" onSubmit={handleSubmit(submit)} noValidate>
          <div className="field">
            <label htmlFor="c-name">Your name</label>
            <input id="c-name" type="text" {...register('name', { required: 'Name is required', maxLength: { value: 100, message: 'Name is too long' } })} />
            {errors.name && <span className="field-error">{errors.name.message}</span>}
          </div>
          <div className="field">
            <label htmlFor="c-email">Email</label>
            <input id="c-email" type="email" {...register('email', {
              required: 'Email is required',
              pattern: { value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/, message: 'Enter a valid email address' },
            })} />
            {errors.email && <span className="field-error">{errors.email.message}</span>}
          </div>
          <div className="field">
            <label htmlFor="c-message">Message</label>
            <textarea id="c-message" rows={6} {...register('message', {
              required: 'Message is required',
              minLength: { value: 10, message: 'Message must be at least 10 characters' },
              maxLength: { value: 2000, message: 'Message is too long' },
            })} />
            {errors.message && <span className="field-error">{errors.message.message}</span>}
          </div>
          <button className="btn btn-primary btn-lg" disabled={busy}>{busy ? 'Sending...' : 'Send message'}</button>
        </form>
      </div>
    </div>
  );
}
