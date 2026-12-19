import api from './api';

/** Removes empty filters so the URL stays clean and the backend only gets real values. */
function clean(params) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined));
}

export const listingService = {
  search: (params) => api.get('/listings', { params: clean(params) }).then((r) => r.data),
  featured: () => api.get('/listings/featured').then((r) => r.data),
  recent: () => api.get('/listings/recent').then((r) => r.data),
  trending: () => api.get('/listings/trending').then((r) => r.data),
  get: (id) => api.get(`/listings/${id}`).then((r) => r.data),
  similar: (id) => api.get(`/listings/${id}/similar`).then((r) => r.data),
  priceInsight: (id) => api.get(`/listings/${id}/price-insight`).then((r) => r.data),
  mine: (status) => api.get('/listings/mine', { params: clean({ status }) }).then((r) => r.data),
  history: (id) => api.get(`/listings/${id}/history`).then((r) => r.data),
  create: (data) => api.post('/listings', data).then((r) => r.data),
  update: (id, data) => api.put(`/listings/${id}`, data).then((r) => r.data),
  setStatus: (id, status) => api.patch(`/listings/${id}/status`, { status }).then((r) => r.data),
  remove: (id) => api.delete(`/listings/${id}`),
  report: (id, data) => api.post(`/listings/${id}/report`, data).then((r) => r.data),
  uploadImages: (files) => {
    const form = new FormData();
    files.forEach((f) => form.append('files', f));
    return api.post('/listings/images', form).then((r) => r.data.urls);
  },
  categories: () => api.get('/categories').then((r) => r.data),
};
