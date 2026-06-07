/**
 * 全局 WebSocket 客户端
 * 设计文档 §3.5.2 实时通信
 *
 * 消息类型：
 *  - EXCEPTION_TIMEOUT   异常超时
 *  - EXCEPTION_REPORTED  异常上报
 *  - REPORT_SUBMITTED    报工提交
 *  - WORK_ORDER_STATUS   工单状态变更
 *  - HEARTBEAT           心跳（pong）
 */
import { ElNotification } from 'element-plus'
import { useNotificationCenter } from './notification-center'
import { eventBus } from './event-bus'

export type WsMessageType =
  | 'EXCEPTION_TIMEOUT'
  | 'EXCEPTION_REPORTED'
  | 'REPORT_SUBMITTED'
  | 'WORK_ORDER_STATUS'
  | 'HEARTBEAT'
  | 'PONG'
  | string

export interface WsMessage {
  type: WsMessageType
  count?: number
  workOrderNo?: string
  status?: string
  exceptionNo?: string
  level?: string
  description?: string
  operator?: string
  reportQty?: number
  goodQty?: number
  defectQty?: number
  timestamp?: string
  [key: string]: any
}

type Listener = (msg: WsMessage) => void
type StatusListener = (status: WsStatus) => void

export type WsStatus = 'connecting' | 'connected' | 'disconnected' | 'reconnecting' | 'closed'

class WsClient {
  private ws: WebSocket | null = null
  private url: string
  private listeners: Set<Listener> = new Set()
  private statusListeners: Set<StatusListener> = new Set()
  private retryTimer: any = null
  private heartbeatTimer: any = null
  private connected = false
  private reconnectDelay = 3000
  private maxDelay = 30000
  private silent = true // 关闭时静默
  private retryCount = 0

  constructor() {
    const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
    this.url = `${protocol}//${location.host}/ws/notify`
  }

  isConnected() { return this.connected }

  private setStatus(s: WsStatus) {
    this.statusListeners.forEach(l => { try { l(s) } catch { /* ignore */ } })
  }

  /** B2: 拼接 token 到 URL Query，供后端 JwtHandshakeInterceptor 校验 */
  private buildUrl(): string {
    let token = ''
    try {
      // 优先与 userStore.set() 写入的位置一致：localStorage 'token'
      token = localStorage.getItem('token') || ''
      if (!token) {
        // 兼容旧 key：mes:auth（结构化对象）
        const raw = localStorage.getItem('mes:auth')
        if (raw) {
          const parsed = JSON.parse(raw)
          token = parsed?.token || parsed?.accessToken || ''
        }
      }
    } catch { /* ignore */ }
    return token ? `${this.url}?token=${encodeURIComponent(token)}` : this.url
  }

  connect() {
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) return
    this.setStatus(this.retryCount > 0 ? 'reconnecting' : 'connecting')
    try {
      this.ws = new WebSocket(this.buildUrl())
    } catch {
      this.setStatus('disconnected')
      this.scheduleReconnect()
      return
    }

    this.ws.onopen = () => {
      this.connected = true
      this.reconnectDelay = 3000
      this.retryCount = 0
      this.setStatus('connected')
      this.startHeartbeat()
    }

    this.ws.onmessage = (evt) => {
      try {
        const msg: WsMessage = JSON.parse(evt.data)
        this.dispatch(msg)
      } catch {
        /* ignore */
      }
    }

    this.ws.onerror = () => {
      this.connected = false
      this.setStatus('disconnected')
    }

    this.ws.onclose = () => {
      this.connected = false
      this.stopHeartbeat()
      this.setStatus('disconnected')
      this.scheduleReconnect()
    }
  }

  disconnect() {
    this.silent = true
    this.stopHeartbeat()
    if (this.retryTimer) { clearTimeout(this.retryTimer); this.retryTimer = null }
    if (this.ws) { this.ws.close(); this.ws = null }
    this.connected = false
    this.setStatus('closed')
  }

  subscribe(listener: Listener): () => void {
    this.listeners.add(listener)
    return () => { this.listeners.delete(listener) }
  }

  /** 19: 订阅连接状态变化 */
  subscribeStatus(listener: StatusListener): () => void {
    this.statusListeners.add(listener)
    return () => { this.statusListeners.delete(listener) }
  }

  send(data: any) {
    if (this.ws?.readyState === WebSocket.OPEN) {
      this.ws.send(typeof data === 'string' ? data : JSON.stringify(data))
    }
  }

  private dispatch(msg: WsMessage) {
    // 写入通知中心
    try { useNotificationCenter().push(msg) } catch { /* ignore */ }
    // 触发监听器
    this.listeners.forEach(l => { try { l(msg) } catch { /* ignore */ } })
    // 系统级通知（仅业务消息）
    this.systemNotify(msg)
  }

  private systemNotify(msg: WsMessage) {
    switch (msg.type) {
      case 'EXCEPTION_TIMEOUT':
        ElNotification({
          title: '异常超时提醒',
          message: `${msg.count ?? 0} 个异常已超时未处理，请尽快处理`,
          type: 'warning',
          duration: 6000
        })
        break
      case 'EXCEPTION_REPORTED':
        ElNotification({
          title: `新异常上报 [${msg.level || ''}]`,
          message: msg.description || `异常单号 ${msg.exceptionNo}`,
          type: 'error',
          duration: 8000
        })
        break
      case 'REPORT_SUBMITTED':
        ElNotification({
          title: '报工完成',
          message: `工单 ${msg.workOrderNo} 报工 ${msg.reportQty} 件（合格 ${msg.goodQty} / 不良 ${msg.defectQty}）`,
          type: 'success',
          duration: 4000
        })
        break
      case 'WORK_ORDER_STATUS':
        // 可被应用层按需订阅；系统不弹窗避免噪音
        break
      default:
        break
    }
  }

  private startHeartbeat() {
    this.stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      if (this.ws?.readyState === WebSocket.OPEN) {
        this.send({ type: 'PING', timestamp: Date.now() })
      }
    }, 30000)
  }

  private stopHeartbeat() {
    if (this.heartbeatTimer) { clearInterval(this.heartbeatTimer); this.heartbeatTimer = null }
  }

  private scheduleReconnect() {
    if (this.silent) return
    if (this.retryTimer) return
    this.retryCount++
    this.setStatus('reconnecting')
    this.retryTimer = setTimeout(() => {
      this.retryTimer = null
      this.reconnectDelay = Math.min(this.reconnectDelay * 1.5, this.maxDelay)
      this.connect()
    }, this.reconnectDelay)
  }
}

export const wsClient = new WsClient()
