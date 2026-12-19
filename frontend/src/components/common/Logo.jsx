import { Link } from 'react-router-dom';

export default function Logo({ light = false }) {
  return (
    <Link to="/" className={`logo ${light ? 'logo-light' : ''}`} aria-label="ReVibe home">
      <span className="logo-mark">
        <svg viewBox="0 0 64 64" width="22" height="22" aria-hidden="true">
          <path d="M16 22l16 26 16-26" fill="none" stroke="#fff" strokeWidth="8" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </span>
      <span className="logo-text">Re<b>Vibe</b></span>
    </Link>
  );
}
