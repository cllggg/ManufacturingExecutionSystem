/**
 * 业务事件总线（与 WebSocket 解耦）
 *  - WS 层只负责把 raw 消息 push 到这里
 *  - 各业务页面按需订阅事件做局部刷新 / 弹窗 / Toast
 *  - 业务代码不再直接 import wsClient
 *
 * 事件名：
 *  - workOrder:statusChanged  工单状态变更
 *  - workOrder:progressUpdated 报工后进度变化
 *  - exception:reported        新异常上报
 *  - exception:timeout         异常超时
 *  - report:submitted          报工提交
 *  - dashboard:refresh         看板需要刷新（粗粒度）
 */
import { ref, onMounted, onUnmounted } from 'vue'
import type { WsMessage } from './websocket'

export type BusinessEvent =
  | 'workOrder:statusChanged'
  | 'workOrder:progressUpdated'
  | 'exception:reported'
  | 'exception:timeout'
  | 'report:submitted'
  | 'dashboard:refresh'

export interface EventPayloadMap {
  'workOrder:statusChanged': { workOrderNo: string; status: string; timestamp: string }
  'workOrder:progressUpdated': { workOrderNo: string; reportedQty: number; planQty: number }
  'exception:reported': { exceptionNo: string; level: string; description: string }
  'exception:timeout': { count: number; timestamp: string }
  'report:submitted': { workOrderNo: string; reportQty: number; goodQty: number; defectQty: number; operator: string }
  'dashboard:refresh': { reason: string }
}

type Handler<E extends BusinessEvent> = (payload: EventPayloadMap[E]) => void

class EventBus {
  private handlers = new Map<BusinessEvent, Set<Handler<any>>>()
  /** 最近的事件时间戳，供新订阅者拿"上次以来"的增量 */
  private recentCounts = ref({ statusChanged: 0, progressUpdated: 0, exceptionReported: 0 })

  on<E extends BusinessEvent>(event: E, handler: Handler<E>): () => void {
    if (!this.handlers.has(event)) this.handlers.set(event, new Set())
    this.handlers.get(event)!.add(handler)
    return () => { this.handlers.get(event)?.delete(handler) }
  }

  emit<E extends BusinessEvent>(event: E, payload: EventPayloadMap[E]) {
    this.handlers.get(event)?.forEach(h => { try { h(payload) } catch (e) { console.warn('[EventBus]', event, e) } })
  }

  /** 从 WS 消息转换为业务事件（业务层不再直接关心 WS 协议） */
  fromWs(msg: WsMessage) {
    switch (msg.type) {
      case 'WORK_ORDER_STATUS':
        this.emit('workOrder:statusChanged', {
          workOrderNo: msg.workOrderNo || '',
          status: msg.status || '',
          timestamp: msg.timestamp || new Date().toISOString()
        })
        this.recentCounts.value.statusChanged++
        this.emit('dashboard:refresh', { reason: 'workOrderStatus' })
        break
      case 'REPORT_SUBMITTED':
        this.emit('report:submitted', {
          workOrderNo: msg.workOrderNo || '',
          reportQty: msg.reportQty || 0,
          goodQty: msg.goodQty || 0,
          defectQty: msg.defectQty || 0,
          operator: msg.operator || ''
        })
        this.emit('workOrder:progressUpdated', {
          workOrderNo: msg.workOrderNo || '',
          reportedQty: msg.reportQty || 0,
          planQty: 0
        })
        this.recentCounts.value.progressUpdated++
        this.emit('dashboard:refresh', { reason: 'reportSubmitted' })
        break
      case 'EXCEPTION_REPORTED':
        this.emit('exception:reported', {
          exceptionNo: msg.exceptionNo || '',
          level: msg.level || '',
          description: msg.description || ''
        })
        this.recentCounts.value.exceptionReported++
        this.emit('dashboard:refresh', { reason: 'exceptionReported' })
        break
      case 'EXCEPTION_TIMEOUT':
        this.emit('exception:timeout', {
          count: msg.count || 0,
          timestamp: msg.timestamp || new Date().toISOString()
        })
        this.emit('dashboard:refresh', { reason: 'exceptionTimeout' })
        break
    }
  }

  getRecentCounts() { return this.recentCounts }
}

export const eventBus = new EventBus()

/** 在 Vue 组件中订阅，自动在 unmount 时取消 */
export const useBusinessEvent = <E extends BusinessEvent>(event: E, handler: Handler<E>) => {
  let unsub: (() => void) | null = null
  onMounted(() => { unsub = eventBus.on(event, handler) })
  onUnmounted(() => { unsub?.() })
}
