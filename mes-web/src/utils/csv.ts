/**
 * 通用 CSV / Excel 工具
 *  - exportCsv: 把对象数组导出为 .csv 文件
 *  - importCsv : 解析用户上传的 .csv / .txt 文件，返回对象数组
 *
 *  字段顺序由 headers 决定；遇到逗号/换行/引号自动加引号转义。
 */

const escape = (val: any): string => {
  if (val === null || val === undefined) return ''
  const s = String(val)
  if (/[",\n\r]/.test(s)) {
    return `"${s.replace(/"/g, '""')}"`
  }
  return s
}

export interface CsvColumn<T = any> {
  key: keyof T | string
  label: string
  /** 自定义格式化（导出时） */
  format?: (row: T) => any
}

export const exportCsv = <T extends Record<string, any>>(rows: T[], columns: CsvColumn<T>[], filename = 'export.csv') => {
  const head = columns.map(c => escape(c.label)).join(',')
  const body = rows.map(r => columns.map(c => escape(c.format ? c.format(r) : r[c.key as string])).join(',')).join('\n')
  // 加 UTF-8 BOM 让 Excel 正确识别中文
  const content = '\uFEFF' + head + '\n' + body
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8;' })
  triggerDownload(blob, filename)
}

export const exportTemplate = <T extends Record<string, any>>(columns: CsvColumn<T>[], filename = 'template.csv', sample?: Partial<T>) => {
  const head = columns.map(c => escape(c.label)).join(',')
  const sampleRow = sample ? columns.map(c => escape((sample as any)[c.key as string] || '')).join(',') : ''
  const content = '\uFEFF' + head + '\n' + (sampleRow ? sampleRow : '')
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8;' })
  triggerDownload(blob, filename)
}

const triggerDownload = (blob: Blob, filename: string) => {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.style.display = 'none'
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}

export const importCsv = (file: File): Promise<Record<string, string>[]> => {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      try {
        const text = String(reader.result || '').replace(/^\uFEFF/, '')
        const lines = text.split(/\r?\n/).filter(l => l.length > 0)
        if (lines.length < 2) return resolve([])
        const headers = parseLine(lines[0])
        const result: Record<string, string>[] = []
        for (let i = 1; i < lines.length; i++) {
          const cells = parseLine(lines[i])
          const obj: Record<string, string> = {}
          headers.forEach((h, idx) => { obj[h.trim()] = (cells[idx] || '').trim() })
          result.push(obj)
        }
        resolve(result)
      } catch (e) {
        reject(e)
      }
    }
    reader.onerror = () => reject(reader.error)
    reader.readAsText(file, 'UTF-8')
  })
}

const parseLine = (line: string): string[] => {
  const out: string[] = []
  let cur = ''
  let inQ = false
  for (let i = 0; i < line.length; i++) {
    const ch = line[i]
    if (inQ) {
      if (ch === '"' && line[i + 1] === '"') { cur += '"'; i++ }
      else if (ch === '"') inQ = false
      else cur += ch
    } else {
      if (ch === ',') { out.push(cur); cur = '' }
      else if (ch === '"') inQ = true
      else cur += ch
    }
  }
  out.push(cur)
  return out
}
