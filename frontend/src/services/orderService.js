import { api } from './api'

export const orderService = {
  list: (status) =>
    api.get('/orders', status ? { params: { status } } : undefined),
  getById: (id) => api.get(`/orders/${id}`),
  byCustomer: (customerId) => api.get(`/orders/customer/${customerId}`),
  create: (payload) => api.post('/orders', payload),
  cancel: (id) => api.put(`/orders/${id}/cancel`),
}
