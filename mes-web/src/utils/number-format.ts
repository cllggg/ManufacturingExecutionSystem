/**
 * 数字格式化工具
 *  - fmtThousands：千分位（如 12345 -> "12,345"），可保留小数
 *  - fmtQty      ：数量（>=1000 加千分位，保留 0~2 位小数）
 *  - fmtPercent  ：百分比（0.876 -> "87.6%"）
 *  - fmtDuration ：时长（秒 -> "2小时15分"）
 */
export const fmtThousands = (n: number | string | null | undefined, digits = 0): string => {
  if (n === null || n === undefined || n === '') return '—'
  const v = typeof n === 'number' ? n : Number(n)
  if (!isFinite(v)) return String(n)
  const fixed = v.toFixed(digits)
  const [int, dec] = fixed.split('.')
  const intWithSep = int.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return dec ? `${intWithSep}.${dec}` : intWithSep
}

export const fmtQty = (n: number | string | null | undefined): string => {
  if (n === null || n === undefined || n === '') return '—'
  const v = typeof n === 'number' ? n : Number(n)
  if (!isFinite(v)) return String(n)
  if (Math.abs(v) < 1) return String(v)
  const digits = Number.isInteger(v) ? 0 : (Math.abs(v) >= 100 ? 1 : 2)
  return fmtThousands(v, digits)
}

export const fmtPercent = (n: number | string | null | undefined, digits = 1): string => {
  if (n === null || n === undefined || n === '') return '—'
  const v = typeof n === 'number' ? n : Number(n)
  if (!isFinite(v)) return String(n)
  return `${(v * 100).toFixed(digits)}%`
}

export const fmtDuration = (sec: number | null | undefined): string => {
  if (sec === null || sec === undefined || !isFinite(Number(sec))) return '—'
  const s = Math.max(0, Math.floor(Number(sec)))
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const d = Math.floor(h / 24)
  if (d > 0) return `${d}天${h % 24}小时${m}分`
  if (h > 0) return `${h}小时${m}分`
  if (m > 0) return `${m}分${s % 60}秒`
  return `${s}秒`
}
