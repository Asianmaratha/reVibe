import { describe, it, expect } from 'vitest';
import { formatPrice, humanize, getErrorMessage, timeAgo } from '../utils/format';

describe('format utils', () => {
  it('formats prices in Indian rupees without decimals', () => {
    expect(formatPrice(25000)).toContain('25,000');
    expect(formatPrice(25000)).toContain('₹');
    expect(formatPrice(null)).toBe('');
  });

  it('humanizes enum values', () => {
    expect(humanize('LIKE_NEW')).toBe('Like New');
    expect(humanize('')).toBe('');
  });

  it('uses the first field error from the API', () => {
    const err = { response: { data: { fieldErrors: { email: 'Enter a valid email address' }, message: 'Validation failed' } } };
    expect(getErrorMessage(err)).toBe('Enter a valid email address');
  });

  it('falls back to the API message, then to a default', () => {
    expect(getErrorMessage({ response: { data: { message: 'Nope' } } })).toBe('Nope');
    expect(getErrorMessage({}, 'Fallback')).toBe('Fallback');
  });

  it('shows relative time', () => {
    expect(timeAgo(new Date(Date.now() - 3 * 3600 * 1000).toISOString())).toBe('3 hours ago');
  });
});
