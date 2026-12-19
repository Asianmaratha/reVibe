import { useEffect, useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { CheckCircle2, Mail, RefreshCw, Smartphone } from 'lucide-react';
import AuthShell from './AuthShell';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { authService } from '../../services';
import { getErrorMessage } from '../../utils/format';
import { clearPendingVerification, readPendingVerification } from '../../utils/pendingVerification';

const RESEND_SECONDS = 60;

/** One box for one 6-digit code, with its own Verify and Resend buttons. */
function CodeBox({ id, icon: Icon, title, target, done, value, onChange, onVerify, onResend, busy, error, cooldown }) {
  return (
    <section className={`otp-box ${done ? 'done' : ''}`} aria-labelledby={`${id}-title`}>
      <div className="otp-head">
        <span className="otp-icon"><Icon size={18} /></span>
        <div>
          <h2 id={`${id}-title`} className="otp-title">{title}</h2>
          {target && <span className="faint">{target}</span>}
        </div>
        {done && <span className="otp-done"><CheckCircle2 size={18} /> Verified</span>}
      </div>

      {!done && (
        <>
          <label htmlFor={id} className="sr-only">{title} code</label>
          <input id={id} className="otp-input" type="text" inputMode="numeric" autoComplete="one-time-code"
            maxLength={6} placeholder="------" value={value}
            onChange={(e) => onChange(e.target.value.replace(/\D/g, '').slice(0, 6))}
            onKeyDown={(e) => { if (e.key === 'Enter' && value.length === 6) onVerify(); }} />
          {error && <span className="field-error" role="alert">{error}</span>}
          <div className="otp-actions">
            <button type="button" className="btn btn-primary" onClick={onVerify} disabled={busy || value.length !== 6}>
              {busy ? 'Checking...' : 'Verify'}
            </button>
            <button type="button" className="btn btn-ghost" onClick={onResend} disabled={cooldown > 0}>
              <RefreshCw size={15} /> {cooldown > 0 ? `Resend in ${cooldown}s` : 'Resend code'}
            </button>
          </div>
        </>
      )}
    </section>
  );
}

export default function VerifyAccount() {
  const { isAuthenticated, setUser } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const pending = location.state?.email ? location.state : readPendingVerification();
  const email = pending?.email;
  const from = location.state?.from;

  const [emailDone, setEmailDone] = useState(false);
  const [phoneDone, setPhoneDone] = useState(false);
  const [codes, setCodes] = useState({ email: '', phone: '' });
  const [errors, setErrors] = useState({ email: '', phone: '' });
  const [busy, setBusy] = useState('');
  // right after sign-up the codes were just sent, so resending has to wait
  const [cooldown, setCooldown] = useState({ email: pending?.justSent ? RESEND_SECONDS : 0, phone: pending?.justSent ? RESEND_SECONDS : 0 });

  useEffect(() => {
    const timer = setInterval(() => {
      setCooldown((c) => ({ email: Math.max(0, c.email - 1), phone: Math.max(0, c.phone - 1) }));
    }, 1000);
    return () => clearInterval(timer);
  }, []);

  if (isAuthenticated && !busy) return <Navigate to={from || '/dashboard'} replace />;
  if (!email) return <Navigate to="/login" replace />;

  const setField = (setter, key, value) => setter((s) => ({ ...s, [key]: value }));

  const verify = async (channel) => {
    setBusy(channel);
    setField(setErrors, channel, '');
    try {
      const code = codes[channel];
      const result = channel === 'email' ? await authService.verifyEmail(email, code) : await authService.verifyPhone(email, code);
      setEmailDone(result.emailVerified);
      setPhoneDone(result.phoneVerified);
      if (result.completed && result.user) {
        clearPendingVerification();
        setUser(result.user);
        toast.success(`Welcome to ReVibe, ${result.user.fullName.split(' ')[0]}!`);
        navigate(from || '/dashboard', { replace: true });
        return;
      }
      if (!result[channel === 'email' ? 'emailVerified' : 'phoneVerified']) {
        setField(setErrors, channel, 'That code was not accepted. Please request a new one.');
      } else {
        toast.success(channel === 'email' ? 'Email verified.' : 'Mobile number verified.');
      }
    } catch (err) {
      setField(setErrors, channel, getErrorMessage(err));
    } finally {
      setBusy('');
    }
  };

  const resend = async (channel) => {
    setField(setErrors, channel, '');
    try {
      await authService.resendOtp(email, channel === 'email' ? 'EMAIL' : 'PHONE');
      setField(setCooldown, channel, RESEND_SECONDS);
      setField(setCodes, channel, '');
      toast.success(channel === 'email' ? 'A new code was sent to your email.' : 'A new code was sent by SMS.');
    } catch (err) {
      const message = getErrorMessage(err);
      setField(setErrors, channel, message);
      if (err.response?.status === 429) setField(setCooldown, channel, 15);
    }
  };

  return (
    <AuthShell title="Verify your account"
      subtitle={pending.maskedPhone ? 'Enter the two 6-digit codes: one we emailed and one we sent by SMS. They expire in 10 minutes.' : 'Enter the 6-digit code we emailed you. It expires in 10 minutes.'}>
      <div className="stack">
        <CodeBox id="otp-email" icon={Mail} title="Email code" target={pending.maskedEmail || email} done={emailDone}
          value={codes.email} onChange={(v) => setField(setCodes, 'email', v)} onVerify={() => verify('email')}
          onResend={() => resend('email')} busy={busy === 'email'} error={errors.email} cooldown={cooldown.email} />
        {pending.maskedPhone && (
        <CodeBox id="otp-phone" icon={Smartphone} title="SMS code" target={pending.maskedPhone || 'your mobile number'} done={phoneDone}
          value={codes.phone} onChange={(v) => setField(setCodes, 'phone', v)} onVerify={() => verify('phone')}
          onResend={() => resend('phone')} busy={busy === 'phone'} error={errors.phone} cooldown={cooldown.phone} />
        )}
        <p className="faint center">
          Never share these codes with anyone. Wrong email or number? <a href="/register">Start again</a>.
        </p>
      </div>
    </AuthShell>
  );
}
