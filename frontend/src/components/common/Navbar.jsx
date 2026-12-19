import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import { Bell, Heart, LayoutDashboard, LogOut, Menu, PlusCircle, Settings, Shield, Store, User, X } from 'lucide-react';
import Logo from './Logo';
import NotificationBell from '../notifications/NotificationBell';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useNotifications } from '../../context/NotificationContext';

export default function Navbar() {
  const { user, isAuthenticated, isAdmin, logout } = useAuth();
  const toast = useToast();
  const { unread } = useNotifications();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);
  const [dropdownOpen, setDropdownOpen] = useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => { setMenuOpen(false); setDropdownOpen(false); }, [location.pathname]);

  useEffect(() => {
    const close = (e) => { if (dropdownRef.current && !dropdownRef.current.contains(e.target)) setDropdownOpen(false); };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const handleLogout = async () => {
    await logout();
    toast.success('You have been logged out.');
    navigate('/');
  };

  const initials = user?.fullName?.split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase();

  return (
    <header className="navbar">
      <div className="container navbar-inner">
        <Logo />

        <nav className={`nav-links ${menuOpen ? 'open' : ''}`} aria-label="Main">
          <NavLink to="/" end>Home</NavLink>
          <NavLink to="/explore">Explore</NavLink>
          <NavLink to="/categories">Categories</NavLink>
          <NavLink to="/about">About</NavLink>
          <NavLink to="/contact">Contact</NavLink>

          <div className="nav-mobile-actions">
            {isAuthenticated ? (
              <>
                <NavLink to="/dashboard">Dashboard</NavLink>
                <NavLink to="/notifications"><Bell size={16} /> Notifications{unread > 0 ? ` (${unread})` : ''}</NavLink>
                <NavLink to="/wishlist">Wishlist</NavLink>
                <NavLink to="/listings/new">Sell an item</NavLink>
                {isAdmin && <NavLink to="/admin">Admin panel</NavLink>}
                <button className="btn btn-outline btn-block" onClick={handleLogout}>Log out</button>
              </>
            ) : (
              <>
                <Link className="btn btn-outline btn-block" to="/login">Log in</Link>
                <Link className="btn btn-primary btn-block" to="/register">Sign up</Link>
              </>
            )}
          </div>
        </nav>

        <div className="nav-actions">
          {isAuthenticated ? (
            <>
              <NotificationBell />
              <Link to="/wishlist" className="icon-btn" aria-label="Wishlist" title="Wishlist"><Heart size={20} /></Link>
              <Link to="/listings/new" className="btn btn-secondary btn-sm nav-sell"><PlusCircle size={16} /> Sell</Link>
              <div className="dropdown" ref={dropdownRef}>
                <button className="avatar-btn" onClick={() => setDropdownOpen((o) => !o)} aria-haspopup="menu"
                  aria-expanded={dropdownOpen} aria-label="Account menu">
                  {initials}
                </button>
                {dropdownOpen && (
                  <div className="dropdown-menu" role="menu">
                    <div className="dropdown-head">
                      <strong>{user.fullName}</strong>
                      <span className="faint">{user.email}</span>
                    </div>
                    <Link role="menuitem" to="/dashboard"><LayoutDashboard size={16} /> Dashboard</Link>
                    <Link role="menuitem" to="/seller"><Store size={16} /> Seller hub</Link>
                    <Link role="menuitem" to="/profile"><User size={16} /> My profile</Link>
                    <Link role="menuitem" to="/settings"><Settings size={16} /> Settings</Link>
                    {isAdmin && <Link role="menuitem" to="/admin"><Shield size={16} /> Admin panel</Link>}
                    <button role="menuitem" onClick={handleLogout}><LogOut size={16} /> Log out</button>
                  </div>
                )}
              </div>
            </>
          ) : (
            <>
              <Link className="btn btn-ghost btn-sm nav-auth" to="/login">Log in</Link>
              <Link className="btn btn-primary btn-sm nav-auth" to="/register">Sign up</Link>
            </>
          )}
          <button className="icon-btn nav-toggle" onClick={() => setMenuOpen((o) => !o)} aria-label="Toggle menu"
            aria-expanded={menuOpen}>
            {menuOpen ? <X size={22} /> : <Menu size={22} />}
          </button>
        </div>
      </div>
    </header>
  );
}
