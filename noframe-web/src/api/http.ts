import axios, { type AxiosRequestConfig } from 'axios'

export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  pageSize: number
  pages: number
}

const client = axios.create({
  baseURL: '/api/v1',
  timeout: 20000,
})

client.interceptors.request.use((config) => {
  const token = localStorage.getItem('noframe_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

client.interceptors.response.use(
  (response) => response,
  (error) => {
    const message = error?.response?.data?.message || error?.message || '网络请求失败'
    if (error?.response?.status === 401) {
      localStorage.removeItem('noframe_token')
      localStorage.removeItem('noframe_user')
      const protectedPage = ['/studio', '/chat', '/notifications', '/profile', '/me', '/friends']
        .some((path) => location.pathname.startsWith(path))
      if (protectedPage && !location.pathname.startsWith('/login')) {
        location.href = `/login?redirect=${encodeURIComponent(location.pathname + location.search)}`
      }
    }
    return Promise.reject(new Error(message))
  },
)

export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const { data } = await client.request<ApiResult<T>>(config)
  if (data.code !== 200) {
    throw new Error(data.message || '请求失败')
  }
  return data.data
}

export default client
