// 通用类型定义

export interface ApiResponse<T = any> {
  success: boolean
  message: string
  data: T
  timestamp: number
}

export interface PaginationParams {
  page: number
  size: number
}

export interface PaginationResult<T> {
  items: T[]
  total: number
  page: number
  size: number
  totalPages: number
}

export interface UploadFile {
  file: File
  url?: string
  progress?: number
  status?: 'uploading' | 'success' | 'error'
}

export interface NotificationOptions {
  title: string
  body: string
  icon?: string
  onClick?: () => void
}