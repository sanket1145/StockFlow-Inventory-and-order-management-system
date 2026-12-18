import { api } from './api'

export const authService = {
  login(payload) {
    return api.post('/auth/login', payload)
  },
}
