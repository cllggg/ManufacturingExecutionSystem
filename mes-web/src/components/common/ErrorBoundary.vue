<template>
  <div class="error-boundary-host">
    <div v-if="error" class="error-boundary">
      <div class="error-boundary-inner">
        <el-icon :size="48" class="error-icon"><WarningFilled /></el-icon>
        <h2 class="error-title">页面异常</h2>
        <p class="error-desc">{{ error.message || '当前页面发生了未知错误，请尝试刷新或返回首页。' }}</p>
        <div class="error-actions">
          <el-button type="primary" @click="retry">重试</el-button>
          <el-button @click="goHome">返回首页</el-button>
        </div>
        <details v-if="error.stack" class="error-details">
          <summary>错误详情</summary>
          <pre>{{ error.stack }}</pre>
        </details>
      </div>
    </div>
    <slot v-else />
  </div>
</template>

<script setup lang="ts">
import { ref, onErrorCaptured } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const error = ref<Error | null>(null)

onErrorCaptured((err: Error) => {
  error.value = err
  console.error('[ErrorBoundary] 捕获到组件异常:', err)
  return false // 阻止错误继续向上传播
})

function retry() {
  error.value = null
}

function goHome() {
  error.value = null
  router.push('/')
}
</script>

<style scoped>
.error-boundary {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  padding: 40px;
  background: var(--bg-page);
}
.error-boundary-inner {
  text-align: center;
  max-width: 480px;
}
.error-icon {
  color: var(--color-warning, #e6a23c);
  margin-bottom: 16px;
}
.error-title {
  font-size: 20px;
  color: var(--text-primary);
  margin: 0 0 8px;
}
.error-desc {
  font-size: 14px;
  color: var(--text-secondary);
  margin: 0 0 24px;
  line-height: 1.6;
}
.error-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}
.error-details {
  margin-top: 24px;
  text-align: left;
  max-height: 200px;
  overflow: auto;
  background: rgba(0, 0, 0, 0.04);
  border-radius: 6px;
  padding: 12px;
}
.error-details summary {
  cursor: pointer;
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
.error-details pre {
  font-size: 11px;
  color: var(--text-secondary);
  white-space: pre-wrap;
  word-break: break-all;
  margin: 0;
}
</style>