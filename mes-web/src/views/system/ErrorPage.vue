<template>
  <div class="error-page" :class="`error-${type}`">
    <div class="bg-grid" />
    <div class="error-content">
      <div class="error-code">
        <span
          class="digit"
          v-for="(d, i) in digits"
          :key="i"
          :style="{ animationDelay: `${i * 0.15}s` }"
        >{{ d }}</span>
        <span class="scan-line" />
      </div>
      <h2 class="error-title">
        {{ title }}
        <span class="en-sub">{{ titleEn }}</span>
      </h2>
      <p class="error-desc">{{ description }}</p>

      <!-- 当前用户上下文 -->
      <el-card v-if="user" shadow="never" class="ctx-card">
        <div class="ctx-row">
          <el-avatar :size="40" :src="user.avatar">
            {{ user.realName?.charAt(0) || 'U' }}
          </el-avatar>
          <div class="ctx-info">
            <div class="ctx-name">{{ user.realName }} <el-tag size="small" type="info">{{ user.roleName }}</el-tag></div>
            <div class="ctx-meta">
              <span><el-icon><Key /></el-icon> 数据范围：{{ scopeText }}</span>
              <span><el-icon><User /></el-icon> 用户名：{{ user.username }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 引导建议 -->
      <div v-if="type === '403' && suggestions.length" class="quick-links">
        <div class="quick-link-title">您可以尝试 · Suggestions</div>
        <div class="quick-link-grid">
          <div
            class="quick-link"
            v-for="(l, i) in suggestions"
            :key="i"
            @click="goTo(l.path)"
          >
            <el-icon :size="20"><component :is="l.icon" /></el-icon>
            <div class="ql-text">
              <div class="ql-zh">{{ l.label }}</div>
              <div class="ql-en">{{ l.en }}</div>
            </div>
          </div>
        </div>
      </div>

      <div class="error-actions">
        <el-button type="primary" @click="goHome" :icon="House">返回首页</el-button>
        <el-button @click="goBack" :icon="Back">返回上一页</el-button>
        <el-button v-if="type === '403'" text :icon="ChatLineRound" @click="showContact">
          联系管理员
        </el-button>
        <el-button v-else text :icon="RefreshRight" @click="reload">重试</el-button>
      </div>

      <div class="hint-row">
        <span class="kbd-hint"><kbd>Esc</kbd> 返回上一页</span>
        <span class="kbd-hint"><kbd>Enter</kbd> 返回首页</span>
      </div>
    </div>

    <!-- 联系管理员弹窗 -->
    <el-dialog v-model="contactVisible" title="联系管理员" width="440px">
      <p style="margin: 0 0 12px; line-height: 1.7;">
        您当前角色 <strong>{{ user?.roleName }}</strong> 没有访问该页面的权限。
      </p>
      <p style="margin: 0 0 12px; line-height: 1.7;">
        请联系系统管理员申请开通 <strong>{{ permCode || '相关' }}</strong> 权限，并提供以下信息以便核实：
      </p>
      <ul class="info-list">
        <li><strong>用户：</strong>{{ user?.realName }} ({{ user?.username }})</li>
        <li><strong>角色：</strong>{{ user?.roleName }}</li>
        <li><strong>需求页面：</strong>{{ $route.query.from || $route.fullPath }}</li>
      </ul>
      <el-alert type="info" :closable="false" show-icon style="margin-top: 12px;">
        申请提交后管理员会在 1 个工作日内处理。紧急情况请通过企业内部通讯联系 IT 部门。
      </el-alert>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { House, Back, RefreshRight, ChatLineRound, Key, User, DataBoard, Document, Warning, List, Setting } from '@element-plus/icons-vue'
import { userStore } from '@/store/user'

/**
 * 通用错误页：404 / 403 共用组件
 * 优先级：props.type > route.query.type > 默认 '404'
 * 附加参数：?perm=xxx&from=/path（用于 403 申请权限时携带上下文）
 */
const props = defineProps<{ type?: '404' | '403' }>()
const route = useRoute()
const router = useRouter()

const type = computed(() => props.type || (route.query.type === '403' ? '403' : '404'))
const permCode = computed(() => (route.query.perm as string) || '')
const user = computed(() => userStore.current)
const scopeText = computed(() => ({ all: '全部数据', team: '本班组', self: '仅本人' }[user.value?.dataScope || 'all'] || ''))

const digits = computed(() => (type.value === '403' ? ['4', '0', '3'] : ['4', '0', '4']))
const title = computed(() => (type.value === '403' ? '无权访问' : '页面未找到'))
const titleEn = computed(() => (type.value === '403' ? 'Forbidden' : 'Page Not Found'))
const description = computed(() => {
  if (type.value === '403') {
    return `您当前角色没有访问该页面的权限 · Your role doesn't have permission to access this page`
  }
  return `您访问的页面不存在或已被移除 · The page you visited does not exist or has been removed`
})

// 根据用户角色推荐可访问的首页
const suggestions = computed(() => {
  const code = user.value?.roleCode
  const map: Record<string, { path: string; label: string; en: string; icon: any }[]> = {
    SYS_ADMIN: [
      { path: '/dashboard', label: '生产看板', en: 'Dashboard', icon: DataBoard },
      { path: '/work-orders', label: '工单管理', en: 'Work Orders', icon: Document },
      { path: '/exceptions', label: '异常管理', en: 'Exceptions', icon: Warning },
      { path: '/reports', label: '报工记录', en: 'Reports', icon: List }
    ],
    PROD_MGR: [
      { path: '/dashboard', label: '生产看板', en: 'Dashboard', icon: DataBoard },
      { path: '/work-orders', label: '工单管理', en: 'Work Orders', icon: Document },
      { path: '/exceptions', label: '异常管理', en: 'Exceptions', icon: Warning }
    ],
    PROD_OPERATOR: [
      { path: '/my', label: '我的工作台', en: 'My Workbench', icon: User },
      { path: '/work-orders', label: '工单管理', en: 'Work Orders', icon: Document },
      { path: '/reports', label: '我的报工', en: 'Reports', icon: List }
    ],
    QC_INSPECTOR: [
      { path: '/quality', label: '质量管理', en: 'Quality', icon: Setting },
      { path: '/exceptions', label: '异常管理', en: 'Exceptions', icon: Warning }
    ],
    MAINTAINER: [
      { path: '/exceptions', label: '异常处理', en: 'Exceptions', icon: Warning },
      { path: '/equipment', label: '设备管理', en: 'Equipment', icon: Setting }
    ]
  }
  return map[code || ''] || map.SYS_ADMIN
})

const goHome = () => {
  const code = user.value?.roleCode
  let target = '/dashboard'
  if (code === 'PROD_OPERATOR') target = '/my'
  else if (code === 'QC_INSPECTOR') target = '/quality'
  else if (code === 'MAINTAINER') target = '/exceptions'
  router.push(target)
}
const goBack = () => history.length > 1 ? router.back() : goHome()
const reload = () => location.reload()
const goTo = (path: string) => router.push(path)

const contactVisible = ref(false)
const showContact = () => { contactVisible.value = true }

const onKey = (e: KeyboardEvent) => {
  if (e.key === 'Escape') { e.preventDefault(); goBack() }
  if (e.key === 'Enter') { e.preventDefault(); goHome() }
}
onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<style scoped>
.error-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f0f2f5 0%, #e8ebf0 100%);
  overflow: hidden;
  padding: 24px;
}
.error-403 { background: linear-gradient(135deg, #fef0f0 0%, #fdf6ec 100%); }
.bg-grid {
  position: absolute; inset: 0;
  background-image:
    linear-gradient(rgba(64, 158, 255, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(64, 158, 255, 0.05) 1px, transparent 1px);
  background-size: 40px 40px;
  pointer-events: none;
}
.error-403 .bg-grid {
  background-image:
    linear-gradient(rgba(245, 108, 108, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(245, 108, 108, 0.05) 1px, transparent 1px);
}
.error-content {
  position: relative;
  z-index: 1;
  text-align: center;
  padding: 24px;
  max-width: 760px;
  width: 100%;
}
.error-code {
  font-size: 140px;
  font-weight: 900;
  line-height: 1;
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  letter-spacing: 8px;
  position: relative;
}
.error-code .digit {
  display: inline-block;
  background: linear-gradient(180deg, #409eff 0%, #1d4ed8 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  animation: digitFloat 2.4s ease-in-out infinite;
}
.error-403 .error-code .digit {
  background: linear-gradient(180deg, #f56c6c 0%, #c45656 100%);
  -webkit-background-clip: text;
  background-clip: text;
}
.error-code .scan-line {
  position: absolute;
  bottom: 6px; left: 50%;
  width: 60%; height: 3px;
  background: linear-gradient(90deg, transparent, #409eff, transparent);
  transform: translateX(-50%);
  animation: scanLine 2.5s ease-in-out infinite;
}
.error-403 .error-code .scan-line {
  background: linear-gradient(90deg, transparent, #f56c6c, transparent);
}
@keyframes digitFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-6px); }
}
@keyframes scanLine {
  0%, 100% { transform: translateX(-50%) scaleX(0.4); opacity: 0.4; }
  50% { transform: translateX(-50%) scaleX(1); opacity: 1; }
}
.error-title {
  font-size: 24px; font-weight: 700; color: var(--text-primary);
  margin: 0 0 8px;
  display: flex; align-items: center; justify-content: center; gap: 12px;
  flex-wrap: wrap;
}
.error-title .en-sub {
  font-size: 14px; color: var(--text-secondary); font-weight: 400;
  letter-spacing: 1px;
}
.error-desc {
  font-size: 14px; color: var(--text-regular);
  margin: 0 0 24px; line-height: 1.7;
}
.ctx-card {
  text-align: left; max-width: 480px; margin: 0 auto 24px;
  border: 1px dashed var(--border-color);
  background: var(--bg-card);
}
.ctx-row { display: flex; align-items: center; gap: 14px; }
.ctx-info { flex: 1; }
.ctx-name { font-size: 15px; font-weight: 600; display: flex; align-items: center; gap: 8px; }
.ctx-meta { display: flex; flex-direction: column; gap: 4px; margin-top: 4px; font-size: 12px; color: var(--text-secondary); }
.ctx-meta span { display: flex; align-items: center; gap: 4px; }

.quick-links { margin: 0 auto 24px; max-width: 640px; }
.quick-link-title { font-size: 12px; color: var(--text-secondary); margin-bottom: 12px; letter-spacing: 1px; }
.quick-link-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 12px;
}
.quick-link {
  display: flex; align-items: center; gap: 10px;
  padding: 12px 14px;
  background: var(--bg-card);
  border: 1px solid var(--border-color-light);
  border-radius: 8px;
  cursor: pointer;
  text-align: left;
  transition: all 0.2s;
}
.quick-link:hover {
  border-color: var(--color-primary);
  transform: translateY(-2px);
  box-shadow: var(--shadow-hover);
  color: var(--color-primary);
}
.ql-zh { font-size: 13px; font-weight: 600; }
.ql-en { font-size: 11px; color: var(--text-secondary); }
.error-actions { display: flex; gap: 8px; justify-content: center; flex-wrap: wrap; margin-bottom: 16px; }
.hint-row { display: flex; justify-content: center; gap: 16px; flex-wrap: wrap; font-size: 12px; color: var(--text-secondary); }
.kbd-hint { display: inline-flex; align-items: center; gap: 4px; }
kbd {
  display: inline-block; padding: 1px 6px; font-size: 11px;
  background: var(--bg-card); border: 1px solid var(--border-color);
  border-radius: 3px; box-shadow: 0 1px 0 var(--border-color);
  font-family: monospace;
}
.info-list {
  background: var(--bg-tag-plain);
  border-radius: 6px;
  padding: 12px 16px;
  margin: 8px 0 0;
  list-style: none;
  font-size: 13px;
  line-height: 1.8;
}
.info-list li { display: flex; gap: 6px; }
@media (max-width: 600px) {
  .error-code { font-size: 96px; letter-spacing: 4px; }
  .error-title { font-size: 18px; }
}
</style>
