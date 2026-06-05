/**
 * 27: 网络状态组合式
 *  - 综合浏览器 online/offline 事件 + WebSocket 实际状态
 *  - 暴露 isOnline / wsOnline / 状态变化事件
 *  - 业务页面用 v-offline 指令 / useNetworkStatus() 即可
 */
import { computed, ref } from 'vue'
import { wsClient, type WsStatus } from './websocket'
import type { Directive } from 'vue'

const browserOnline = ref(typeof navigator === 'undefined' ? true : navigator.onLine)
const wsStatus = ref<WsStatus>(wsClient.isConnected() ? 'connected' : 'disconnected')
const listeners: Set<() => void> = new Set()

const onBrowserOnline = () => { browserOnline.value = true; notify() }
const onBrowserOffline = () => { browserOnline.value = false; notify() }
let unsubWs: (() => void) | null = null

const notify = () => { listeners.forEach(l => { try { l() } catch {} }) }

if (typeof window !== 'undefined') {
  window.addEventListener('online', onBrowserOnline)
  window.addEventListener('offline', onBrowserOffline)
  unsubWs = wsClient.subscribeStatus((s: WsStatus) => { wsStatus.value = s; notify() })
}
// 持有引用，避免被 GC
void unsubWs

export const useNetworkStatus = () => {
  const isOnline = computed(() => browserOnline.value)
  /** 浏览器在线 + WS 已连 */
  const isFullOnline = computed(() => browserOnline.value && wsStatus.value === 'connected')
  /** 浏览器在线但 WS 掉线（半离线：HTTP 能用但实时失效） */
  const isDegraded = computed(() => browserOnline.value && wsStatus.value !== 'connected')
  const statusText = computed(() => {
    if (!browserOnline.value) return '浏览器离线'
    if (wsStatus.value === 'connected') return '在线'
    if (wsStatus.value === 'reconnecting') return '实时连接重连中…'
    if (wsStatus.value === 'connecting') return '正在连接…'
    return '实时连接已断开'
  })
  const statusType = computed<'success' | 'warning' | 'danger' | 'info'>(() => {
    if (!browserOnline.value) return 'danger'
    if (wsStatus.value === 'connected') return 'success'
    if (wsStatus.value === 'reconnecting' || wsStatus.value === 'connecting') return 'warning'
    return 'danger'
  })
  const onChange = (cb: () => void) => { listeners.add(cb); return () => { listeners.delete(cb) } }
  return { isOnline, isFullOnline, isDegraded, statusText, statusType, wsStatus, onChange }
}

/** 27: 离线置灰指令 — v-offline 或 v-offline="'提交后请稍候'" */
export const offlineDirective: Directive<HTMLElement, boolean | string> = {
  mounted(el) {
    el.dataset.mesOfflineBak = el.getAttribute('title') || ''
  },
  updated(el, binding) {
    const offline = !browserOnline.value || wsStatus.value !== 'connected'
    if (binding.value === false) {
      el.removeAttribute('disabled')
      el.classList.remove('is-offline-disabled')
      el.removeAttribute('title')
      return
    }
    if (offline) {
      el.setAttribute('disabled', 'disabled')
      el.classList.add('is-offline-disabled')
      const tip = typeof binding.value === 'string' && binding.value
        ? binding.value
        : '网络异常，恢复后操作将自动放行'
      el.setAttribute('title', tip)
    } else {
      el.removeAttribute('disabled')
      el.classList.remove('is-offline-disabled')
      el.removeAttribute('title')
    }
  }
}

