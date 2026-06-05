/**
 * 32: 业务事件 → 应用内通知 桥接
 *  - 装上后自动把关键 WS 事件转成 NotifItem
 *  - 同类事件 store 内部 5s 去重 + 已读持久化
 */
import { onMounted, onUnmounted } from 'vue'
import { eventBus } from './event-bus'
import { useNotifyStore, type NotifyLevel, type NotifyItem } from '@/stores/notify'

const statusText: Record<string, string> = {
  released: '已下发', in_process: '生产中', paused: '已暂停',
  completed: '已完工', closed: '已关闭', cancelled: '已取消', draft: '草稿'
}
const levelText: Record<string, { label: string; level: NotifyLevel }> = {
  critical: { label: '严重', level: 'error' },
  high: { label: '高', level: 'error' },
  medium: { label: '中', level: 'warning' },
  low: { label: '低', level: 'info' }
}

const statusToLevel = (s: string): NotifyLevel => {
  if (s === 'completed' || s === 'released') return 'success'
  if (s === 'paused' || s === 'cancelled') return 'warning'
  return 'info'
}

let installed = false
let unsubs: (() => void)[] = []

/** 32: 安装桥接（应用启动时调用一次） */
export function installNotifyBridge() {
  if (installed) return
  installed = true
  const store = useNotifyStore()
  unsubs.push(eventBus.on('workOrder:statusChanged', (p) => {
    const level = statusToLevel(p.status)
    store.push({
      type: 'workorder',
      level,
      title: `工单 ${p.workOrderNo} 状态变更`,
      body: `状态变更为：${statusText[p.status] || p.status}`,
      bizId: `wo-status-${p.workOrderNo}-${p.status}`,
      link: `/work-orders?keyword=${encodeURIComponent(p.workOrderNo)}`
    })
  }))
  unsubs.push(eventBus.on('exception:reported', (p) => {
    const lt = levelText[p.level] || { label: p.level, level: 'warning' as NotifyLevel }
    store.push({
      type: 'exception',
      level: lt.level,
      title: `新异常上报 [${lt.label}]`,
      body: `${p.exceptionNo} · ${p.description || '（无描述）'}`,
      bizId: `ex-${p.exceptionNo}`,
      link: `/exceptions?keyword=${encodeURIComponent(p.exceptionNo)}`
    })
  }))
  unsubs.push(eventBus.on('exception:timeout', (p) => {
    store.push({
      type: 'exception',
      level: 'error',
      title: '异常处理超时告警',
      body: `当前有 ${p.count} 条异常超过 SLA 未处理，请尽快跟进`,
      bizId: `ex-timeout-${p.timestamp}`,
      link: '/exceptions?status=pending'
    })
  }))
  unsubs.push(eventBus.on('report:submitted', (p) => {
    store.push({
      type: 'report',
      level: 'success',
      title: `报工完成 ${p.workOrderNo}`,
      body: `${p.operator || '操作员'} 报工 ${p.reportQty} 件（良品 ${p.goodQty} / 不良 ${p.defectQty}）`,
      bizId: `rep-${p.workOrderNo}-${p.reportQty}`,
      link: `/reports?keyword=${encodeURIComponent(p.workOrderNo)}`
    })
  }))
}

export function uninstallNotifyBridge() {
  unsubs.forEach(u => { try { u() } catch { /* ignore */ } })
  unsubs = []
  installed = false
}

/** 在 Vue 组件中使用：onMounted 装、onUnmounted 卸 */
export const useNotifyBridge = () => {
  onMounted(installNotifyBridge)
  onUnmounted(() => { /* 保持全局挂载，不在组件卸载时移除 */ })
}

/** 直接构造一条通知（用于业务页面主动 push） */
export const pushNotify = (item: Omit<NotifyItem, 'id' | 'ts' | 'read'>) => {
  useNotifyStore().push(item)
}
