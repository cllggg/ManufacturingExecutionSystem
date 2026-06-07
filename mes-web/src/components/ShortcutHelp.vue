<template>
  <el-dialog
    v-model="visible"
    title=""
    width="640px"
    :show-close="true"
    :close-on-click-modal="true"
    :close-on-press-escape="true"
    align-center
    class="shortcut-dialog"
    @open="onOpen"
  >
    <div class="sc-header">
      <el-icon class="sc-icon" color="#409eff" :size="24"><Operation /></el-icon>
      <div>
        <h3 class="sc-title">快捷键大全</h3>
        <p class="sc-subtitle">使用键盘快速操作 · 减少鼠标切换</p>
      </div>
    </div>

    <el-input
      v-model="search"
      placeholder="搜索快捷键（如：搜索、报工、跳转）"
      clearable
      size="large"
      class="sc-search"
      :prefix-icon="Search"
    />

    <div class="sc-body">
      <section
        v-for="cat in filteredCategories"
        :key="cat.name"
        class="sc-section"
      >
        <div class="sc-section-title">
          <el-icon :color="cat.color"><component :is="cat.icon" /></el-icon>
          <span>{{ cat.name }}</span>
          <el-tag size="small" type="info" effect="plain">{{ cat.items.length }}</el-tag>
        </div>
        <div class="sc-list">
          <div
            v-for="(it, i) in cat.items"
            :key="i"
            class="sc-item"
            :class="{ 'sc-item-highlight': isMatch(it) }"
          >
            <div class="sc-item-text">
              <div class="sc-item-zh">{{ it.zh }}</div>
              <div class="sc-item-en">{{ it.en }}</div>
            </div>
            <div class="sc-keys">
              <template v-for="(k, ki) in it.keys" :key="ki">
                <span v-if="ki > 0" class="sc-plus">+</span>
                <kbd class="sc-key">{{ k }}</kbd>
              </template>
            </div>
          </div>
        </div>
      </section>
      <el-empty
        v-if="filteredCategories.length === 0"
        description="未找到匹配的快捷键"
        :image-size="80"
      />
    </div>

    <template #footer>
      <div class="sc-footer">
        <span class="sc-hint">按 <kbd>Esc</kbd> 关闭 · 按 <kbd>?</kbd> 随时打开此面板</span>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { Operation, Search, EditPen, Connection, Compass, Document } from '@element-plus/icons-vue'

interface Item { zh: string; en: string; keys: string[] }
interface Category { name: string; icon: any; color: string; items: Item[] }

const visible = ref(false)
const search = ref('')

const categories: Category[] = [
  {
    name: '通用操作', icon: Compass, color: '#409eff', items: [
      { zh: '打开快捷键面板', en: 'Open this help', keys: ['?'] },
      { zh: '聚焦到当前页搜索', en: 'Focus page search', keys: ['/'] },
      { zh: '关闭弹窗 / 抽屉', en: 'Close dialog / drawer', keys: ['Esc'] },
      { zh: '刷新当前页', en: 'Reload page', keys: ['F5'] }
    ]
  },
  {
    name: '生产报工', icon: EditPen, color: '#67c23a', items: [
      { zh: '快速打开报工弹窗', en: 'Open production report dialog', keys: ['Ctrl', 'Enter'] },
      { zh: '扫条码一键报工', en: 'Scan barcode to report (in dialog)', keys: ['Tab'] }
    ]
  },
  {
    name: '页面跳转', icon: Connection, color: '#e6a23c', items: [
      { zh: '跳到生产看板', en: 'Go to dashboard', keys: ['g', 'd'] },
      { zh: '跳到工单管理', en: 'Go to work orders', keys: ['g', 'i'] },
      { zh: '跳到报工记录', en: 'Go to reports', keys: ['g', 'r'] },
      { zh: '跳到异常管理', en: 'Go to exceptions', keys: ['g', 'e'] },
      { zh: '跳到主数据', en: 'Go to master data', keys: ['g', 'm'] },
      { zh: '跳到产品追溯', en: 'Go to trace', keys: ['g', 't'] }
    ]
  },
  {
    name: '表格操作', icon: Document, color: '#909399', items: [
      { zh: '选中行（上下移动）', en: 'Navigate rows', keys: ['↑', '↓'] },
      { zh: '多选 / 取消选择', en: 'Multi-select rows', keys: ['Ctrl', 'Click'] }
    ]
  }
]

const filteredCategories = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return categories
  return categories
    .map(c => ({ ...c, items: c.items.filter(it => isMatch(it, q)) }))
    .filter(c => c.items.length > 0)
})

const isMatch = (it: Item, q?: string) => {
  const k = (q ?? search.value).toLowerCase().trim()
  if (!k) return true
  return it.zh.toLowerCase().includes(k) ||
         it.en.toLowerCase().includes(k) ||
         it.keys.join(' ').toLowerCase().includes(k)
}

const onOpen = () => { search.value = '' }

defineExpose({
  open: () => { visible.value = true },
  close: () => { visible.value = false }
})
</script>

<style scoped>
.sc-header { display: flex; align-items: center; gap: 14px; padding: 0 4px 14px; border-bottom: 1px solid var(--border-color-lighter); margin-bottom: 16px; }
.sc-icon { background: var(--el-color-primary-light-9); padding: 10px; border-radius: 10px; }
.sc-title { margin: 0; font-size: 18px; font-weight: 700; color: var(--text-primary); }
.sc-subtitle { margin: 2px 0 0; font-size: 12px; color: var(--text-secondary); }
.sc-search { margin-bottom: 16px; }
.sc-body { max-height: 60vh; overflow-y: auto; padding-right: 4px; }
.sc-section { margin-bottom: 20px; }
.sc-section-title { display: flex; align-items: center; gap: 6px; font-size: 13px; font-weight: 600; color: var(--text-regular); margin-bottom: 10px; }
.sc-list { display: flex; flex-direction: column; gap: 4px; }
.sc-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 14px;
  border-radius: 6px;
  transition: background 0.15s;
}
.sc-item:hover { background: var(--bg-tag-plain); }
.sc-item-highlight { background: var(--el-color-primary-light-9); }
.sc-item-zh { font-size: 13px; color: var(--text-primary); font-weight: 500; }
.sc-item-en { font-size: 11px; color: var(--text-secondary); margin-top: 2px; }
.sc-keys { display: flex; align-items: center; gap: 4px; }
.sc-plus { font-size: 11px; color: var(--text-secondary); }
kbd.sc-key {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 28px; height: 26px; padding: 0 8px;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-bottom-width: 2px;
  border-radius: 4px;
  font-family: 'SF Mono', Menlo, Consolas, monospace;
  font-size: 12px; font-weight: 600;
  color: var(--text-regular);
  box-shadow: 0 1px 0 var(--border-color-light);
}
.sc-item-highlight kbd.sc-key {
  border-color: var(--color-primary);
  color: var(--color-primary);
}
.sc-footer { display: flex; justify-content: center; }
.sc-hint { font-size: 12px; color: var(--text-secondary); }
kbd {
  display: inline-block; padding: 1px 6px; font-size: 11px;
  background: var(--bg-card); border: 1px solid var(--border-color);
  border-radius: 3px; box-shadow: 0 1px 0 var(--border-color);
  font-family: monospace; color: var(--text-regular);
}
</style>
