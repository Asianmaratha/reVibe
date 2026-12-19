import axios from 'axios';

/**
 * One Axios instance for the whole app.
 *  - withCredentials: the browser sends the HttpOnly auth cookie automatically.
 *  - CSRF: Spring sets an XSRF-TOKEN cookie. For every non-GET request we copy it into the X-XSRF-TOKEN header.
 *    A page on another website cannot read our cookie, so it cannot forge this header.
 */
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  withCredentials: true,
});

function readCookie(name) {
  const match = document.cookie.split('; ').find((row) => row.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.split('=')[1]) : null;
}

const SAFE_METHODS = ['get', 'head', 'options'];

api.interceptors.request.use(async (config) => {
  const method = (config.method || 'get').toLowerCase();
  if (!SAFE_METHODS.includes(method)) {
    let token = readCookie('XSRF-TOKEN');
    if (!token) {
      // first write request of the session: ask the server for the cookie once
      await axios.get(`${api.defaults.baseURL}/auth/csrf`, { withCredentials: true }).catch(() => {});
      token = readCookie('XSRF-TOKEN');
    }
    if (token) config.headers['X-XSRF-TOKEN'] = token;
  }
  return config;
});

/** When the server says 401 on a normal request, tell the app so it can show the logged-out state. */
api.interceptors.response.use(
  (response) => {
    // After the user buys, ships, reviews or moderates something the server has created notifications,
    // so tell the notification bell to look for them right away instead of waiting for the next check.
    const method = (response.config?.method || 'get').toLowerCase();
    const url = response.config?.url || '';
    if (!SAFE_METHODS.includes(method) && /^\/(orders|reviews|admin)/.test(url)) {
      window.dispatchEvent(new Event('revibe:notifications-changed'));
    }
    return response;
  },
  (error) => {
    const url = error.config?.url || '';
    if (error.response?.status === 401 && !url.includes('/auth/')) {
      window.dispatchEvent(new Event('revibe:unauthorized'));
    }
    return Promise.reject(error);
  },
);

export default api;
