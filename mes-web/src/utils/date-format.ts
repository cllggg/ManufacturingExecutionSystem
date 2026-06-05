/**
 * 时间格式化工具
 *  - formatTime     : 完整时间（如 2026-06-05 14:23:08）
 *  - formatDate     : 仅日期（如 2026-06-05）
 *  - formatRelative : 相对时间（如 "3 分钟前" / "2 小时前" / "昨天" / "2026-06-04"）
 *  - formatShort    : 同年内 MM-DD HH:mm；跨年 YYYY-MM-DD HH:mm
 */
const pad = (n: number) => n < 10 ? '0' + n : String(n)

const toDate = (input: any): Date | null => {
  if (!input && input !== 0) return null
  if (input instanceof Date) return isNaN(input.getTime()) ? null : input
  const s = String(input).trim()
  if (!s) return null
  // ISO / 数字时间戳 / yyyy-MM-dd HH:mm:ss
  const d = new Date(s.includes('T') || /^\d+$/.test(s) ? s : s.replace(' ', 'T'))
  return isNaN(d.getTime()) ? null : d
}

export const formatDate = (input: any): string => {
  const d = toDate(input)
  if (!d) return '—'
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export const formatTime = (input: any): string => {
  const d = toDate(input)
  if (!d) return '—'
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

/** 短时间：同年内只显示 MM-DD HH:mm；跨年显示完整 */
export const formatShort = (input: any): string => {
  const d = toDate(input)
  if (!d) return '—'
  const now = new Date()
  if (d.getFullYear() === now.getFullYear()) {
    return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  }
  return formatTime(input)
}

/**
 * 相对时间（30 秒内：刚刚；< 1 小时：N 分钟前；< 24 小时：N 小时前；
 *   昨天：昨天 HH:mm；< 7 天：N 天前；同年：MM-DD；跨年：YYYY-MM-DD）
 */
export const formatRelative = (input: any): string => {
  const d = toDate(input)
  if (!d) return '—'
  const diff = Math.floor((Date.now() - d.getTime()) / 1000)
  if (diff < 30) return '刚刚'
  if (diff < 60) return `${diff} 秒前`
  if (diff < 3600) return `${Math.floor(diff / 60)} 分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)} 小时前`
  if (diff < 86400 * 2) return `昨天 ${pad(d.getHours())}:${pad(d.getMinutes())}`
  if (diff < 86400 * 7) return `${Math.floor(diff / 86400)} 天前`
  return formatDate(input)
}
