import axios, { type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

export interface ApiResult<T = any> {
  code: number
  message: string
  data: T
  timestamp?: string
}

interface RetryableConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

let refreshPromise: Promise<string> | null = null

async function refreshAccessToken(): Promise<string> {
  const refreshToken = localStorage.getItem('rednote_refresh_token')
  if (!refreshToken) {
    throw new Error('缺少刷新令牌')
  }
  const res = await axios.post<ApiResult<{ accessToken: string; refreshToken: string; user: any }>>(
    '/api/auth/refresh',
    { refreshToken },
    { timeout: 10000 }
  )
  const body = res.data
  if (!body || body.code !== 200 || !body.data?.accessToken) {
    throw new Error(body?.message || '刷新令牌已过期')
  }
  localStorage.setItem('rednote_access_token', body.data.accessToken)
  if (body.data.refreshToken) {
    localStorage.setItem('rednote_refresh_token', body.data.refreshToken)
  }
  if (body.data.user) {
    localStorage.setItem('rednote_user', JSON.stringify(body.data.user))
  }
  return body.data.accessToken
}

function clearStoredAuth() {
  localStorage.removeItem('rednote_access_token')
  localStorage.removeItem('rednote_refresh_token')
  localStorage.removeItem('rednote_user')
}

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('rednote_access_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (res) => {
    const body = res.data as ApiResult
    if (body && body.code !== 200) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message))
    }
    return body.data
  },
  async (err) => {
    const status = err.response?.status
    const config = err.config as RetryableConfig | undefined
    const url = config?.url || ''
    const msg = err.response?.data?.message || err.message || '网络异常'
    if (status === 401) {
      if (url.includes('/auth/login') || url.includes('/auth/register')) {
        ElMessage.error(msg || '用户名或密码错误')
      } else if (config && !config._retry && !url.includes('/auth/refresh') && localStorage.getItem('rednote_refresh_token')) {
        config._retry = true
        try {
          if (!refreshPromise) {
            refreshPromise = refreshAccessToken().finally(() => {
              refreshPromise = null
            })
          }
          const newToken = await refreshPromise
          config.headers.Authorization = `Bearer ${newToken}`
          return http(config)
        } catch {
          clearStoredAuth()
          ElMessage.warning('登录已失效，请重新登录')
        }
      } else {
        clearStoredAuth()
        ElMessage.warning('登录已失效，请重新登录')
      }
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(err)
  }
)

export default http
