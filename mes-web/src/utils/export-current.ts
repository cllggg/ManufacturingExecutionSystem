/**
 * 28: 按当前筛选条件导出 CSV / Excel
 *  - 自动从分页 API 拉完全量（不分页）
 *  - 支持"按当前筛选条件"和"按选中行"两种模式
 *  - 默认导出为 CSV（Excel 可直接打开 .csv）
 *  - 列定义：{ label: '工单号', key: 'workOrderNo', format: (v) => v }
 */
import { ElMessage, ElMessageBox } from 'element-plus'

export interface ExportColumn<T = any> {
  label: string
  key: string
  /** 自定义格式化（如日期、数字） */
  format?: (v: any, row: T) => string | number
  /** 取值函数（嵌套字段用） */
  getter?: (row: T) => any
}

interface RunOptions<T> {
  /** 业务名（用户提示） */
  name: string
  /** 列定义 */
  columns: ExportColumn<T>[]
  /** 拉数据的函数：接收查询参数，返回 { records, total } */
  fetcher: (params: any) => Promise<{ records: T[]; total: number }>
  /** 当前查询条件（会被原样传给 fetcher） */
  query: any
  /** 选中行（若提供，则只导出选中） */
  selected?: T[]
  /** 自定义文件名（不含后缀） */
  filename?: string
}

/** 把对象数组转成 CSV 字符串（含 BOM 让 Excel 识别 UTF-8） */
function toCSV<T>(rows: T[], columns: ExportColumn<T>[]): string {
  const escape = (val: any) => {
    if (val === null || val === undefined) return ''
    const s = String(val).replace(/"/g, '""')
    return /[",\n]/.test(s) ? `"${s}"` : s
  }
  const head = columns.map(c => escape(c.label)).join(',')
  const body = rows.map(r => columns.map(c => {
    const raw = c.getter ? c.getter(r) : (r as any)[c.key]
    return escape(c.format ? c.format(raw, r) : raw)
  }).join(',')).join('\n')
  return '\ufeff' + head + '\n' + body
}

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  setTimeout(() => URL.revokeObjectURL(url), 0)
}

const fmtDate = (d: Date) => `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}_${String(d.getHours()).padStart(2, '0')}${String(d.getMinutes()).padStart(2, '0')}${String(d.getSeconds()).padStart(2, '0')}`

/**
 * 一键按当前筛选导出
 *  - 弹出确认：单次最多导出 5000 行；选中模式则直接导出
 *  - 自动取消分页（pageSize = 5000, pageNo = 1）
 *  - 失败给 ElMessage 提示
 */
export async function exportByCurrent<T>(opts: RunOptions<T>) {
  const { name, columns, fetcher, query, selected, filename } = opts
  if (selected && selected.length > 0) {
    doExport(selected, columns, filename || `${name}_选中${selected.length}行`)
    return
  }
  // 二次确认
  try {
    await ElMessageBox.confirm(
      `将按当前筛选条件导出"${name}"全量数据（不分页，最多 5000 行）。\n数据量较大时请耐心等待。`,
      '导出确认',
      { confirmButtonText: '开始导出', cancelButtonText: '取消', type: 'info' }
    )
  } catch { return }

  const loading = ElMessage({ message: '正在拉取并生成文件…', type: 'info', duration: 0 })
  try {
    const params = { ...query, pageNo: 1, pageSize: 5000 }
    const res = await fetcher(params)
    loading.close()
    if (!res.records || res.records.length === 0) {
      ElMessage.warning('当前筛选条件下没有可导出的数据')
      return
    }
    const fname = filename || `${name}_${fmtDate(new Date())}`
    doExport(res.records, columns, fname)
    ElMessage.success(`已导出 ${res.records.length} 条到 ${fname}.csv`)
  } catch (e: any) {
    loading.close()
    ElMessage.error(`导出失败：${e?.message || '未知错误'}`)
  }
}

function doExport<T>(rows: T[], columns: ExportColumn<T>[], filename: string) {
  const csv = toCSV(rows, columns)
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
  downloadBlob(blob, `${filename}.csv`)
}
