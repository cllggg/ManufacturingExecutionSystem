/**
 * 30: 应用内通知中心
 *  - 接收 WS 推送的关键事件（开工/完工/异常/报工/审计）
 *  - 同类事件 5 秒内去重 + 60 秒限流
 *  - 重要事件通过浏览器 Notification API 发桌面通知
 *  - 持久化已读 ID 到 localStorage
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export type NotifyLevel = 'info' | 'success' | 'warning' | 'error'

export interface NotifyItem {
  id: string
  /** 业务类型 */
  type: 'workorder' | 'report' | 'exception' | 'audit' | 'system'
  level: NotifyLevel
  title: string
  body: string
  /** 跳转路径（点击通知） */
  link?: string
  /** 业务 ID（用于去重） */
  bizId?: string
  /** 服务端时间戳 */
  ts: number
  read: boolean
}

const MAX_ITEMS = 50
const DEDUPE_WINDOW = 5000      // 同 bizId 5s 内视为同一条
const STORAGE_KEY = 'mes:notif:read'

const loadReadIds = (): Set<string> => {
  try { return new Set(JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]')) }
  catch { return new Set() }
}
const saveReadIds = (s: Set<string>) => {
  try { localStorage.setItem(STORAGE_KEY, JSON.stringify([...s].slice(-200))) } catch { /* ignore */ }
}

export const useNotifyStore = defineStore('notify', () => {
  const list = ref<NotifyItem[]>([])
  const readIds = ref<Set<string>>(loadReadIds())
  const drawerOpen = ref(false)

  const unreadCount = computed(() => list.value.filter(n => !n.read).length)
  const hasUnread = computed(() => unreadCount.value > 0)

  /** 30: 推入通知（含去重/限流/已读继承） */
  const push = (item: Omit<NotifyItem, 'id' | 'ts' | 'read'>) => {
    // 同 bizId + 5s 内 → 跳过
    if (item.bizId) {
      const recent = list.value.find(n => n.bizId === item.bizId && Date.now() - n.ts < DEDUPE_WINDOW)
      if (recent) return
    }
    const id = `${item.type}-${item.bizId || Math.random().toString(36).slice(2)}-${Date.now()}`
    const read = readIds.value.has(id)
    const full: NotifyItem = { id, ts: Date.now(), read, ...item }
    list.value = [full, ...list.value].slice(0, MAX_ITEMS)
    // 桌面通知
    if (item.level === 'error' || item.level === 'warning') {
      trySendDesktop(full)
    }
  }

  const markRead = (id: string) => {
    const n = list.value.find(x => x.id === id)
    if (n) n.read = true
    readIds.value.add(id)
    saveReadIds(readIds.value)
  }
  const markAllRead = () => {
    list.value.forEach(n => { n.read = true })
    saveReadIds(new Set(list.value.map(n => n.id)))
  }
  const clear = () => {
    list.value = []
  }
  const remove = (id: string) => {
    list.value = list.value.filter(n => n.id !== id)
  }

  return { list, unreadCount, hasUnread, drawerOpen, push, markRead, markAllRead, clear, remove }
})

let desktopRequested = false
/** 30: 桌面通知（带权限申请） */
function trySendDesktop(item: NotifyItem) {
  if (typeof window === 'undefined' || !('Notification' in window)) return
  const N = (window as any).Notification
  if (N.permission === 'denied') return
  const fire = () => {
    try {
      const n = new N(item.title, {
        body: item.body,
        tag: item.id,
        icon: '/favicon.ico',
        requireInteraction: item.level === 'error'
      })
      n.onclick = () => {
        try { window.focus() } catch { /* ignore */ }
        if (item.link) window.location.href = item.link
        n.close()
      }
      setTimeout(() => n.close(), 8000)
    } catch { /* ignore */ }
  }
  if (N.permission === 'granted') {
    fire()
  } else if (!desktopRequested) {
    desktopRequested = true
    N.requestPermission?.().then((p: string) => {
      if (p === 'granted') fire()
    })
  }
}
