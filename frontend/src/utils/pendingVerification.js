const KEY = 'revibe:pending-verification';

/**
 * Remembers which account is waiting for its codes, so a page refresh on the Verify page does not lose it.
 * It only holds the email and masked values (no password, no codes). sessionStorage can be blocked, so every
 * call is wrapped in try/catch and the app works without it.
 */
export function savePendingVerification(pending) {
  try { sessionStorage.setItem(KEY, JSON.stringify(pending)); } catch { /* ignore */ }
}

export function readPendingVerification() {
  try {
    const raw = sessionStorage.getItem(KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function clearPendingVerification() {
  try { sessionStorage.removeItem(KEY); } catch { /* ignore */ }
}
