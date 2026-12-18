import { api } from './api'

export const customerService = {
  list: () => api.get('/customers'),
  getById: (id) => api.get(`/customers/${id}`),
  create: (payload) => api.post('/customers', payload),
  update: (id, payload) => api.put(`/customers/${id}`, payload),
}
