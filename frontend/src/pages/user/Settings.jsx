import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';
import { LogOut } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import { authService } from '../../services';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { getErrorMessage } from '../../utils/format';

export default function Settings() {
  const { logout } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const { register, handleSubmit, reset, watch, formState: { errors } } = useForm({
    defaultValues: { currentPassword: '', newPassword: '', confirmPassword: '' },
  });

  const submit = async ({ currentPassword, newPassword }) => {
    setBusy(true);
    try {
      const res = await authService.changePassword({ currentPassword, newPassword });
      toast.success(res.message);
      reset();
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleLogout = async () => {
    await logout();
    toast.success('You have been logged out.');
    navigate('/');
  };

  return (
    <>
      <PageHeader title="Account settings" subtitle="Keep your account secure." />

      <form className="card stack" onSubmit={handleSubmit(submit)} noValidate>
        <h3>Change password</h3>
        <div className="field">
          <label htmlFor="s-current">Current password</label>
          <input id="s-current" type="password" autoComplete="current-password"
            {...register('currentPassword', { required: 'Current password is required' })} />
          {errors.currentPassword && <span className="field-error">{errors.currentPassword.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="s-new">New password</label>
          <input id="s-new" type="password" autoComplete="new-password" {...register('newPassword', {
            required: 'New password is required',
            pattern: { value: /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/, message: 'Use 8 or more characters with a letter and a number' },
          })} />
          {errors.newPassword && <span className="field-error">{errors.newPassword.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="s-confirm">Confirm new password</label>
          <input id="s-confirm" type="password" autoComplete="new-password" {...register('confirmPassword', {
            required: 'Please confirm the new password',
            validate: (v) => v === watch('newPassword') || 'Passwords do not match',
          })} />
          {errors.confirmPassword && <span className="field-error">{errors.confirmPassword.message}</span>}
        </div>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Updating...' : 'Update password'}</button>
        </div>
      </form>

      <section className="card spread">
        <div>
          <h3>Log out</h3>
          <p className="muted" style={{ margin: 0 }}>Sign out of ReVibe on this device.</p>
        </div>
        <button className="btn btn-outline" onClick={handleLogout}><LogOut size={16} /> Log out</button>
      </section>
    </>
  );
}
