import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link } from 'react-router-dom';
import PageHeader from '../../components/common/PageHeader';
import { authService } from '../../services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { formatDate, getErrorMessage } from '../../utils/format';

export default function Profile() {
  const { user, setUser } = useAuth();
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const { register, handleSubmit, formState: { errors, isDirty } } = useForm({
    defaultValues: { fullName: user.fullName, phone: user.phone || '', city: user.city || '' },
  });

  const submit = async (values) => {
    setBusy(true);
    try {
      const updated = await authService.updateProfile(values);
      setUser(updated);
      toast.success('Profile updated.');
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const initials = user.fullName.split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase();

  return (
    <>
      <PageHeader title="My profile" subtitle="This is how other people see you on ReVibe." />
      <div className="card profile-head">
        <span className="avatar xl">{initials}</span>
        <div>
          <h2 className="h-sm">{user.fullName}</h2>
          <p className="muted">{user.email} &middot; Member since {formatDate(user.createdAt)}</p>
          <Link to={`/sellers/${user.id}`}>View my public seller page</Link>
        </div>
      </div>

      <form className="card stack" onSubmit={handleSubmit(submit)} noValidate>
        <h3>Edit details</h3>
        <div className="field">
          <label htmlFor="p-name">Full name</label>
          <input id="p-name" type="text" {...register('fullName', {
            required: 'Full name is required',
            minLength: { value: 2, message: 'Full name must be at least 2 characters' },
            maxLength: { value: 100, message: 'Full name is too long' },
          })} />
          {errors.fullName && <span className="field-error">{errors.fullName.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="p-email">Email</label>
          <input id="p-email" type="email" value={user.email} disabled readOnly />
          <span className="faint">Email cannot be changed.</span>
        </div>
        <div className="grid-2">
          <div className="field">
            <label htmlFor="p-phone">Phone</label>
            <input id="p-phone" type="tel"
              {...register('phone', { pattern: { value: /^$|^[0-9+\- ]{7,20}$/, message: 'Enter a valid phone number' } })} />
            {errors.phone && <span className="field-error">{errors.phone.message}</span>}
          </div>
          <div className="field">
            <label htmlFor="p-city">City</label>
            <input id="p-city" type="text" {...register('city', { maxLength: { value: 100, message: 'City is too long' } })} />
            {errors.city && <span className="field-error">{errors.city.message}</span>}
          </div>
        </div>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy || !isDirty}>{busy ? 'Saving...' : 'Save changes'}</button>
        </div>
      </form>
    </>
  );
}
