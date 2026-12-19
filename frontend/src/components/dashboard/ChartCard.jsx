export default function ChartCard({ title, subtitle, children, empty }) {
  return (
    <section className="card chart-card">
      <div className="chart-head">
        <h3>{title}</h3>
        {subtitle && <p className="faint">{subtitle}</p>}
      </div>
      {empty ? <div className="chart-empty">{empty}</div> : <div className="chart-body">{children}</div>}
    </section>
  );
}

/** Palette used by every chart so the dashboards look consistent. */
export const CHART_COLORS = ['#5B4BEA', '#FF6B4A', '#2DD4A8', '#F5A524', '#2563EB', '#DB2777', '#0891B2', '#7C3AED'];
