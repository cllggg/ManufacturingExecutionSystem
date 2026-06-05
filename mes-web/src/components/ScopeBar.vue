<template>
  <div class="scope-bar" v-if="visible">
    <el-icon class="sb-icon"><Aim /></el-icon>
    <span class="sb-text">
      当前数据范围：
      <el-tag size="small" :type="tagType" effect="dark" class="sb-tag">
        <el-icon style="vertical-align: -2px; margin-right: 2px;">
          <User v-if="scope === 'self'" />
          <Connection v-else-if="scope === 'team'" />
          <DataAnalysis v-else />
        </el-icon>
        {{ scopeLabel }}
      </el-tag>
      <span class="sb-hint">{{ scopeHint }}</span>
    </span>
    <el-divider direction="vertical" />
    <span class="sb-tip">
      <el-icon><InfoFilled /></el-icon>
      <span>如需切换数据范围，请使用顶部「视图切换」</span>
    </span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useViewScope } from '@/composables/useViewScope'
import { userStore } from '@/store/user'
import { Aim, User, Connection, DataAnalysis, InfoFilled } from '@element-plus/icons-vue'

const { scope, scopeLabel, apiParams } = useViewScope()

// dataScope=all 的人切到 self/team 时，提示更明确
const visible = computed(() => true) // 始终显示，让用户对当前范围有意识

const tagType = computed(() => ({ all: 'primary', team: 'success', self: 'warning' } as any)[scope.value] || '')

const scopeHint = computed(() => {
  const u = userStore.current
  if (scope.value === 'self') return '仅显示与我相关的数据'
  if (scope.value === 'team') {
    const line = u?.lineName || `产线#${u?.lineId || ''}`
    const team = u?.teamName || `班组#${u?.teamId || ''}`
    return `本班（${team}）/本线（${line}）数据`
  }
  return '全部数据（管理员/经理视角）'
})
</script>

<style scoped>
.scope-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  background: linear-gradient(90deg, rgba(64,158,255,0.06), rgba(64,158,255,0));
  border: 1px solid rgba(64, 158, 255, 0.18);
  border-radius: 6px;
  padding: 6px 12px;
  margin: 0 0 12px 0;
  font-size: 13px;
  color: var(--text-secondary);
}
.sb-icon { color: var(--color-primary); font-size: 16px; }
.sb-text { display: inline-flex; align-items: center; gap: 4px; }
.sb-tag { margin: 0 4px; }
.sb-hint { color: var(--text-secondary); margin-left: 4px; }
.sb-tip { display: inline-flex; align-items: center; gap: 4px; color: var(--text-secondary); font-size: 12px; }
</style>
