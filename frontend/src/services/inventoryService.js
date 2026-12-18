import { api } from './api'

export const inventoryService = {
  getStock: (productId) => api.get(`/inventory/products/${productId}`),
  getMovements: (productId) =>
    api.get(`/inventory/products/${productId}/movements`),
  stockIn: (payload) => api.post('/inventory/stock-in', payload),
  stockOut: (payload) => api.post('/inventory/stock-out', payload),
  adjust: (payload) => api.post('/inventory/adjustment', payload),
}
