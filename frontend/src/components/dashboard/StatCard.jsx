export default function StatCard({ label, value, icon: Icon, tone = 'violet', hint }) {
  return (
    <div className={`stat-card tone-${tone}`}>
      <div className="stat-icon"><Icon size={22} /></div>
      <div>
        <div className="stat-label">{label}</div>
        <div className="stat-value">{value}</div>
        {hint && <div className="faint">{hint}</div>}
      </div>
    </div>
  );
}
