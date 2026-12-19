import { Link } from 'react-router-dom';
import { Brain, Flag, Heart, Leaf, Lock, ShieldCheck, Sparkles, Star, Truck } from 'lucide-react';

export default function About() {
  return (
    <>
      <section className="page-hero">
        <div className="container center">
          <span className="eyebrow">About ReVibe</span>
          <h1 className="h-lg">Good things deserve a <span className="gradient-text">second life.</span></h1>
          <p className="muted lead">
            ReVibe is a friendly marketplace where people buy and sell pre-owned products with confidence. We believe
            reusing is the easiest way to save money and reduce waste, so we made it simple, safe and a little bit joyful.
          </p>
        </div>
      </section>

      <section className="section-tight">
        <div className="container feature-grid three">
          {[
            { icon: Leaf, title: 'Sustainable by default', text: 'Every item that finds a new home is one less item in a landfill.' },
            { icon: Heart, title: 'Community first', text: 'Sellers are real people. Ratings come only from buyers with delivered orders.' },
            { icon: Sparkles, title: 'Delightful to use', text: 'A clean, fast experience on every device, from listing to delivery.' },
          ].map((f) => (
            <div className="feature-card" key={f.title}>
              <div className="feature-icon"><f.icon size={24} /></div>
              <h3>{f.title}</h3>
              <p className="muted">{f.text}</p>
            </div>
          ))}
        </div>
      </section>

      <section className="section-tight" id="safety">
        <div className="container">
          <div className="trust-panel">
            <div>
              <span className="eyebrow">Trust &amp; safety</span>
              <h2>How we keep ReVibe safe</h2>
              <p className="muted">Our safety features work together. None of them replaces common sense, so please read the tips below.</p>
              <ul className="check-list">
                <li>Meet in a public place or insist on inspecting the item at delivery.</li>
                <li>Never pay in advance or share OTPs, card details or UPI PINs.</li>
                <li>Report anything that feels wrong. It takes ten seconds.</li>
              </ul>
            </div>
            <ul className="trust-list">
              <li><Truck size={20} /><div><b>Cash on Delivery</b><span>Payment is made offline directly between buyer and seller.</span></div></li>
              <li><Flag size={20} /><div><b>One-click reporting</b><span>Every report is reviewed by an admin.</span></div></li>
              <li><Star size={20} /><div><b>Verified reviews</b><span>Only buyers of a delivered order can review a seller.</span></div></li>
              <li><Lock size={20} /><div><b>Secure accounts</b><span>Passwords are hashed and sessions use protected cookies.</span></div></li>
              <li><ShieldCheck size={20} /><div><b>Moderation tools</b><span>Admins can pause or remove listings and accounts.</span></div></li>
            </ul>
          </div>
        </div>
      </section>

      <section className="section-tight">
        <div className="container">
          <div className="card roadmap">
            <div className="feature-icon"><Brain size={24} /></div>
            <div>
              <h3>On our roadmap (not live yet)</h3>
              <p className="muted">
                We are preparing ReVibe for smarter tools: AI-based suspicious listing detection, fair price estimation and
                personalised recommendations. Today, the price check and listing risk flags use simple, transparent rules,
                and we label them that way. We will announce AI features only when they actually exist.
              </p>
            </div>
          </div>
        </div>
      </section>

      <section className="section-tight">
        <div className="container center">
          <h2>Ready to give something a new life?</h2>
          <div className="row-wrap" style={{ justifyContent: 'center' }}>
            <Link to="/explore" className="btn btn-primary btn-lg">Start exploring</Link>
            <Link to="/listings/new" className="btn btn-outline btn-lg">Sell an item</Link>
          </div>
        </div>
      </section>
    </>
  );
}
