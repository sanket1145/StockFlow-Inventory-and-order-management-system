import { api } from './api'

export const productService = {
  list: () => api.get('/products'),
  search: (keyword) => api.get('/products/search', { params: { keyword } }),
  getById: (id) => api.get(`/products/${id}`),
  create: (payload) => api.post('/products', payload),
  update: (id, payload) => api.put(`/products/${id}`, payload),
  remove: (id) => api.delete(`/products/${id}`),
}
