/**
 * 全局通知中心
 *  - 维护最近 50 条业务通知
 *  - 持久化到 localStorage
 *  - 提供未读计数、markAllRead、clear 等
 */
import { ref, computed, watch } from 'vue'
import type { WsMessage } from './websocket'

export interface NotificationItem {
  id: string
  type: string
  title: string
  message: string
  level: 'info' | 'success' | 'warning' | 'error'
  timestamp: number
  read: boolean
  raw?: any
}

const STORAGE_KEY = 'mes:notifications'
const MAX_KEEP = 50

const load = (): NotificationItem[] => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const arr = JSON.parse(raw)
      if (Array.isArray(arr)) return arr
    }
  } catch { /* ignore */ }
  return []
}

const save = (arr: NotificationItem[]) => {
  try { localStorage.setItem(STORAGE_KEY, JSON.stringify(arr)) } catch { /* ignore */ }
}

const items = ref<NotificationItem[]>(load())
const drawerVisible = ref(false)

const unreadCount = computed(() => items.value.filter(i => !i.read).length)

const persist = () => save(items.value)

const toLevel = (t: string): NotificationItem['level'] => {
  if (t === 'EXCEPTION_TIMEOUT') return 'warning'
  if (t === 'EXCEPTION_REPORTED') return 'error'
  if (t === 'REPORT_SUBMITTED') return 'success'
  return 'info'
}

const toTitle = (t: string): string => {
  return ({
    EXCEPTION_TIMEOUT: '异常超时提醒',
    EXCEPTION_REPORTED: '异常上报',
    REPORT_SUBMITTED: '报工完成',
    WORK_ORDER_STATUS: '工单状态变更'
  } as any)[t] || '系统消息'
}

const buildMessage = (msg: WsMessage): string => {
  if (msg.type === 'EXCEPTION_TIMEOUT') return `${msg.count ?? 0} 个异常已超时未处理`
  if (msg.type === 'EXCEPTION_REPORTED') return `[${msg.level || ''}] ${msg.description || msg.exceptionNo || '新异常'}`
  if (msg.type === 'REPORT_SUBMITTED') return `工单 ${msg.workOrderNo} 报工 ${msg.reportQty ?? 0} 件（合格 ${msg.goodQty ?? 0} / 不良 ${msg.defectQty ?? 0}）`
  if (msg.type === 'WORK_ORDER_STATUS') return `工单 ${msg.workOrderNo} 状态：${msg.status}`
  return JSON.stringify(msg)
}

/** 由 wsClient 或业务代码调用，把消息追加到中心 */
const push = (msg: WsMessage) => {
  if (!msg || !msg.type) return
  if (['PONG', 'HEARTBEAT'].includes(msg.type)) return
  const id = `${msg.type}-${(msg.timestamp || Date.now())}-${Math.random().toString(36).slice(2, 8)}`
  const item: NotificationItem = {
    id,
    type: msg.type,
    title: toTitle(msg.type),
    message: buildMessage(msg),
    level: toLevel(msg.type),
    timestamp: Number(msg.timestamp || Date.now()),
    read: false,
    raw: msg
  }
  items.value = [item, ...items.value].slice(0, MAX_KEEP)
  persist()
  return item
}

const markAllRead = () => {
  items.value = items.value.map(i => ({ ...i, read: true }))
  persist()
}

const markRead = (id: string) => {
  items.value = items.value.map(i => i.id === id ? { ...i, read: true } : i)
  persist()
}

const clear = () => {
  items.value = []
  persist()
}

const open = () => { drawerVisible.value = true; markAllRead() }
const close = () => { drawerVisible.value = false }

watch(items, persist, { deep: true })

export const useNotificationCenter = () => ({
  items,
  unreadCount,
  drawerVisible,
  push,
  markAllRead,
  markRead,
  clear,
  open,
  close
})
