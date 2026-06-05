<template>
  <div class="empty-state" :class="`es-${variant}`">
    <!-- 内置 SVG 插画（无需图片资源） -->
    <div class="es-illust" v-html="illustSvg" />

    <h3 class="es-title">{{ title }}</h3>
    <p class="es-desc">{{ desc }}</p>

    <div v-if="suggestions.length" class="es-suggestions">
      <div class="es-sug-label">
        <el-icon><InfoFilled /></el-icon>
        <span>您可以：</span>
      </div>
      <ul class="es-sug-list">
        <li v-for="(s, i) in suggestions" :key="i" @click="s.onClick?.()">
          <el-icon class="es-sug-icon"><Right /></el-icon>
          <span class="es-sug-text">{{ s.text }}</span>
          <el-tag v-if="s.tag" :type="s.tagType as any" size="small" effect="plain">{{ s.tag }}</el-tag>
        </li>
      </ul>
    </div>

    <div v-if="$slots.action" class="es-action">
      <slot name="action" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { InfoFilled, Right } from '@element-plus/icons-vue'

interface Suggestion { text: string; tag?: string; tagType?: 'primary' | 'success' | 'warning' | 'danger' | 'info'; onClick?: () => void }

const props = withDefaults(defineProps<{
  /** 业务场景：workorder / report / exception / search / data / error / permission */
  variant?: 'workorder' | 'report' | 'exception' | 'search' | 'data' | 'error' | 'permission' | 'network'
  title: string
  desc: string
  suggestions?: Suggestion[]
}>(), {
  variant: 'data',
  suggestions: () => []
})

const palette = {
  blue: ['#dbeafe', '#3b82f6'], green: ['#dcfce7', '#22c55e'],
  orange: ['#ffedd5', '#f97316'], red: ['#fee2e2', '#ef4444'],
  purple: ['#f3e8ff', '#a855f7'], gray: ['#f3f4f6', '#9ca3af']
}

const illustSvg = computed(() => {
  const colorKey = ({
    workorder: 'blue', report: 'green', exception: 'orange',
    search: 'gray', data: 'gray', error: 'red', permission: 'purple', network: 'red'
  } as any)[props.variant] || 'gray'
  const [bg, fg] = (palette as any)[colorKey]

  const kinds: any = {
    workorder: `<rect x="60" y="50" width="200" height="240" rx="16" fill="${bg}"/>
      <rect x="80" y="80" width="160" height="14" rx="3" fill="${fg}" opacity="0.5"/>
      <rect x="80" y="110" width="100" height="10" rx="3" fill="${fg}" opacity="0.3"/>
      <rect x="80" y="150" width="160" height="120" rx="8" fill="white" stroke="${fg}" stroke-width="2"/>
      <line x1="100" y1="180" x2="220" y2="180" stroke="${fg}" stroke-width="2"/>
      <line x1="100" y1="200" x2="180" y2="200" stroke="${fg}" stroke-width="2" opacity="0.5"/>
      <line x1="100" y1="220" x2="200" y2="220" stroke="${fg}" stroke-width="2" opacity="0.5"/>
      <line x1="100" y1="240" x2="160" y2="240" stroke="${fg}" stroke-width="2" opacity="0.5"/>`,
    report: `<rect x="60" y="80" width="180" height="180" rx="16" fill="${bg}"/>
      <rect x="80" y="100" width="140" height="100" rx="8" fill="white" stroke="${fg}" stroke-width="2"/>
      <rect x="90" y="115" width="50" height="6" rx="2" fill="${fg}"/>
      <rect x="90" y="130" width="80" height="6" rx="2" fill="${fg}" opacity="0.4"/>
      <rect x="90" y="150" width="60" height="6" rx="2" fill="${fg}" opacity="0.4"/>
      <rect x="100" y="220" width="100" height="14" rx="3" fill="${fg}"/>`,
    exception: `<circle cx="160" cy="160" r="100" fill="${bg}"/>
      <path d="M120 120 L160 220 L200 120" fill="white" stroke="${fg}" stroke-width="3"/>
      <line x1="160" y1="155" x2="160" y2="185" stroke="${fg}" stroke-width="4" stroke-linecap="round"/>
      <circle cx="160" cy="200" r="4" fill="${fg}"/>`,
    search: `<circle cx="135" cy="135" r="55" fill="white" stroke="${fg}" stroke-width="6"/>
      <line x1="178" y1="178" x2="220" y2="220" stroke="${fg}" stroke-width="8" stroke-linecap="round"/>
      <line x1="110" y1="135" x2="160" y2="135" stroke="${fg}" stroke-width="3" opacity="0.4"/>`,
    data: `<rect x="60" y="60" width="200" height="220" rx="16" fill="${bg}"/>
      <rect x="80" y="220" width="20" height="40" fill="${fg}" opacity="0.5" rx="2"/>
      <rect x="110" y="200" width="20" height="60" fill="${fg}" opacity="0.7" rx="2"/>
      <rect x="140" y="170" width="20" height="90" fill="${fg}" opacity="0.8" rx="2"/>
      <rect x="170" y="150" width="20" height="110" fill="${fg}" rx="2"/>
      <rect x="200" y="180" width="20" height="80" fill="${fg}" opacity="0.6" rx="2"/>`,
    error: `<circle cx="160" cy="160" r="100" fill="${bg}"/>
      <line x1="115" y1="115" x2="205" y2="205" stroke="${fg}" stroke-width="10" stroke-linecap="round"/>
      <line x1="205" y1="115" x2="115" y2="205" stroke="${fg}" stroke-width="10" stroke-linecap="round"/>`,
    permission: `<rect x="80" y="140" width="160" height="120" rx="12" fill="${bg}"/>
      <path d="M120 140 V110 a40 40 0 0 1 80 0 V140" fill="white" stroke="${fg}" stroke-width="6"/>
      <circle cx="160" cy="190" r="10" fill="${fg}"/>
      <rect x="155" y="200" width="10" height="22" rx="2" fill="${fg}"/>`,
    network: `<circle cx="160" cy="160" r="100" fill="${bg}"/>
      <path d="M100 130 Q160 100 220 130" stroke="${fg}" stroke-width="4" fill="none" opacity="0.5"/>
      <path d="M115 165 Q160 145 205 165" stroke="${fg}" stroke-width="4" fill="none" opacity="0.5"/>
      <line x1="100" y1="200" x2="220" y2="200" stroke="${fg}" stroke-width="4" stroke-linecap="round"/>
      <line x1="130" y1="180" x2="190" y2="220" stroke="${fg}" stroke-width="6" stroke-linecap="round"/>
      <line x1="190" y1="180" x2="130" y2="220" stroke="${fg}" stroke-width="6" stroke-linecap="round"/>`
  }
  return `<svg viewBox="0 0 320 320" xmlns="http://www.w3.org/2000/svg" class="es-svg">${kinds[props.variant] || kinds.data}</svg>`
})
</script>

<style scoped>
.empty-state {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding: 36px 20px; text-align: center;
  background: var(--bg-card); border-radius: 8px;
}
.es-illust { margin-bottom: 12px; opacity: 0.95; }
:deep(.es-svg) { width: 140px; height: 140px; }
.es-title { font-size: 16px; font-weight: 600; margin: 4px 0 8px; color: var(--text-primary); }
.es-desc { font-size: 13px; color: var(--text-secondary); max-width: 360px; line-height: 1.6; margin: 0 0 16px; }
.es-suggestions { width: 100%; max-width: 360px; background: var(--bg-tag-plain); border-radius: 8px; padding: 10px 14px; text-align: left; }
.es-sug-label { display: flex; align-items: center; gap: 4px; font-size: 12px; color: var(--text-secondary); margin-bottom: 6px; }
.es-sug-list { list-style: none; padding: 0; margin: 0; }
.es-sug-list li {
  display: flex; align-items: center; gap: 8px;
  padding: 6px 4px; border-radius: 4px; cursor: pointer;
  font-size: 13px; color: var(--text-regular);
  transition: background 0.15s;
}
.es-sug-list li:hover { background: var(--el-color-primary-light-9); color: var(--color-primary); }
.es-sug-icon { color: var(--text-placeholder); flex-shrink: 0; }
.es-sug-text { flex: 1; }
.es-action { margin-top: 12px; }
</style>
