import axios from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResult } from '@/types/api'
import { clearToken, getToken } from './auth'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
})

service.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.token = token
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    const payload = response.data as ApiResult
    if (payload && payload.code === 1) {
      return payload.data as never
    }
    const message = payload?.msg || '操作失败，请稍后重试'
    ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      clearToken()
      ElMessage.error('登录已过期，请重新登录')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    } else if (status === 403) {
      ElMessage.error('无权限访问该资源')
    } else {
      const message = error.response?.data?.msg || '网络异常，请稍后重试'
      ElMessage.error(message)
    }
    return Promise.reject(error)
  },
)

export const http = {
  get<T>(url: string, params?: object) {
    return service.get<unknown, T>(url, { params })
  },
  post<T>(url: string, data?: unknown) {
    return service.post<unknown, T>(url, data)
  },
  put<T>(url: string, data?: unknown, params?: object) {
    return service.put<unknown, T>(url, data, { params })
  },
  del<T>(url: string, data?: unknown) {
    return service.delete<unknown, T>(url, { data })
  },
}

export default service
