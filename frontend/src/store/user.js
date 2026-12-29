import { defineStore } from 'pinia'
import { login as loginApi, getInfo, logout as logoutApi } from '@/api/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: null
  }),
  getters: {
    roles: (state) => state.userInfo?.roles || [],
    permissions: (state) => state.userInfo?.permissions || [],
    nickname: (state) => state.userInfo?.nickname || state.userInfo?.username || ''
  },
  actions: {
    async login(form) {
      const res = await loginApi(form)
      this.token = res.data.token
      localStorage.setItem('token', this.token)
      await this.fetchInfo()
    },
    async fetchInfo() {
      const res = await getInfo()
      this.userInfo = res.data
    },
    async logout() {
      try {
        await logoutApi()
      } catch (e) {
        // 忽略退出接口错误
      } finally {
        this.token = ''
        this.userInfo = null
        localStorage.removeItem('token')
      }
    },
    hasPerm(perm) {
      return this.roles.includes('admin') || this.permissions.includes(perm)
    }
  }
})
