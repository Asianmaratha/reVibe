export default function LoadingSpinner({ label = 'Loading...', fullPage = false }) {
  return (
    <div className={`spinner-wrap ${fullPage ? 'full' : ''}`} role="status">
      <span className="spinner" />
      <span className="visually-hidden">{label}</span>
    </div>
  );
}
