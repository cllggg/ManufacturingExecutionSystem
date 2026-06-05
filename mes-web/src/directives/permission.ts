/**
 * 按钮级权限控制指令 v-permission
 *
 * 用法：
 *   <el-button v-permission="['workOrder:create']">新增</el-button>
 *   <el-button v-permission:disabled="['workOrder:delete']">删除</el-button>
 *
 * 权限来源：用户登录信息中的 permissions 列表（pinia / window.__PERMISSIONS__）
 * 已登录用户：无权限 → 隐藏 / 禁用
 * 未登录（无权限上下文）：放行（避免登录页等场景误伤）
 */
import type { App, Directive, DirectiveBinding } from 'vue'

type Value = string | string[] | undefined | null

const getUserPermissions = (): string[] => {
  // 1. 优先从 window 全局读取（应用启动时由 main.ts 注入）
  const w = (window as any)
  if (Array.isArray(w.__USER_PERMISSIONS__)) return w.__USER_PERMISSIONS__
  // 2. 兜底：从 localStorage
  try {
    const raw = localStorage.getItem('mes:user:permissions')
    if (raw) {
      const arr = JSON.parse(raw)
      if (Array.isArray(arr)) return arr
    }
  } catch { /* ignore */ }
  return []
}

const hasPermission = (perm: string): boolean => {
  const list = getUserPermissions()
  // 已登录（有权限上下文） → 严格按列表匹配；空列表 = 零权限
  if (list.length === 0) {
    // 仅当全局真的没有登录态时才放行（兼容登录页/未登录首屏）
    const token = (typeof localStorage !== 'undefined') ? localStorage.getItem('token') : ''
    if (!token) return true
    return false
  }
  if (list.includes('*:*:*')) return true
  if (list.includes(perm)) return true
  // 资源通配 workOrder:* 匹配 workOrder:create
  const [resource] = perm.split(':')
  if (resource && list.includes(`${resource}:*`)) return true
  return false
}

const check = (binding: DirectiveBinding<Value>): boolean => {
  const v = binding.value
  if (!v) return true
  const perms = Array.isArray(v) ? v : [v]
  return perms.some(p => hasPermission(p))
}

const directive: Directive = {
  mounted(el: HTMLElement, binding) {
    apply(el, binding)
  },
  updated(el: HTMLElement, binding) {
    apply(el, binding)
  }
}

const apply = (el: HTMLElement, binding: DirectiveBinding<Value>) => {
  const ok = check(binding)
  // 权限不足：默认 remove 元素，mode=disabled 时禁用
  const mode = (binding.arg as string) || 'remove'
  if (ok) {
    el.style.display = ''
    el.removeAttribute('disabled')
  } else if (mode === 'disabled') {
    el.setAttribute('disabled', 'true')
    el.classList.add('is-disabled')
    el.style.opacity = '0.5'
    el.style.pointerEvents = 'none'
    el.title = (el.title || '') + '（无权限）'
  } else {
    el.style.display = 'none'
  }
}

export const setupPermissionDirective = (app: App) => {
  app.directive('permission', directive)
}

// 工具方法：可在 JS 中手动判断
export const hasAnyPermission = (perm: Value) => {
  if (!perm) return true
  const perms = Array.isArray(perm) ? perm : [perm]
  return perms.some(p => hasPermission(p))
}
