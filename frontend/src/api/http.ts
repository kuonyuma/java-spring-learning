import axios, { type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

const ACCESS_KEY = 'cb_access_token'
const REFRESH_KEY = 'cb_refresh_token'

export const tokenStorage = {
  getAccess: () => localStorage.getItem(ACCESS_KEY),
  getRefresh: () => localStorage.getItem(REFRESH_KEY),
  setTokens: (access: string, refresh?: string) => {
    localStorage.setItem(ACCESS_KEY, access)
    if (refresh) {
      localStorage.setItem(REFRESH_KEY, refresh)
    }
  },
  clear: () => {
    localStorage.removeItem(ACCESS_KEY)
    localStorage.removeItem(REFRESH_KEY)
  }
}

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

let refreshPromise: Promise<string | null> | null = null

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = tokenStorage.getAccess()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    // JWT 免密续期：捕获服务端临近过期静默下发的新令牌
    const refreshed = response.headers['x-refreshed-token']
    if (refreshed) {
      tokenStorage.setTokens(refreshed)
    }
    return response.data
  },
  async (error) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean }
    const status = error.response?.status
    const msg = error.response?.data?.message || '请求失败，请检查网络连接'

    // 若访问令牌过期且持有刷新令牌，自动尝试免密续期一次
    if (
      status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !originalRequest.url?.includes('/auth/login') &&
      !originalRequest.url?.includes('/auth/refresh') &&
      tokenStorage.getRefresh()
    ) {
      originalRequest._retry = true
      try {
        if (!refreshPromise) {
          refreshPromise = axios
            .post('/api/auth/refresh', { refreshToken: tokenStorage.getRefresh() })
            .then((res) => {
              const data = res.data?.data
              if (data?.accessToken) {
                tokenStorage.setTokens(data.accessToken, data.refreshToken)
                return data.accessToken as string
              }
              return null
            })
            .catch(() => {
              tokenStorage.clear()
              return null
            })
            .finally(() => {
              refreshPromise = null
            })
        }
        const newAccess = await refreshPromise
        if (newAccess) {
          originalRequest.headers.Authorization = `Bearer ${newAccess}`
          return http(originalRequest)
        }
      } catch {
        tokenStorage.clear()
      }
    }

    if (status === 401 && !originalRequest?.url?.includes('/auth/login')) {
      tokenStorage.clear()
    }
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default http
