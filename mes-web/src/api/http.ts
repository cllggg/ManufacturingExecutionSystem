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

// 防重复弹窗锁：避免多个并发请求同时触发登录过期/权限不足弹窗
let authDialogLocked = false

function showAuthDialog(type: 'expired' | 'forbidden') {
  if (authDialogLocked) return
  authDialogLocked = true
  const onClose = () => { authDialogLocked = false }

  if (type === 'forbidden') {
    ElMessageBox.alert(
      '您当前角色没有执行该操作的权限',
      '权限不足',
      { type: 'warning', confirmButtonText: '我知道了' }
    ).then(onClose).catch(onClose)
  } else {
    ElMessageBox.confirm('登录状态已失效，是否重新登录？', '登录已过期', {
      type: 'warning',
      confirmButtonText: '重新登录',
      cancelButtonText: '取消',
      closeOnClickModal: false
    }).then(() => {
      authDialogLocked = false
      userStore.clear()
      if (router.currentRoute.value.name !== 'Login') {
        router.push({ name: 'Login', query: { redirect: router.currentRoute.value.fullPath } })
      }
    }).catch(() => {
      authDialogLocked = false
      userStore.clear()
      if (router.currentRoute.value.name !== 'Login') {
        router.push({ name: 'Login' })
      }
    })
  }
}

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
        showAuthDialog('forbidden')
        return Promise.reject(new Error(res.message || 'forbidden'))
      }
      ElMessage.error(res.message || '请求失败')
      if (res.code === 10005) {
        showAuthDialog('expired')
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
      showAuthDialog('expired')
      return Promise.reject(error)
    }
    ElMessage.error(error?.response?.data?.message || error.message || '网络异常')
    return Promise.reject(error)
  }
)

export default http