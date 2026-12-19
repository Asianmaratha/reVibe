import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, UserPlus } from 'lucide-react';
import AuthShell from './AuthShell';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { getErrorMessage } from '../../utils/format';
import { savePendingVerification } from '../../utils/pendingVerification';

// optional +91 / 91 / 0, then 10 digits that start with 6 to 9 (same rule as the server)
const PHONE_PATTERN = /^(\+91[- ]?|91[- ]?|0)?[6-9]\d{9}$/;

export default function Register() {
  const { register: signUp, isAuthenticated } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState(false);
  const { register, handleSubmit, watch, formState: { errors } } = useForm({
    defaultValues: { fullName: '', email: '', password: '', confirmPassword: '', phone: '', city: '' },
  });

  const from = location.state?.from;
  if (isAuthenticated && !busy) return <Navigate to={from || '/dashboard'} replace />;

  const submit = async ({ confirmPassword, ...values }) => {
    setBusy(true);
    try {
      const result = await signUp({ ...values, phone: values.phone.replace(/\s+/g, '') || undefined });
      const pending = { email: result.email, maskedEmail: result.maskedEmail, maskedPhone: result.maskedPhone, justSent: true };
      savePendingVerification(pending);
      toast.success('We sent a verification code to your email.');
      navigate('/verify', { replace: true, state: { ...pending, from } });
    } catch (err) {
      toast.error(getErrorMessage(err));
      setBusy(false);
    }
  };

  return (
    <AuthShell title="Create your account" subtitle="Join ReVibe to start buying and selling in minutes.">
      <form onSubmit={handleSubmit(submit)} className="stack" noValidate>
        <div className="field">
          <label htmlFor="r-name">Full name</label>
          <input id="r-name" type="text" autoComplete="name" {...register('fullName', {
            required: 'Full name is required',
            minLength: { value: 2, message: 'Full name must be at least 2 characters' },
            maxLength: { value: 100, message: 'Full name is too long' },
          })} />
          {errors.fullName && <span className="field-error">{errors.fullName.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="r-email">Email</label>
          <input id="r-email" type="email" autoComplete="email" {...register('email', {
            required: 'Email is required',
            pattern: { value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/, message: 'Enter a valid email address' },
          })} />
          {errors.email && <span className="field-error">{errors.email.message}</span>}
          {!errors.email && <span className="faint">Use a real email address. We will send a verification code to it.</span>}
        </div>
        <div className="grid-2">
          <div className="field">
            <label htmlFor="r-phone">Mobile number (optional)</label>
            <input id="r-phone" type="tel" inputMode="numeric" autoComplete="tel" placeholder="10-digit mobile number"
              {...register('phone', {
                validate: (v) => !v.trim() || PHONE_PATTERN.test(v.trim()) || 'Enter a valid 10-digit Indian mobile number',
              })} />
            {errors.phone
              ? <span className="field-error">{errors.phone.message}</span>
              : <span className="faint">Optional. Shown to buyers and sellers when needed.</span>}
          </div>
          <div className="field">
            <label htmlFor="r-city">City (optional)</label>
            <input id="r-city" type="text" autoComplete="address-level2" {...register('city', { maxLength: { value: 100, message: 'City is too long' } })} />
          </div>
        </div>
        <div className="field">
          <label htmlFor="r-password">Password</label>
          <div className="input-wrap">
            <input id="r-password" type={showPassword ? 'text' : 'password'} autoComplete="new-password" {...register('password', {
              required: 'Password is required',
              pattern: { value: /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/, message: 'Use 8 or more characters with a letter and a number' },
            })} />
            <button type="button" className="input-eye" onClick={() => setShowPassword((s) => !s)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}>
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          {errors.password && <span className="field-error">{errors.password.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="r-confirm">Confirm password</label>
          <input id="r-confirm" type={showPassword ? 'text' : 'password'} autoComplete="new-password" {...register('confirmPassword', {
            required: 'Please confirm your password',
            validate: (v) => v === watch('password') || 'Passwords do not match',
          })} />
          {errors.confirmPassword && <span className="field-error">{errors.confirmPassword.message}</span>}
        </div>
        <button className="btn btn-primary btn-lg btn-block" disabled={busy}>
          <UserPlus size={18} /> {busy ? 'Sending codes...' : 'Create account'}
        </button>
      </form>
      <p className="center muted auth-switch">Already have an account? <Link to="/login" state={location.state}>Log in</Link></p>
    </AuthShell>
  );
}
