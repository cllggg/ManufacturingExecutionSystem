/**
 * 看板/列表的"数据视图范围"
 *   - all : 全部数据（管理员/经理/班组长可切换）
 *   - team: 本班/本产线数据（基于 userStore.teamId / lineId）
 *   - self: 仅本人相关（基于 userStore.employeeId）
 *
 * 规则：
 *   - dataScope=self  → 固定为 self，不可切换
 *   - dataScope=team  → 默认 team，可切到 self，不可切到 all
 *   - dataScope=all   → 任意切换
 *
 * 该 composable 是单例：Layout 顶部的切换器会写入，所有页面实时响应。
 */
import { computed, ref, watch } from 'vue'
import { userStore } from '../store/user'

export type ViewScope = 'all' | 'team' | 'self'

const STORAGE_KEY = 'mes:viewScope'
const ALLOWED: ViewScope[] = ['all', 'team', 'self']

const _scope = ref<ViewScope>(((typeof localStorage !== 'undefined') && (localStorage.getItem(STORAGE_KEY) as ViewScope)) || 'team')

// 当 dataScope 比当前选择更严格时，自动收紧
const _clamp = (s: ViewScope) => {
  const ds = userStore.current?.dataScope || 'all'
  if (ds === 'self') return 'self'
  if (ds === 'team' && s === 'all') return 'team'
  return s
}

if (typeof window !== 'undefined') {
  watch(_scope, (v) => {
    const safe = ALLOWED.includes(v) ? v : 'team'
    localStorage.setItem(STORAGE_KEY, safe)
  }, { immediate: true })
}

export const useViewScope = () => {
  /** 角色能选择的 scope 集合（用于切换器显隐） */
  const allowedScopes = computed<ViewScope[]>(() => {
    const ds = userStore.current?.dataScope || 'all'
    if (ds === 'self') return ['self']
    if (ds === 'team') return ['self', 'team']
    return ['self', 'team', 'all']
  })

  const scope = computed<ViewScope>(() => _clamp(_scope.value))

  const setScope = (s: ViewScope) => {
    if (!ALLOWED.includes(s)) return
    _scope.value = s
  }

  /** 供 API 使用的参数：根据 scope 加上 employeeId/teamId/lineId 透传 */
  const apiParams = computed<Record<string, any>>(() => {
    const u = userStore.current
    if (!u) return {}
    if (scope.value === 'self') {
      return { employeeId: u.employeeId, assignee: u.userId }
    }
    if (scope.value === 'team') {
      return { teamId: u.teamId, lineId: u.lineId }
    }
    return {}
  })

  const scopeLabel = computed(() => ({
    all: '全部',
    team: '本班/本线',
    self: '仅我'
  }[scope.value]))

  return { scope, setScope, allowedScopes, apiParams, scopeLabel }
}
