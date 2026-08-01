import axios from 'axios'
import { ElMessage } from 'element-plus'
import type { AxiosInstance, AxiosRequestConfig } from 'axios'
import { logger } from '@/utils/logger'
import { useAuthStore } from '@/stores/auth'
import { STORAGE_KEYS } from '@/constants'

const createAxiosInstance = (): AxiosInstance => {
  const instance = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
    timeout: 30000,
    headers: {
      'Content-Type': 'application/json'
    }
  })

  instance.interceptors.request.use(
    (config) => {
      const token = localStorage.getItem(STORAGE_KEYS.TOKEN)

      if (token) {
        config.headers.Authorization = `Bearer ${token}`
      }

      return config
    },
    (error) => {
      logger.error('请求拦截器错误:', error)
      return Promise.reject(error)
    }
  )

  instance.interceptors.response.use(
    (response) => {
      const { data } = response

      // 后端统一返回 ApiResponse<T>，此处解包直接返回 data.data（业务数据）
      // 失败响应在拦截器中 reject，调用方只需 try/catch
      if (data && typeof data === 'object' && 'success' in data) {
        if (!data.success) {
          return Promise.reject(new Error(data.message || '操作失败'))
        }
        return data.data
      }

      return response.data
    },
    (error) => {
      // 使用 axios.isAxiosError 做类型守护，避免 any
      if (axios.isAxiosError(error)) {
        const { response } = error

        if (response) {
          const { status, data } = response

          switch (status) {
            case 400:
              ElMessage.error(data?.message || '请求参数错误')
              break
            case 401: {
              // 登录接口的 401 表示账号或密码错误，而非会话过期：
              // 不弹"登录已过期"，也不清理本地凭证，由调用方展示具体错误信息
              const requestUrl = error.config?.url || ''
              if (!requestUrl.includes('/auth/login')) {
                ElMessage.error('登录已过期，请重新登录')
                // 调用 authStore.clearLocalAuth 同步清理前端状态 + 跳转登录页
                // 不调 logout()，因为 token 已失效，调后端会再返回 401 形成死循环
                const authStore = useAuthStore()
                authStore.clearLocalAuth()
              }
              break
            }
            case 403:
              ElMessage.error('权限不足，无法访问')
              break
            case 404:
              ElMessage.error('请求的资源不存在')
              break
            case 500:
              ElMessage.error('服务器内部错误')
              break
            case 502:
            case 503:
            case 504:
              ElMessage.error('服务暂时不可用，请稍后重试')
              break
            default:
              ElMessage.error(`请求错误 (${status}): ${data?.message || '未知错误'}`)
          }
        } else if (error.code === 'ECONNABORTED') {
          ElMessage.error('请求超时，请检查网络连接')
        } else if (error.message === 'Network Error') {
          ElMessage.error('网络错误，请检查网络连接')
        } else {
          ElMessage.error('请求失败，请稍后重试')
        }
      } else {
        ElMessage.error('请求失败，请稍后重试')
      }

      return Promise.reject(error)
    }
  )

  return instance
}

// 导出 axios实例
export const http = createAxiosInstance()

// 封装常用的 HTTP 方法 - 响应拦截器已解包，T 即业务数据类型
export const httpUtils = {
  get: <T = any>(url: string, config?: AxiosRequestConfig): Promise<T> => {
    return http.get(url, config)
  },

  post: <T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> => {
    return http.post(url, data, config)
  },

  put: <T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> => {
    return http.put(url, data, config)
  },

  delete: <T = any>(url: string, config?: AxiosRequestConfig): Promise<T> => {
    return http.delete(url, config)
  },

  patch: <T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> => {
    return http.patch(url, data, config)
  },

  upload: (url: string, file: File, onProgress?: (progress: number) => void): Promise<{ url: string }> => {
    const formData = new FormData()
    formData.append('file', file)

    return http.post(url, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      onUploadProgress: (progressEvent) => {
        if (onProgress && progressEvent.total) {
          const progress = Math.round((progressEvent.loaded * 100) / progressEvent.total)
          onProgress(progress)
        }
      }
    })
  }
}
