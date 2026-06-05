/**
 * 表格列宽 / 排序 / 列显隐 持久化
 * 用法：在页面 setup 中
 *   const tablePrefs = useTablePrefs('work-order-list')
 *   <el-table
 *     @header-dragend="tablePrefs.saveColumnWidth"
 *     @column-sort="tablePrefs.saveSort"
 *     :default-sort="tablePrefs.sort"
 *     :table-layout="tablePrefs.layout"
 *   >
 *   ...
 *   </el-table>
 */
import { reactive, watch, onMounted, computed } from 'vue'

interface ColSort { prop: string; order: 'ascending' | 'descending' }
interface Prefs {
  columnWidth?: Record<string, number>
  sort?: ColSort
  hidden?: string[]
}

const PREFIX = 'mes.table.'

const read = (key: string): Prefs => {
  try { return JSON.parse(localStorage.getItem(PREFIX + key) || '{}') } catch { return {} }
}
const write = (key: string, v: Prefs) => {
  try { localStorage.setItem(PREFIX + key, JSON.stringify(v)) } catch { /* quota */ }
}

export const useTablePrefs = (key: string) => {
  const init = read(key)

  const prefs = reactive<Prefs>({
    columnWidth: init.columnWidth || {},
    sort: init.sort,
    hidden: init.hidden || []
  })

  const save = () => write(key, prefs)

  const saveColumnWidth = (newWidth: number, oldWidth: number, column: any, event: MouseEvent) => {
    if (!column || !column.property) return
    prefs.columnWidth = prefs.columnWidth || {}
    prefs.columnWidth[column.property] = newWidth
    save()
  }

  const saveSort = ({ prop, order }: ColSort) => {
    if (!prop) { prefs.sort = undefined; save(); return }
    prefs.sort = { prop, order: order || undefined as any }
    save()
  }

  const setHidden = (prop: string, hidden: boolean) => {
    prefs.hidden = prefs.hidden || []
    const idx = prefs.hidden.indexOf(prop)
    if (hidden && idx === -1) prefs.hidden.push(prop)
    if (!hidden && idx !== -1) prefs.hidden.splice(idx, 1)
    save()
  }

  const applyWidth = (prop: string): string | undefined => {
    const w = prefs.columnWidth?.[prop]
    return w ? `${w}px` : undefined
  }

  const isHidden = (prop: string) => prefs.hidden?.includes(prop) || false

  return {
    prefs,
    sort: computed(() => prefs.sort),
    saveColumnWidth,
    saveSort,
    setHidden,
    applyWidth,
    isHidden
  }
}

/** 清理全部表格偏好（设置页用） */
export const clearAllTablePrefs = () => {
  const list: string[] = []
  for (let i = 0; i < localStorage.length; i++) {
    const k = localStorage.key(i)
    if (k && k.startsWith(PREFIX)) list.push(k)
  }
  list.forEach(k => localStorage.removeItem(k))
}
