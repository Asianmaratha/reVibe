export default function PageHeader({ title, subtitle, action }) {
  return (
    <div className="dash-header">
      <div>
        <h1 className="h-md">{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      {action}
    </div>
  );
}
