import { defineStore } from 'pinia'
import api from '../api'

export const useAuthStore = defineStore('auth', {
  state: () => ({ user: null, token: localStorage.getItem('campuscourt-token') }),
  getters: { role: (state) => state.user?.role || 'GUEST' },
  actions: {
    async load() {
      if (!this.token) return
      try { this.user = await api.get('/auth/me') } catch { this.clear() }
    },
    async login(form) {
      const result = await api.post('/auth/login', form)
      this.token = result.token
      this.user = result.user
      localStorage.setItem('campuscourt-token', result.token)
    },
    async logout() {
      try { await api.post('/auth/logout') } finally { this.clear() }
    },
    clear() {
      this.token = null
      this.user = null
      localStorage.removeItem('campuscourt-token')
    },
  },
})
