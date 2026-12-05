import axios from 'axios';

const api = axios.create({ baseURL: '/api' });

api.interceptors.request.use((cfg) => {
  const raw = localStorage.getItem('sms_auth');
  if (raw) cfg.headers.Authorization = 'Bearer ' + JSON.parse(raw).token;
  return cfg;
});

api.interceptors.response.use(
  (r) => r,
  (e) => {
    // An expired/invalid token anywhere except the login screens sends the user back to the start.
    if (e.response?.status === 401 && !e.config.url.startsWith('/auth/')) {
      const method = e.config.method?.toUpperCase() || 'UNKNOWN';
      const path = e.config.url.split('?')[0];
      console.warn(`Unauthorized API request: ${method} ${path}`);
      localStorage.removeItem('sms_auth');
      window.location.href = '/';
    }
    return Promise.reject(e);
  }
);

export const errText = (e) => e.response?.data?.message || (e.response?.status === 403 ? 'You do not have access to this.' : e.message) || 'Something went wrong';
export const fmt = (iso) => (iso ? new Date(iso).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' }) : '-');
export const fmtDate = (d) => (d ? new Date(d + 'T00:00:00').toLocaleDateString([], { dateStyle: 'medium' }) : '-');
export default api;
