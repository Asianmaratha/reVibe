import { Leaf, ShieldCheck, Tag } from 'lucide-react';
import Logo from '../../components/common/Logo';

/** Two-column layout shared by Login and Register: brand panel on the left, form on the right. */
export default function AuthShell({ title, subtitle, children }) {
  return (
    <div className="auth-page">
      <aside className="auth-brand">
        <Logo light />
        <h2>Buy smart.<br />Sell easy.<br />Reuse more.</h2>
        <ul>
          <li><Tag size={18} /> Great deals on pre-loved products</li>
          <li><ShieldCheck size={18} /> Cash on Delivery and moderated listings</li>
          <li><Leaf size={18} /> Every purchase gives an item a second life</li>
        </ul>
      </aside>
      <section className="auth-form">
        <div className="auth-card">
          <h1 className="h-md">{title}</h1>
          <p className="muted">{subtitle}</p>
          {children}
        </div>
      </section>
    </div>
  );
}
