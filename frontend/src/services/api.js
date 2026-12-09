import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('oes_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/login')) {
      localStorage.removeItem('oes_token');
      localStorage.removeItem('oes_user');
      window.dispatchEvent(new Event('oes-unauthorized'));
    }
    return Promise.reject(error);
  }
);

export const extractErrorMessage = (error, fallback = 'Something went wrong. Please try again.') => {
  const data = error?.response?.data;
  if (data?.validationErrors) {
    const first = Object.values(data.validationErrors)[0];
    if (first) return String(first);
  }
  return data?.message || error?.message || fallback;
};

export const authApi = {
  register: (payload) => api.post('/auth/register', payload).then((r) => r.data),
  login: (payload) => api.post('/auth/login', payload).then((r) => r.data),
  logout: () => api.post('/auth/logout').then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
  forgotPassword: (payload) => api.post('/auth/forgot-password', payload).then((r) => r.data),
  resetPassword: (payload) => api.post('/auth/reset-password', payload).then((r) => r.data),
  changePassword: (payload) => api.post('/auth/change-password', payload).then((r) => r.data),
};

export const publicApi = {
  overview: () => api.get('/public/overview').then((r) => r.data),
  elections: () => api.get('/public/elections').then((r) => r.data),
};

export const adminApi = {
  dashboard: () => api.get('/admin/dashboard').then((r) => r.data),
  elections: () => api.get('/admin/elections').then((r) => r.data),
  voters: (params) => api.get('/admin/voters', { params }).then((r) => r.data),
  voter: (id) => api.get(`/admin/voters/${id}`).then((r) => r.data),
  verifyVoter: (id, payload) => api.patch(`/admin/voters/${id}/eligibility`, payload).then((r) => r.data),
  updateVoterStatus: (id, payload) => api.patch(`/admin/voters/${id}/status`, payload).then((r) => r.data),
  auditLogs: (params) => api.get('/admin/audit-logs', { params }).then((r) => r.data),
  downloadCsv: async (path, filename) => {
    const res = await api.get(path, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([res.data]));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', filename);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};

export const electionApi = {
  list: () => api.get('/elections').then((r) => r.data),
  get: (id) => api.get(`/elections/${id}`).then((r) => r.data),
  create: (payload) => api.post('/elections', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/elections/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/elections/${id}`).then((r) => r.data),
  publish: (id) => api.post(`/elections/${id}/publish`).then((r) => r.data),
  updateStatus: (id, status) => api.patch(`/elections/${id}/status`, null, { params: { status } }).then((r) => r.data),
  publishResults: (id, publish = true) =>
    api.post(`/elections/${id}/publish-results`, null, { params: { publish } }).then((r) => r.data),
  assignCandidate: (id, payload) => api.post(`/elections/${id}/candidates`, payload).then((r) => r.data),
  removeCandidate: (id, candidateId) => api.delete(`/elections/${id}/candidates/${candidateId}`).then((r) => r.data),
};

export const candidateApi = {
  list: () => api.get('/candidates').then((r) => r.data),
  get: (id) => api.get(`/candidates/${id}`).then((r) => r.data),
  create: (payload) => api.post('/candidates', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/candidates/${id}`, payload).then((r) => r.data),
  remove: (id) => api.delete(`/candidates/${id}`).then((r) => r.data),
  uploadPhoto: (id, file) => {
    const formData = new FormData();
    formData.append('file', file);
    return api
      .post(`/candidates/${id}/photo`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data);
  },
};

export const voteApi = {
  eligibility: () => api.get('/votes/eligibility').then((r) => r.data),
  cast: (payload) => api.post('/votes/cast', payload).then((r) => r.data),
  status: () => api.get('/votes/status').then((r) => r.data),
};

export const resultApi = {
  get: (electionId) => api.get(`/results/${electionId}`).then((r) => r.data),
  analytics: (electionId) => api.get(`/results/${electionId}/analytics`).then((r) => r.data),
};

export const notificationApi = {
  list: () => api.get('/notifications').then((r) => r.data),
  markRead: (id) => api.patch(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.patch('/notifications/read-all').then((r) => r.data),
};

export default api;
