import axios from 'axios'
import type { AxiosInstance, AxiosResponse } from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import router from '@/router'
import { userStore } from '@/store/user'

export interface R<T> {
  code: number
  message: string
  data: T
  traceId?: string
  timestamp: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  pageNo: number
  pageSize: number
  pages: number
}

const http: AxiosInstance = axios.create({
  baseURL: '/api/v1',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

http.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

http.interceptors.response.use(
  (response: AxiosResponse<R<any>>) => {
    const res = response.data
    // 静态资源 / 非 R 结构的响应直接放行
    if (!res || typeof res.code === 'undefined') return response
    if (res.code !== 0) {
      // 10004: 业务无权限；403: HTTP 无权限
      if (res.code === 10004) {
        ElMessageBox.alert(
          res.message || '您当前角色没有执行该操作的权限',
          '权限不足',
          { type: 'warning', confirmButtonText: '我知道了' }
        )
        return Promise.reject(new Error(res.message || 'forbidden'))
      }
      ElMessage.error(res.message || '请求失败')
      if (res.code === 10005) {
        // E3: 登录过期/未登录 - 友好提示
        ElMessageBox.confirm('登录状态已失效，是否重新登录？', '登录已过期', {
          type: 'warning',
          confirmButtonText: '重新登录',
          cancelButtonText: '取消',
          closeOnClickModal: false
        }).then(() => {
          userStore.clear()
          if (router.currentRoute.value.name !== 'Login') {
            router.push({ name: 'Login', query: { redirect: router.currentRoute.value.fullPath } })
          }
        }).catch(() => {
          userStore.clear()
          if (router.currentRoute.value.name !== 'Login') {
            router.push({ name: 'Login' })
          }
        })
      }
      return Promise.reject(new Error(res.message))
    }
    return response
  },
  (error) => {
    // 静默 404（favicon、source map 等）不弹错误
    if (error?.response?.status === 404) return Promise.reject(error)
    // E3: HTTP 401 - 业务未捕获到的 token 失效
    if (error?.response?.status === 401) {
      ElMessageBox.confirm('登录状态已失效或权限不足，是否重新登录？', '登录已过期', {
        type: 'warning',
        confirmButtonText: '重新登录',
        cancelButtonText: '取消',
        closeOnClickModal: false
      }).then(() => {
        userStore.clear()
        if (router.currentRoute.value.name !== 'Login') {
          router.push({ name: 'Login', query: { redirect: router.currentRoute.value.fullPath } })
        }
      }).catch(() => {
        userStore.clear()
        if (router.currentRoute.value.name !== 'Login') {
          router.push({ name: 'Login' })
        }
      })
      return Promise.reject(error)
    }
    ElMessage.error(error?.response?.data?.message || error.message || '网络异常')
    return Promise.reject(error)
  }
)

export default http