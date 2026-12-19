import { Link } from 'react-router-dom';
import { Github, Instagram, Linkedin, Twitter } from 'lucide-react';
import Logo from './Logo';

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer-grid">
        <div>
          <Logo light />
          <p className="footer-about">
            ReVibe is a trusted marketplace for pre-loved products. Buy smart, sell easy, and give good things a second life.
          </p>
          <div className="social-row" aria-label="Social links">
            <a href="https://twitter.com" target="_blank" rel="noreferrer" aria-label="Twitter"><Twitter size={18} /></a>
            <a href="https://instagram.com" target="_blank" rel="noreferrer" aria-label="Instagram"><Instagram size={18} /></a>
            <a href="https://linkedin.com" target="_blank" rel="noreferrer" aria-label="LinkedIn"><Linkedin size={18} /></a>
            <a href="https://github.com" target="_blank" rel="noreferrer" aria-label="GitHub"><Github size={18} /></a>
          </div>
        </div>
        <div>
          <h4>Marketplace</h4>
          <Link to="/explore">Explore products</Link>
          <Link to="/categories">All categories</Link>
          <Link to="/listings/new">Start selling</Link>
          <Link to="/wishlist">Wishlist</Link>
        </div>
        <div>
          <h4>Company</h4>
          <Link to="/about">About us</Link>
          <Link to="/contact">Contact us</Link>
          <Link to="/about#safety">Trust &amp; safety</Link>
        </div>
        <div>
          <h4>Your account</h4>
          <Link to="/dashboard">Dashboard</Link>
          <Link to="/orders/purchases">My purchases</Link>
          <Link to="/seller">Seller hub</Link>
          <Link to="/settings">Settings</Link>
        </div>
      </div>
      <div className="container footer-bottom">
        <span>&copy; {new Date().getFullYear()} ReVibe. Payments are Cash on Delivery / offline.</span>
        <span>Made with care for a more sustainable way to shop.</span>
      </div>
    </footer>
  );
}
