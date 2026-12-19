import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, LogIn } from 'lucide-react';
import AuthShell from './AuthShell';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { getErrorMessage } from '../../utils/format';
import { savePendingVerification } from '../../utils/pendingVerification';

// Demo accounts are created by the dev data seeder. They are only advertised in development builds.
const DEMO = [
  { label: 'Demo user', email: 'demo@revibe.com', password: 'Demo@1234' },
  { label: 'Admin', email: 'admin@revibe.com', password: 'Admin@123' },
];

export default function Login() {
  const { login, isAuthenticated } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [showPassword, setShowPassword] = useState(false);
  const [busy, setBusy] = useState(false);
  const { register, handleSubmit, setValue, formState: { errors } } = useForm({ defaultValues: { email: '', password: '' } });

  const from = location.state?.from;
  if (isAuthenticated && !busy) return <Navigate to={from || '/dashboard'} replace />;

  const submit = async (values) => {
    setBusy(true);
    try {
      const user = await login(values);
      toast.success(`Welcome back, ${user.fullName.split(' ')[0]}!`);
      navigate(from || (user.role === 'ADMIN' ? '/admin' : '/dashboard'), { replace: true });
    } catch (err) {
      if (err.response?.status === 403 && err.response?.data?.error === 'Verification Required') {
        const pending = { email: values.email.trim().toLowerCase() };
        savePendingVerification(pending);
        toast.info('Please verify your email and mobile number first.');
        navigate('/verify', { replace: true, state: { ...pending, from } });
        return;
      }
      toast.error(getErrorMessage(err));
      setBusy(false);
    }
  };

  return (
    <AuthShell title="Welcome back" subtitle="Log in to buy, sell and manage your listings.">
      <form onSubmit={handleSubmit(submit)} className="stack" noValidate>
        <div className="field">
          <label htmlFor="l-email">Email</label>
          <input id="l-email" type="email" autoComplete="email" placeholder="you@example.com" {...register('email', {
            required: 'Email is required',
            pattern: { value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/, message: 'Enter a valid email address' },
          })} />
          {errors.email && <span className="field-error">{errors.email.message}</span>}
        </div>
        <div className="field">
          <label htmlFor="l-password">Password</label>
          <div className="input-wrap">
            <input id="l-password" type={showPassword ? 'text' : 'password'} autoComplete="current-password"
              placeholder="Your password" {...register('password', { required: 'Password is required' })} />
            <button type="button" className="input-eye" onClick={() => setShowPassword((s) => !s)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}>
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          {errors.password && <span className="field-error">{errors.password.message}</span>}
        </div>
        <button className="btn btn-primary btn-lg btn-block" disabled={busy}>
          <LogIn size={18} /> {busy ? 'Logging in...' : 'Log in'}
        </button>
      </form>

      {import.meta.env.DEV && (
        <div className="demo-box">
          <span className="faint">Development demo accounts (click to fill):</span>
          <div className="row-wrap">
            {DEMO.map((d) => (
              <button key={d.email} type="button" className="chip"
                onClick={() => { setValue('email', d.email); setValue('password', d.password); }}>
                {d.label}
              </button>
            ))}
          </div>
        </div>
      )}

      <p className="center muted auth-switch">New to ReVibe? <Link to="/register" state={location.state}>Create an account</Link></p>
    </AuthShell>
  );
}
