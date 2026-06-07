<template>
  <el-popover
    v-model:visible="popOpen"
    placement="bottom-end"
    :width="360"
    trigger="click"
    :hide-after="0"
    popper-class="notif-popper"
  >
    <template #reference>
      <el-badge :value="store.unreadCount" :hidden="!store.hasUnread" :max="99" class="notif-badge">
        <el-button :icon="Bell" circle plain size="default" @click="onBellClick" />
      </el-badge>
    </template>

    <div class="notif-panel" @click.stop>
      <div class="notif-head">
        <span class="nh-title">
          消息中心
          <el-tag v-if="store.hasUnread" type="danger" size="small" effect="dark">{{ store.unreadCount }} 未读</el-tag>
        </span>
        <div class="nh-actions">
          <el-button link size="small" @click="store.markAllRead()">全部已读</el-button>
          <el-button link size="small" type="danger" @click="store.clear()">清空</el-button>
        </div>
      </div>

      <el-scrollbar max-height="420px">
        <div v-if="!store.list.length" class="notif-empty">
          <el-icon :size="40" color="#cbd5e1"><BellFilled /></el-icon>
          <p>暂无新消息</p>
          <span class="ne-sub">关键事件会在这里弹出</span>
        </div>
        <div
          v-for="n in store.list"
          :key="n.id"
          class="notif-item"
          :class="[`ni-${n.level}`, { 'ni-unread': !n.read }]"
          @click="onItemClick(n)"
        >
          <div class="ni-icon">
            <el-icon :size="18"><component :is="iconOf(n.type)" /></el-icon>
          </div>
          <div class="ni-body">
            <div class="ni-title">
              {{ n.title }}
              <el-tag v-if="!n.read" size="small" type="danger" effect="plain">新</el-tag>
            </div>
            <div class="ni-text">{{ n.body }}</div>
            <div class="ni-meta">
              <span>{{ formatRelative(n.ts) }}</span>
              <el-button link size="small" type="danger" @click.stop="store.remove(n.id)">删除</el-button>
            </div>
          </div>
        </div>
      </el-scrollbar>

      <div class="notif-foot">
        <el-button link size="small" @click="openDrawer">打开完整面板 →</el-button>
      </div>
    </div>
  </el-popover>

  <!-- 完整面板（抽屉） -->
  <el-drawer v-model="drawerOpen" title="消息中心" size="460px" direction="rtl">
    <template #header>
      <div class="dh">
        <el-icon :size="20" color="#3b82f6"><BellFilled /></el-icon>
        <span class="dh-title">消息中心</span>
        <el-tag v-if="store.hasUnread" type="danger" size="small">{{ store.unreadCount }}</el-tag>
      </div>
    </template>
    <div class="dh-toolbar">
      <el-radio-group v-model="filter" size="small">
        <el-radio-button value="all">全部</el-radio-button>
        <el-radio-button value="unread">未读</el-radio-button>
      </el-radio-group>
      <div>
        <el-button link size="small" @click="store.markAllRead()">全部已读</el-button>
        <el-button link size="small" type="danger" @click="store.clear()">清空</el-button>
      </div>
    </div>
    <div class="dh-list">
      <div
        v-for="n in filteredList"
        :key="n.id"
        class="dh-item"
        :class="[`dh-${n.level}`, { 'dh-unread': !n.read }]"
        @click="onItemClick(n)"
      >
        <div class="dhi-icon"><el-icon :size="20"><component :is="iconOf(n.type)" /></el-icon></div>
        <div class="dhi-body">
          <div class="dhi-title">
            {{ n.title }}
            <el-tag v-if="!n.read" size="small" type="danger" effect="plain">新</el-tag>
          </div>
          <div class="dhi-text">{{ n.body }}</div>
          <div class="dhi-time">{{ formatTime(n.ts) }}</div>
        </div>
        <el-button link size="small" type="danger" @click.stop="store.remove(n.id)">
          <el-icon><Close /></el-icon>
        </el-button>
      </div>
      <el-empty v-if="!filteredList.length" description="暂无消息" :image-size="80" />
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Bell, BellFilled, Document, Warning, CircleCheck, Tools, Close, List } from '@element-plus/icons-vue'
import { useNotifyStore, type NotifyItem } from '@/stores/notify'

const router = useRouter()
const store = useNotifyStore()
const popOpen = ref(false)
const filter = ref<'all' | 'unread'>('all')

const drawerOpen = computed({
  get: () => store.drawerOpen,
  set: v => { store.drawerOpen = v }
})

const filteredList = computed(() => {
  if (filter.value === 'unread') return store.list.filter(n => !n.read)
  return store.list
})

const onBellClick = () => { /* popover handles */ }

const openDrawer = () => { popOpen.value = false; store.drawerOpen = true }

const onItemClick = (n: NotifyItem) => {
  store.markRead(n.id)
  popOpen.value = false
  if (n.link) router.push(n.link)
}

const iconOf = (t: NotifyItem['type']) => {
  const map = { workorder: Document, report: CircleCheck, exception: Warning, audit: List, system: Tools }
  return map[t] || Bell
}

const formatRelative = (ts: number) => {
  const diff = Date.now() - ts
  if (diff < 60_000) return '刚刚'
  if (diff < 3_600_000) return `${Math.floor(diff / 60_000)} 分钟前`
  if (diff < 86_400_000) return `${Math.floor(diff / 3_600_000)} 小时前`
  return `${Math.floor(diff / 86_400_000)} 天前`
}
const formatTime = (ts: number) => {
  const d = new Date(ts)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getMonth() + 1}/${d.getDate()} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<style scoped>
.notif-badge { display: inline-flex; }
.notif-panel { padding: 4px 0; }
.notif-head {
  display: flex; align-items: center; justify-content: space-between;
  padding: 4px 8px 12px; border-bottom: 1px solid #f1f5f9;
}
.nh-title { font-weight: 600; display: flex; align-items: center; gap: 6px; }
.nh-actions { display: flex; gap: 4px; }

.notif-empty {
  text-align: center; padding: 40px 20px; color: #94a3b8;
}
.notif-empty p { margin: 12px 0 4px; font-size: 14px; color: #64748b; }
.ne-sub { font-size: 12px; color: #cbd5e1; }

.notif-item {
  display: flex; gap: 10px;
  padding: 10px 12px; margin: 6px 8px; border-radius: 8px;
  cursor: pointer; transition: background 0.15s;
  border-left: 3px solid transparent;
  background: #fafbfc;
}
.notif-item:hover { background: #f1f5f9; }
.ni-unread { background: #eff6ff; border-left-color: #3b82f6; }
.ni-unread:hover { background: #dbeafe; }
.ni-icon { flex-shrink: 0; width: 32px; height: 32px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  background: #fff; box-shadow: 0 0 0 1px #e2e8f0;
}
.ni-info .ni-icon { color: #3b82f6; }
.ni-success .ni-icon { color: #10b981; }
.ni-warning .ni-icon { color: #f59e0b; }
.ni-error .ni-icon { color: #ef4444; }
.ni-body { flex: 1; min-width: 0; }
.ni-title { font-size: 13px; font-weight: 500; display: flex; align-items: center; gap: 6px;
  color: #1e293b;
}
.ni-text { font-size: 12px; color: #64748b; margin-top: 2px;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.ni-meta { display: flex; justify-content: space-between; align-items: center; margin-top: 4px;
  font-size: 11px; color: #94a3b8;
}

.notif-foot {
  border-top: 1px solid #f1f5f9; padding: 8px; text-align: center;
}

/* drawer */
.dh { display: flex; align-items: center; gap: 8px; }
.dh-title { font-size: 16px; font-weight: 600; }
.dh-toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.dh-list { display: flex; flex-direction: column; gap: 8px; }
.dh-item {
  display: flex; gap: 10px; align-items: flex-start;
  padding: 12px; border-radius: 8px;
  background: #fafbfc; cursor: pointer; transition: background 0.15s;
  border-left: 3px solid #e2e8f0;
}
.dh-item:hover { background: #f1f5f9; }
.dh-unread { background: #eff6ff; border-left-color: #3b82f6; }
.dh-info { border-left-color: #3b82f6; }
.dh-success { border-left-color: #10b981; }
.dh-warning { border-left-color: #f59e0b; }
.dh-error { border-left-color: #ef4444; }
.dhi-icon { flex-shrink: 0; width: 36px; height: 36px; border-radius: 8px;
  background: #fff; display: flex; align-items: center; justify-content: center;
  box-shadow: 0 0 0 1px #e2e8f0;
}
.dhi-body { flex: 1; min-width: 0; }
.dhi-title { font-size: 14px; font-weight: 500; display: flex; align-items: center; gap: 6px; }
.dhi-text { font-size: 13px; color: #475569; margin-top: 4px; line-height: 1.5; }
.dhi-time { font-size: 11px; color: #94a3b8; margin-top: 4px; }
</style>
