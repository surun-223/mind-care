import { defineStore } from 'pinia'
import request from '../utils/request'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('mc_token') || '',
    userId: null,
    username: '',
    realName: '',
    phone: '',
    email: '',
    avatar: '',
    roles: [],
    permissions: [],
    loaded: false
  }),
  actions: {
    async login(form) {
      const data = await request.post('/auth/login', form)
      this.setSession(data)
      return data
    },
    setSession(data) {
      this.token = data.token
      this.userId = data.userId
      this.username = data.username
      this.realName = data.realName
      this.phone = data.phone
      this.email = data.email
      this.avatar = data.avatar
      this.roles = data.roles || []
      this.permissions = data.permissions || []
      this.loaded = true
      if (data.token) localStorage.setItem('mc_token', data.token)
    },
    async fetchMe() {
      const data = await request.get('/auth/me')
      this.setSession({ ...data, token: this.token })
    },
    async updateProfile(form) {
      await request.put('/auth/profile', form)
      this.realName = form.realName
      this.phone = form.phone
      this.email = form.email
      this.avatar = form.avatar
    },
    logout() {
      this.token = ''
      this.roles = []
      this.permissions = []
      this.loaded = false
      localStorage.removeItem('mc_token')
    },
    has(role) {
      return this.roles.includes(role)
    }
  }
})
