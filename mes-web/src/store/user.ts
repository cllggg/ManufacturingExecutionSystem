import http from '../api/http'
import { authApi, type LoginVO } from '../api/index'
import { wsClient } from '../utils/websocket'

/**
 * 用户信息（登录后驻留前端，含权限/角色/数据范围/员工上下文）
 * 持久化到 localStorage: mes:user
 */
export interface UserInfo {
  userId: number
  username: string
  realName: string
  avatar?: string
  roleCode: string
  roleName: string
  dataScope: 'all' | 'team' | 'self'
  roles: string[]
  permissions: string[]
  employeeId?: number
  teamId?: number
  lineId?: number
  tenantId?: string
}

const STORAGE_KEY = 'mes:user'

class UserStore {
  private state: UserInfo | null = null
  private listeners = new Set<() => void>()

  /** 启动时尝试从 localStorage 恢复；无效/过期状态自动清理 */
  bootstrap() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY)
      const token = localStorage.getItem('token')
      if (raw && token) {
        const u = JSON.parse(raw) as UserInfo
        // 数据完整性校验：缺少关键字段视为过期
        if (u && u.userId && u.username && u.roleCode && Array.isArray(u.permissions)) {
          this.state = u
        } else {
          this.clear()
        }
      } else if (raw || token) {
        // 数据不完整（被外部清理过一半），统一清掉
        this.clear()
      }
    } catch { this.clear() }
    return this.state
  }

  get current(): UserInfo | null { return this.state }

  get isLoggedIn(): boolean { return !!this.state }

  isAdmin() { return this.state?.roleCode === 'SYS_ADMIN' }

  /** 通配：SYS_ADMIN 直接 true；普通角色按 permCode 列表匹配 */
  has(perm: string): boolean {
    const list = this.state?.permissions || []
    if (list.length === 0) return false               // 收紧：未登录/无权限上下文不放行
    if (list.includes('*:*:*')) return true
    if (list.includes(perm)) return true
    const [resource] = perm.split(':')
    if (resource && list.includes(`${resource}:*`)) return true
    return false
  }

  /** 菜单可见性 = 资源通配（demo/workOrder:view 等） */
  hasMenu(menuCode: string): boolean {
    return this.has(menuCode) || this.has(`${menuCode}:view`) || this.has(`${menuCode}:*`)
  }

  hasAny(...perms: string[]): boolean { return perms.some(p => this.has(p)) }
  hasAll(...perms: string[]): boolean { return perms.every(p => this.has(p)) }

  /** 登录成功后调用：保存到 store + localStorage + 全局 window */
  set(login: LoginVO) {
    const u: UserInfo = {
      userId: login.userId,
      username: login.username,
      realName: login.realName,
      avatar: login.avatar,
      roleCode: login.roleCode,
      roleName: login.roleName,
      dataScope: login.dataScope,
      roles: login.roles || [],
      permissions: login.permissions || [],
      employeeId: login.employeeId,
      teamId: login.teamId,
      lineId: login.lineId,
      tenantId: login.tenantId
    }
    this.state = u
    localStorage.setItem(STORAGE_KEY, JSON.stringify(u))
    localStorage.setItem('token', login.token)
    localStorage.setItem('username', u.username)
    localStorage.setItem('realName', u.realName)
    ;(window as any).__USER_INFO__ = u
    ;(window as any).__USER_PERMISSIONS__ = u.permissions
    this.emit()
    // 登录成功后启动实时推送（避免在 main.ts 里无 token 时连不上反复重试）
    try { wsClient.connect() } catch { /* ignore */ }
  }

  clear() {
    this.state = null
    localStorage.removeItem(STORAGE_KEY)
    localStorage.removeItem('token')
    localStorage.removeItem('username')
    localStorage.removeItem('realName')
    ;(window as any).__USER_INFO__ = null
    ;(window as any).__USER_PERMISSIONS__ = []
    this.emit()
    // 登出时断开 WebSocket，避免凭据失效后还在重连
    try { wsClient.disconnect() } catch { /* ignore */ }
  }

  /** 主动登出 */
  async logout() {
    try { await http.post('/auth/logout', {}) } catch { /* ignore */ }
    this.clear()
  }

  /** 登录封装：调用 authApi.login 并写入 store */
  async login(username: string, password: string) {
    const res = await authApi.login({ username, password })
    this.set(res.data.data)
    return res.data.data
  }

  subscribe(fn: () => void) { this.listeners.add(fn); return () => this.listeners.delete(fn) }
  private emit() { this.listeners.forEach(fn => fn()) }
}

export const userStore = new UserStore()

/** 工具：按需带 token */
export const authHeader = () => ({ Authorization: 'Bearer ' + (localStorage.getItem('token') || '') })
