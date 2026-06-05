<template>
  <el-container class="layout-container">
    <!-- 移动端：抽屉式侧边栏 -->
    <el-drawer
      v-if="isMobile"
      v-model="drawerVisible"
      direction="ltr"
      :with-header="false"
      size="220px"
      class="mobile-drawer"
    >
      <div class="logo">
        <svg class="logo-svg" viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg">
          <defs>
            <linearGradient id="drawerBg" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#3b82f6"/>
              <stop offset="1" stop-color="#1d4ed8"/>
            </linearGradient>
            <linearGradient id="drawerSteel" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stop-color="#dbeafe"/>
              <stop offset="1" stop-color="#93c5fd"/>
            </linearGradient>
            <linearGradient id="drawerAmber" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#fbbf24"/>
              <stop offset="1" stop-color="#f59e0b"/>
            </linearGradient>
          </defs>
          <path d="M32 3 L57 17 L57 47 L32 61 L7 47 L7 17 Z" fill="url(#drawerBg)" stroke="url(#drawerSteel)" stroke-width="1.6"/>
          <g transform="translate(32 32)">
            <g fill="url(#drawerSteel)">
              <rect x="-2" y="-15" width="4" height="5" rx="0.6"/>
              <rect x="-2" y="10" width="4" height="5" rx="0.6"/>
              <rect x="-15" y="-2" width="5" height="4" rx="0.6"/>
              <rect x="10" y="-2" width="5" height="4" rx="0.6"/>
              <rect transform="rotate(45)" x="-2" y="-15" width="4" height="5" rx="0.6"/>
              <rect transform="rotate(45)" x="-2" y="10" width="4" height="5" rx="0.6"/>
              <rect transform="rotate(45)" x="-15" y="-2" width="5" height="4" rx="0.6"/>
              <rect transform="rotate(45)" x="10" y="-2" width="5" height="4" rx="0.6"/>
            </g>
            <circle r="10" fill="#1e3a8a" stroke="url(#drawerAmber)" stroke-width="1.6"/>
            <path d="M-6 4 V-4 L-3 1 L0 -4 V4" stroke="url(#drawerAmber)" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
          </g>
        </svg>
        <span class="logo-text">MES 智造平台</span>
      </div>
      <el-menu
        :default-active="currentRoute"
        router
        background-color="#1d1e2c"
        text-color="#a0a5b5"
        active-text-color="#409eff"
        @select="drawerVisible = false"
      >
        <template v-if="visibleMenus.length === 0">
          <div class="no-menu-tip">
            <el-icon size="20"><Lock /></el-icon>
            <p>暂无任何菜单权限</p>
            <p class="no-menu-sub">请联系管理员开通</p>
          </div>
        </template>
        <el-menu-item v-for="m in visibleMenus" :key="m.path" :index="m.path">
          <el-icon><component :is="m.icon" /></el-icon>
          <span>{{ m.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-drawer>

    <!-- 桌面端：固定侧边栏 -->
    <el-aside v-else :width="isCollapse ? '64px' : '220px'" class="layout-aside">
      <div class="logo">
        <svg v-if="!isCollapse" class="logo-svg" viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg">
          <defs>
            <linearGradient id="asideBg" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#3b82f6"/>
              <stop offset="1" stop-color="#1d4ed8"/>
            </linearGradient>
            <linearGradient id="asideSteel" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stop-color="#dbeafe"/>
              <stop offset="1" stop-color="#93c5fd"/>
            </linearGradient>
            <linearGradient id="asideAmber" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#fbbf24"/>
              <stop offset="1" stop-color="#f59e0b"/>
            </linearGradient>
          </defs>
          <path d="M32 3 L57 17 L57 47 L32 61 L7 47 L7 17 Z" fill="url(#asideBg)" stroke="url(#asideSteel)" stroke-width="1.6"/>
          <g transform="translate(32 32)">
            <g fill="url(#asideSteel)">
              <rect x="-2" y="-15" width="4" height="5" rx="0.6"/>
              <rect x="-2" y="10" width="4" height="5" rx="0.6"/>
              <rect x="-15" y="-2" width="5" height="4" rx="0.6"/>
              <rect x="10" y="-2" width="5" height="4" rx="0.6"/>
              <rect transform="rotate(45)" x="-2" y="-15" width="4" height="5" rx="0.6"/>
              <rect transform="rotate(45)" x="-2" y="10" width="4" height="5" rx="0.6"/>
              <rect transform="rotate(45)" x="-15" y="-2" width="5" height="4" rx="0.6"/>
              <rect transform="rotate(45)" x="10" y="-2" width="5" height="4" rx="0.6"/>
            </g>
            <circle r="10" fill="#1e3a8a" stroke="url(#asideAmber)" stroke-width="1.6"/>
            <path d="M-6 4 V-4 L-3 1 L0 -4 V4" stroke="url(#asideAmber)" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
          </g>
        </svg>
        <svg v-else class="logo-svg logo-svg-mini" viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg">
          <defs>
            <linearGradient id="asideBgMini" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#3b82f6"/>
              <stop offset="1" stop-color="#1d4ed8"/>
            </linearGradient>
            <linearGradient id="asideAmberMini" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#fbbf24"/>
              <stop offset="1" stop-color="#f59e0b"/>
            </linearGradient>
          </defs>
          <path d="M32 3 L57 17 L57 47 L32 61 L7 47 L7 17 Z" fill="url(#asideBgMini)" stroke="#93c5fd" stroke-width="1.6"/>
          <g transform="translate(32 32)">
            <g fill="#dbeafe">
              <rect x="-2" y="-15" width="4" height="5" rx="0.6"/>
              <rect x="-2" y="10" width="4" height="5" rx="0.6"/>
              <rect x="-15" y="-2" width="5" height="4" rx="0.6"/>
              <rect x="10" y="-2" width="5" height="4" rx="0.6"/>
            </g>
            <circle r="10" fill="#1e3a8a" stroke="url(#asideAmberMini)" stroke-width="1.6"/>
            <path d="M-6 4 V-4 L-3 1 L0 -4 V4" stroke="url(#asideAmberMini)" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
          </g>
        </svg>
        <span v-if="!isCollapse" class="logo-text">MES 智造平台</span>
        <span v-else class="logo-mini"></span>
      </div>
      <el-menu
        :default-active="currentRoute"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        background-color="#1d1e2c"
        text-color="#a0a5b5"
        active-text-color="#409eff"
      >
        <template v-if="visibleMenus.length === 0">
          <div class="no-menu-tip" :class="{ mini: isCollapse }">
            <el-icon size="20"><Lock /></el-icon>
            <p v-if="!isCollapse">暂无任何菜单权限</p>
            <p v-if="!isCollapse" class="no-menu-sub">请联系管理员开通</p>
          </div>
        </template>
        <el-menu-item v-for="m in visibleMenus" :key="m.path" :index="m.path">
          <el-icon><component :is="m.icon" /></el-icon>
          <template #title>{{ m.title }}</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="toggleAside">
            <component :is="isMobile ? (drawerVisible ? 'Close' : 'Menu') : (isCollapse ? 'Expand' : 'Fold')" />
          </el-icon>
          <Breadcrumb />
        </div>
        <div class="header-right">
          <el-tooltip :content="isDark ? '切换为浅色主题' : '切换为暗色主题'" placement="bottom">
            <el-icon class="theme-toggle" @click="toggleTheme">
              <Sunny v-if="isDark" /><Moon v-else />
            </el-icon>
          </el-tooltip>
          <el-tooltip content="消息中心" placement="bottom">
            <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99" type="danger">
              <el-icon class="notify-toggle" @click="openNotify">
                <Bell />
              </el-icon>
            </el-badge>
          </el-tooltip>
          <el-tooltip content="快捷键面板 (按 ? 随时打开)" placement="bottom">
            <el-icon class="theme-toggle" @click="shortcutRef?.open()">
              <QuestionFilled />
            </el-icon>
          </el-tooltip>
          <el-tooltip content="新用户引导（按角色推荐路径）" placement="bottom">
            <el-icon class="theme-toggle" @click="tourRef?.show()">
              <Compass />
            </el-icon>
          </el-tooltip>
          <!-- 看板视图范围切换（只有多 scope 权限的角色才显示） -->
          <el-tooltip content="切换看板/列表的数据范围" placement="bottom" v-if="allowedScopes.length > 1">
            <el-radio-group :model-value="scope" size="small" class="scope-switch" @change="onScopeChange">
              <el-radio-button v-for="s in allowedScopes" :key="s" :value="s">
                <el-icon style="vertical-align: -2px; margin-right: 2px;">
                  <User v-if="s === 'self'" />
                  <Connection v-else-if="s === 'team'" />
                  <DataAnalysis v-else />
                </el-icon>
                {{ scopeTextOf(s) }}
              </el-radio-button>
            </el-radio-group>
          </el-tooltip>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :icon="'UserFilled'" />
              <div class="user-meta">
                <span class="username">{{ realName }}</span>
                <span class="role-tag" :class="roleClass">{{ roleName }} · {{ scopeText }}</span>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="my"><el-icon><User /></el-icon>我的工作台</el-dropdown-item>
                <el-dropdown-item command="profile"><el-icon><Setting /></el-icon>个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>

    <NotificationCenter />
    <ConnectionStatusBar />
    <ShortcutHelp ref="shortcutRef" />
    <OnboardingTour ref="tourRef" />
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Monitor, Document, Edit, Warning, AlarmClock, DataBoard, Search, User,
  Connection, DataAnalysis, Setting, Lock, QuestionFilled, Compass
} from '@element-plus/icons-vue'
import Breadcrumb from './Breadcrumb.vue'
import NotificationCenter from '../NotificationCenter.vue'
import ShortcutHelp from '../ShortcutHelp.vue'
import ConnectionStatusBar from '../ConnectionStatusBar.vue'
import { getTheme, applyTheme } from '../../utils/theme'
import { useNotificationCenter } from '../../utils/notification-center'
import { useGlobalShortcuts, setHelpDispatcher } from '../../utils/shortcuts'
import { installNotifyBridge } from '../../utils/notify-bridge'
import { userStore } from '../../store/user'
import { useViewScope } from '../../composables/useViewScope'

useGlobalShortcuts()
installNotifyBridge()

const shortcutRef = ref<InstanceType<typeof ShortcutHelp> | null>(null)
setHelpDispatcher(() => shortcutRef.value?.open())

const route = useRoute()
const router = useRouter()
const isCollapse = ref(false)
const isDark = ref(false)
const isMobile = ref(false)
const drawerVisible = ref(false)

const currentRoute = computed(() => route.path)
const realName = computed(() => userStore.current?.realName || localStorage.getItem('realName') || '用户')
const roleName = computed(() => userStore.current?.roleName || '访客')
const roleCode = computed(() => userStore.current?.roleCode || '')
const dataScope = computed(() => userStore.current?.dataScope || 'all')
const scopeText = computed(() => ({
  all: '全部数据',
  team: '本班组',
  self: '仅本人'
}[dataScope.value] || ''))
const roleClass = computed(() => `role-${roleCode.value.toLowerCase()}`)

/** 把路由表里 hidden:false + 有 perm 权限的菜单筛出来 */
const visibleMenus = computed(() => {
  const root = router.options.routes.find(r => r.path === '/') as any
  const children = (root?.children || []) as any[]
  return children
    .filter(r => !r.meta?.hidden)
    .filter(r => !r.meta?.perm || userStore.hasMenu(r.meta.perm))
    .map(r => ({
      path: '/' + r.path.replace(/^\//, ''),
      title: r.meta?.title as string,
      icon: r.meta?.icon as string
    }))
})

const { unreadCount, open: openNotify } = useNotificationCenter() // 兼容旧实现，保留不报错

const checkMobile = () => {
  isMobile.value = window.innerWidth < 768
  if (!isMobile.value) drawerVisible.value = false
}

const toggleAside = () => {
  if (isMobile.value) drawerVisible.value = !drawerVisible.value
  else isCollapse.value = !isCollapse.value
}

onMounted(() => {
  isDark.value = getTheme() === 'dark'
  checkMobile()
  window.addEventListener('resize', checkMobile)
})

onUnmounted(() => {
  window.removeEventListener('resize', checkMobile)
})

const toggleTheme = () => {
  isDark.value = !isDark.value
  applyTheme(isDark.value ? 'dark' : 'light')
}

const handleCommand = async (cmd: string) => {
  if (cmd === 'my') router.push('/my')
  if (cmd === 'profile') router.push('/profile')
  if (cmd === 'logout') {
    await userStore.logout()
    router.push('/login')
  }
}

// 看板视图范围
const { scope, setScope, allowedScopes, scopeLabel } = useViewScope()
const scopeTextOf = (s: string) => ({ all: '全部', team: '本班/本线', self: '仅我' }[s] || s)
const onScopeChange = (s: any) => {
  setScope(s)
  // 通知所有页面（看板/我的工作台等）刷新数据
  window.dispatchEvent(new CustomEvent('mes:scope-change', { detail: { scope: s } }))
}
</script>

<style scoped>
.layout-container { height: 100vh; }
.layout-aside { background-color: var(--bg-sidebar); overflow-y: auto; transition: width 0.3s; }
.no-menu-tip {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: 32px 12px; color: #a0a5b5; text-align: center; gap: 4px;
}
.no-menu-tip.mini { padding: 16px 6px; }
.no-menu-tip p { margin: 0; font-size: 13px; color: #d0d3dc; }
.no-menu-tip .no-menu-sub { font-size: 11px; color: #7a7f8e; }
.mobile-drawer :deep(.el-drawer__body) { padding: 0; }
.mobile-drawer :deep(.el-drawer__body) .no-menu-tip { background: #1d1e2c; min-height: 200px; }
.logo { height: 60px; display: flex; align-items: center; justify-content: center; gap: 10px; border-bottom: 1px solid rgba(255,255,255,0.05); padding: 0 12px; }
.logo-svg { width: 32px; height: 32px; flex-shrink: 0; filter: drop-shadow(0 2px 4px rgba(59, 130, 246, 0.3)); }
.logo-svg-mini { width: 28px; height: 28px; }
.logo-text { color: #fff; font-size: 16px; font-weight: 600; letter-spacing: 1px; white-space: nowrap; }
.logo-mini { color: #fff; font-size: 22px; font-weight: 700; }
.layout-header { display: flex; align-items: center; justify-content: space-between; background: var(--bg-card); border-bottom: 1px solid var(--border-color); padding: 0 20px; height: 60px; box-shadow: var(--shadow-card); }
.header-left { display: flex; align-items: center; gap: 16px; }
.collapse-btn { font-size: 20px; cursor: pointer; transition: color 0.2s; }
.collapse-btn:hover { color: var(--color-primary); }
.header-right { display: flex; align-items: center; gap: 12px; }
.theme-toggle { font-size: 18px; cursor: pointer; padding: 6px; border-radius: 6px; color: var(--text-regular); transition: all 0.2s; }
.theme-toggle:hover { background: var(--bg-card-hover); color: var(--color-primary); }
.notify-toggle { font-size: 18px; cursor: pointer; padding: 6px; border-radius: 6px; color: var(--text-regular); transition: all 0.2s; }
.notify-toggle:hover { background: var(--bg-card-hover); color: var(--color-primary); animation: bellShake 0.4s; }
@keyframes bellShake {
  0%, 100% { transform: rotate(0); }
  25% { transform: rotate(15deg); }
  75% { transform: rotate(-15deg); }
}
.user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; padding: 4px 8px; border-radius: 6px; transition: background 0.2s; }
.user-info:hover { background: var(--bg-card-hover); }
.user-meta { display: flex; flex-direction: column; line-height: 1.1; gap: 2px; }
.username { font-size: 14px; color: var(--text-primary); }
.role-tag {
  font-size: 11px; padding: 1px 6px; border-radius: 8px;
  background: rgba(64, 158, 255, 0.12); color: var(--color-primary);
  display: inline-block; max-width: 180px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.role-tag.role-sys_admin { background: rgba(245, 108, 108, 0.15); color: #f56c6c; }
.role-tag.role-prod_manager { background: rgba(230, 162, 60, 0.15); color: #e6a23c; }
.role-tag.role-shift_leader { background: rgba(103, 194, 58, 0.15); color: #67c23a; }
.role-tag.role-qc_inspector { background: rgba(144, 147, 153, 0.18); color: #909399; }
.role-tag.role-prod_operator { background: rgba(19, 206, 102, 0.15); color: #13ce66; }
.scope-switch { margin-right: 4px; }
.scope-switch :deep(.el-radio-button__inner) { padding: 6px 10px; font-size: 12px; }
.layout-main { background: var(--bg-page); padding: 20px; overflow-y: auto; min-height: calc(100vh - 60px); }
.el-menu { border-right: none; }
.el-menu-item { border-radius: 0; margin: 2px 0; }
</style>
