import api from './api';

export const orderService = {
  create: (data) => api.post('/orders', data).then((r) => r.data),
  purchases: () => api.get('/orders/my-purchases').then((r) => r.data),
  sales: () => api.get('/orders/my-sales').then((r) => r.data),
  get: (id) => api.get(`/orders/${id}`).then((r) => r.data),
  setStatus: (id, status) => api.patch(`/orders/${id}/status`, { status }).then((r) => r.data),
};

export const wishlistService = {
  list: () => api.get('/wishlist').then((r) => r.data),
  ids: () => api.get('/wishlist/ids').then((r) => r.data),
  add: (listingId) => api.post(`/wishlist/${listingId}`),
  remove: (listingId) => api.delete(`/wishlist/${listingId}`),
};

export const reviewService = {
  create: (data) => api.post('/reviews', data).then((r) => r.data),
  mine: () => api.get('/reviews/mine').then((r) => r.data),
  forSeller: (userId, page = 0, size = 10) =>
    api.get(`/users/${userId}/reviews`, { params: { page, size } }).then((r) => r.data),
  profile: (userId) => api.get(`/users/${userId}/profile`).then((r) => r.data),
};

export const sellerService = {
  overview: () => api.get('/seller/overview').then((r) => r.data),
  analytics: () => api.get('/seller/analytics').then((r) => r.data),
  performance: () => api.get('/seller/performance').then((r) => r.data),
  history: () => api.get('/seller/history').then((r) => r.data),
};

export const contactService = {
  send: (data) => api.post('/contact', data).then((r) => r.data),
  subscribe: (email) => api.post('/newsletter', { email }).then((r) => r.data),
};

export const adminService = {
  overview: () => api.get('/admin/overview').then((r) => r.data),
  users: (params) => api.get('/admin/users', { params }).then((r) => r.data),
  setUserEnabled: (id, enabled) => api.patch(`/admin/users/${id}/enabled`, { enabled }).then((r) => r.data),
  listings: (params) => api.get('/admin/listings', { params }).then((r) => r.data),
  moderate: (id, status) => api.patch(`/admin/listings/${id}/status`, { status }),
  orders: (params) => api.get('/admin/orders', { params }).then((r) => r.data),
  reviews: (params) => api.get('/admin/reviews', { params }).then((r) => r.data),
  deleteReview: (id) => api.delete(`/admin/reviews/${id}`),
  reports: (params) => api.get('/admin/reports', { params }).then((r) => r.data),
  resolveReport: (id, status, removeListing) =>
    api.patch(`/admin/reports/${id}`, { status, removeListing }).then((r) => r.data),
  messages: () => api.get('/admin/messages').then((r) => r.data),
  analytics: () => api.get('/admin/analytics').then((r) => r.data),
};
