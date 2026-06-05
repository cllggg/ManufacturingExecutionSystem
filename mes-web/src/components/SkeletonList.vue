<template>
  <div class="skeleton-list" :class="{ 'is-card': variant === 'card' }">
    <div v-for="i in count" :key="i" class="skel-item">
      <div class="skel-bar skel-bar-lg" :style="{ width: titleWidth }" />
      <div class="skel-bar" :style="{ width: descWidth(i) }" />
      <div v-if="variant === 'card'" class="skel-bar skel-bar-sm" :style="{ width: '40%' }" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{
  /** 渲染条数 */
  count?: number
  /** 视觉变体：list(默认) / card */
  variant?: 'list' | 'card'
  /** 标题宽度，可指定具体值或区间 */
  titleWidth?: string
}>(), { count: 5, variant: 'list', titleWidth: '40%' })

// 制造"参差不齐"的描述行宽度，模拟真实数据
const descWidth = (i: number) => {
  const widths = ['60%', '75%', '50%', '80%', '45%', '70%', '55%']
  return widths[(i - 1) % widths.length]
}
</script>

<style scoped>
.skeleton-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 4px 0;
}
.skeleton-list.is-card {
  gap: 12px;
}
.skel-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 14px;
  border-radius: 6px;
  background: var(--bg-tag-plain);
}
.skel-list .skel-item { background: transparent; padding: 0; }
.skel-bar {
  height: 12px;
  border-radius: 4px;
  background: linear-gradient(90deg,
    var(--bg-tag-plain) 0%,
    var(--bg-card-hover) 50%,
    var(--bg-tag-plain) 100%);
  background-size: 200% 100%;
  animation: shimmer 1.4s ease-in-out infinite;
}
.skel-bar-lg { height: 16px; }
.skel-bar-sm { height: 10px; }
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
</style>
