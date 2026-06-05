<template>
  <transition name="csb">
    <div v-if="visible" class="csb" :class="`csb-${status}`" role="status" aria-live="polite">
      <div class="csb-inner">
        <el-icon class="csb-icon" :class="{ 'is-spin': status === 'connecting' || status === 'reconnecting' }">
          <Loading v-if="status === 'connecting' || status === 'reconnecting'" />
          <WarningFilled v-else />
        </el-icon>
        <div class="csb-text">
          <strong>{{ titleText }}</strong>
          <span class="csb-sub">{{ subText }}</span>
        </div>
        <div class="csb-actions">
          <span v-if="status === 'reconnecting' && retryCount > 0" class="csb-retry-badge">
            第 {{ retryCount }} 次重试
          </span>
          <el-button
            v-if="status === 'disconnected'"
            size="small"
            type="warning"
            :loading="manualConnecting"
            @click="reconnect"
          >
            立即重连
          </el-button>
          <el-button
            v-else-if="status === 'reconnecting'"
            size="small"
            text
            @click="cancelReconnect"
          >
            取消重连
          </el-button>
          <el-button
            v-else
            size="small"
            text
            @click="dismiss"
          >
            知道了
          </el-button>
        </div>
      </div>
    </div>
  </transition>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { Loading, WarningFilled } from '@element-plus/icons-vue'
import { wsClient, type WsStatus } from '../utils/websocket'

const status = ref<WsStatus>('connected')
const retryCount = ref(0)
const manualConnecting = ref(false)
const dismissed = ref(false)
let unsub: (() => void) | null = null
let startTime = 0

const visible = computed(() => {
  if (dismissed.value) return false
  return status.value === 'disconnected' || status.value === 'reconnecting' || status.value === 'connecting'
})

const titleText = computed(() => {
  switch (status.value) {
    case 'disconnected': return '实时连接已断开'
    case 'reconnecting': return '正在重连…'
    case 'connecting': return '正在建立实时连接…'
    default: return ''
  }
})

const subText = computed(() => {
  switch (status.value) {
    case 'disconnected':
      return '部分功能（如实时通知、看板推送）暂不可用。点击「立即重连」尝试恢复。'
    case 'reconnecting':
      return startTime ? `已等待 ${elapsed.value} 秒 · 请勿关闭浏览器` : '请稍候'
    case 'connecting': return '首次连接中…'
    default: return ''
  }
})

const elapsed = ref(0)
let elapsedTimer: any = null

const reconnect = async () => {
  manualConnecting.value = true
  try {
    wsClient.disconnect()
    await new Promise(r => setTimeout(r, 200))
    wsClient.connect()
  } finally {
    setTimeout(() => { manualConnecting.value = false }, 1000)
  }
}

const cancelReconnect = () => {
  wsClient.disconnect()
  status.value = 'closed'
}

const dismiss = () => { dismissed.value = true }

const startElapsed = () => {
  if (elapsedTimer) return
  startTime = Date.now()
  elapsed.value = 0
  elapsedTimer = setInterval(() => {
    elapsed.value = Math.floor((Date.now() - startTime) / 1000)
  }, 1000)
}
const stopElapsed = () => {
  if (elapsedTimer) { clearInterval(elapsedTimer); elapsedTimer = null }
}

onMounted(() => {
  unsub = wsClient.subscribeStatus((s) => {
    const prev = status.value
    status.value = s
    if (s === 'reconnecting') {
      retryCount.value = retryCount.value + 1
      startElapsed()
    } else if (s === 'connected') {
      retryCount.value = 0
      stopElapsed()
      // 连接成功后自动隐藏
      setTimeout(() => { dismissed.value = false }, 0)
    } else if (s === 'disconnected') {
      startElapsed()
    } else if (s === 'closed') {
      stopElapsed()
    }
    // 用户手动 dismiss 后，只要成功连接一次就清掉 dismiss 状态
    if (s === 'connected' && prev !== 'connected') {
      setTimeout(() => { dismissed.value = false }, 100)
    }
  })
})

onUnmounted(() => {
  unsub?.()
  stopElapsed()
})
</script>

<style scoped>
.csb {
  position: sticky;
  top: 0;
  z-index: 2000;
  padding: 8px 16px;
  border-bottom: 1px solid transparent;
  font-size: 13px;
  backdrop-filter: blur(8px);
}
.csb-disconnected {
  background: linear-gradient(135deg, #fef0f0 0%, #fde2e2 100%);
  border-color: #fab6b6;
  color: #a73a3a;
}
.csb-reconnecting {
  background: linear-gradient(135deg, #fdf6ec 0%, #faecd0 100%);
  border-color: #f5d090;
  color: #8b5a00;
}
.csb-connecting {
  background: linear-gradient(135deg, #ecf5ff 0%, #d9ecff 100%);
  border-color: #b3d8ff;
  color: #1d4ed8;
}
.csb-inner {
  display: flex; align-items: center; gap: 12px;
  max-width: 1400px; margin: 0 auto;
}
.csb-icon { font-size: 18px; flex-shrink: 0; }
.csb-icon.is-spin { animation: spin 1.2s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.csb-text { flex: 1; display: flex; flex-direction: column; gap: 1px; }
.csb-text strong { font-size: 13px; font-weight: 600; }
.csb-sub { font-size: 11px; opacity: 0.8; }
.csb-actions { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
.csb-retry-badge {
  font-size: 11px;
  padding: 2px 8px;
  background: rgba(0, 0, 0, 0.08);
  border-radius: 10px;
}

/* 过渡动画 */
.csb-enter-active, .csb-leave-active { transition: all 0.25s ease; }
.csb-enter-from { opacity: 0; transform: translateY(-100%); }
.csb-leave-to { opacity: 0; transform: translateY(-100%); }

@media (max-width: 640px) {
  .csb { padding: 6px 10px; }
  .csb-sub { display: none; }
  .csb-retry-badge { display: none; }
}
</style>
