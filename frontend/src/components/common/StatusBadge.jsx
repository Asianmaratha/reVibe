import { humanize } from '../../utils/format';

const TONES = {
  ACTIVE: 'green', DELIVERED: 'green', SOLD: 'violet', REVIEWED: 'green', CONFIRMED: 'blue',
  PENDING: 'amber', RESERVED: 'amber', OPEN: 'amber', SHIPPED: 'blue',
  INACTIVE: 'gray', DISMISSED: 'gray', CANCELLED: 'red', REMOVED: 'red', DELETED: 'red',
};

export default function StatusBadge({ status }) {
  return <span className={`badge badge-${TONES[status] || 'gray'}`}>{humanize(status)}</span>;
}
