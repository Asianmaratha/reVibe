import { NavLink } from 'react-router-dom';

/** `sections` = [{ title, items: [{ to, label, icon: Icon, end? }] }] */
export default function DashboardSidebar({ title, sections }) {
  return (
    <aside className="dash-sidebar" aria-label={title}>
      <div className="dash-sidebar-title">{title}</div>
      {sections.map((section, i) => (
        <div key={section.title || i} className="dash-section">
          {section.title && <div className="dash-section-title">{section.title}</div>}
          <nav className="dash-nav">
            {section.items.map(({ to, label, icon: Icon, end }) => (
              <NavLink key={to} to={to} end={end} className={({ isActive }) => `dash-link ${isActive ? 'active' : ''}`}>
                <Icon size={18} />
                <span>{label}</span>
              </NavLink>
            ))}
          </nav>
        </div>
      ))}
    </aside>
  );
}
