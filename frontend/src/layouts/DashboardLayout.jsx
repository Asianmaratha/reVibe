import { useEffect, useState } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { PanelLeft } from 'lucide-react';
import Navbar from '../components/common/Navbar';
import DashboardSidebar from '../components/dashboard/DashboardSidebar';

/** Shared shell for the user, seller and admin areas: top navbar + a sidebar that becomes a drawer on mobile. */
export default function DashboardLayout({ title, sections }) {
  const [open, setOpen] = useState(false);
  const { pathname } = useLocation();

  useEffect(() => { setOpen(false); window.scrollTo(0, 0); }, [pathname]);

  return (
    <>
      <Navbar />
      <div className="dash-shell container">
        <button className="btn btn-outline btn-sm dash-toggle" onClick={() => setOpen((o) => !o)} aria-expanded={open}>
          <PanelLeft size={16} /> {open ? 'Hide menu' : `${title} menu`}
        </button>
        <div className={`dash-side-wrap ${open ? 'open' : ''}`}>
          <DashboardSidebar title={title} sections={sections} />
        </div>
        <main className="dash-main"><Outlet /></main>
      </div>
    </>
  );
}
