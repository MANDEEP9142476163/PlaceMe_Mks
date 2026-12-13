import axios from 'axios';

const api = axios.create({ baseURL: '/api' });

api.interceptors.request.use((cfg) => {
  const t = localStorage.getItem('token');
  if (t) cfg.headers.Authorization = `Bearer ${t}`;
  return cfg;
});

api.interceptors.response.use(
  (res) => res,
  (err) => {
    const url = err.config?.url || '';
    if (err.response?.status === 401 && !url.startsWith('/auth/')) {
      localStorage.removeItem('token');
      localStorage.removeItem('fullName');
      localStorage.removeItem('role');
      window.dispatchEvent(new Event('auth-changed'));
    }
    return Promise.reject(err);
  }
);

export default api;

export const auth = {
  login: (body) => api.post('/auth/login', body).then(r => r.data),
  signup: (body) => api.post('/auth/signup', body).then(r => r.data),
};

export const jobs = {
  list: () => api.get('/jobs').then(r => r.data),
  get: (id) => api.get(`/jobs/${id}`).then(r => r.data),
  create: (body) => api.post('/jobs', body).then(r => r.data),
};

export const applications = {
  apply: (jobId) => api.post('/applications', { jobId }).then(r => r.data),
  mine: () => api.get('/applications/mine').then(r => r.data),
  forJob: (jobId) => api.get(`/applications/job/${jobId}`).then(r => r.data),
};
