import api from './api';

export const authService = {
  register: (data) => api.post('/auth/register', data).then((r) => r.data),
  verifyEmail: (email, otp) => api.post('/auth/verify-email', { email, otp }).then((r) => r.data),
  verifyPhone: (email, otp) => api.post('/auth/verify-phone', { email, otp }).then((r) => r.data),
  resendOtp: (email, channel) => api.post('/auth/resend-otp', { email, channel }),
  login: (data) => api.post('/auth/login', data).then((r) => r.data),
  logout: () => api.post('/auth/logout'),
  me: () => api.get('/auth/me').then((r) => r.data),
  updateProfile: (data) => api.put('/users/me', data).then((r) => r.data),
  changePassword: (data) => api.put('/users/me/password', data).then((r) => r.data),
  dashboard: () => api.get('/users/me/dashboard').then((r) => r.data),
};
