import { defineStore } from 'pinia'
import http from '../api/http'

export interface UserInfo {
  id: number
  username: string
  nickname: string
  avatarUrl: string
  bio: string
  role: 'USER' | 'REVIEWER' | 'SUPER_ADMIN'
  followerCount: number
  followingCount: number
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    accessToken: localStorage.getItem('rednote_access_token') || '',
    refreshToken: localStorage.getItem('rednote_refresh_token') || '',
    user: JSON.parse(localStorage.getItem('rednote_user') || 'null') as UserInfo | null,
    unreadCount: 0
  }),
  getters: {
    isLoggedIn: (s) => Boolean(s.accessToken && s.user),
    canReview: (s) => s.user?.role === 'REVIEWER' || s.user?.role === 'SUPER_ADMIN',
    isSuperAdmin: (s) => s.user?.role === 'SUPER_ADMIN'
  },
  actions: {
    setAuth(payload: { accessToken: string; refreshToken: string; user: UserInfo }) {
      this.accessToken = payload.accessToken
      this.refreshToken = payload.refreshToken
      this.user = payload.user
      localStorage.setItem('rednote_access_token', payload.accessToken)
      localStorage.setItem('rednote_refresh_token', payload.refreshToken)
      localStorage.setItem('rednote_user', JSON.stringify(payload.user))
    },
    logout() {
      this.accessToken = ''
      this.refreshToken = ''
      this.user = null
      this.unreadCount = 0
      localStorage.removeItem('rednote_access_token')
      localStorage.removeItem('rednote_refresh_token')
      localStorage.removeItem('rednote_user')
    },
    async refreshUnread() {
      if (!this.isLoggedIn) return
      try {
        const res = (await http.get('/notifications/unread-count')) as any
        this.unreadCount = res?.count ?? 0
      } catch {
        // ignore
      }
    }
  }
})
