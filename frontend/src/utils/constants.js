export const CONDITIONS = [
  { value: 'LIKE_NEW', label: 'Like New' },
  { value: 'EXCELLENT', label: 'Excellent' },
  { value: 'GOOD', label: 'Good' },
  { value: 'FAIR', label: 'Fair' },
];

export const SORT_OPTIONS = [
  { value: 'newest', label: 'Newest first' },
  { value: 'price_asc', label: 'Price: low to high' },
  { value: 'price_desc', label: 'Price: high to low' },
  { value: 'popular', label: 'Most popular' },
];

export const ORDER_STATUSES = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED'];

/** What the seller may move an order to next. Mirrors OrderService on the backend. */
export const NEXT_ORDER_STATUS = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED', 'CANCELLED'],
  DELIVERED: [],
  CANCELLED: [],
};

export const REPORT_REASONS = [
  'Looks like a scam',
  'Suspicious pricing',
  'Fake or misleading product',
  'Prohibited item',
  'Wrong category',
  'Other',
];

export const conditionLabel = (value) => CONDITIONS.find((c) => c.value === value)?.label ?? value;
