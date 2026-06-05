/**
 * ECharts 主题色板
 *  - 提供亮色 / 暗色两套基础配置
 *  - 由 useEchartsTheme() 在主题切换时返回对应色板
 *  - 默认色值会从 :root CSS 变量中读取，保证与主题色统一
 */
export interface EchartsPalette {
  isDark: boolean
  /** 文本色 */
  text: string
  /** 副文本色 */
  textSub: string
  /** 轴线色 */
  axisLine: string
  /** 分隔线色 */
  splitLine: string
  /** 背景 */
  bg: string
  /** 强调色板（系列用） */
  series: string[]
  /** 良率/好 */
  success: string
  /** 不良/危险 */
  danger: string
  /** 警告 */
  warning: string
  /** 信息 */
  info: string
  /** 主色 */
  primary: string
  /** 等级 */
  level: { L1: string; L2: string; L3: string; L4: string }
}

const cssVar = (name: string, fallback: string): string => {
  if (typeof window === 'undefined') return fallback
  try {
    const v = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
    return v || fallback
  } catch { return fallback }
}

const buildFromCss = (isDark: boolean): EchartsPalette => {
  const prefix = isDark ? '--color-' : '--color-'
  return {
    isDark,
    text: cssVar(prefix + 'text-primary', isDark ? '#e6e8eb' : '#303133'),
    textSub: cssVar(prefix + 'text-secondary', isDark ? '#7d8088' : '#909399'),
    axisLine: cssVar(prefix + 'border-color', isDark ? '#2a2d36' : '#dcdfe6'),
    splitLine: cssVar(prefix + 'bg-page', isDark ? '#20232b' : '#ebeef5'),
    bg: 'transparent',
    series: [
      cssVar('--color-primary', '#409eff'),
      cssVar('--color-success', '#67c23a'),
      cssVar('--color-warning', '#e6a23c'),
      cssVar('--color-danger', '#f56c6c'),
      cssVar('--color-info', '#909399')
    ],
    success: cssVar('--color-success', '#67c23a'),
    danger: cssVar('--color-danger', '#f56c6c'),
    warning: cssVar('--color-warning', '#e6a23c'),
    info: cssVar('--color-info', '#909399'),
    primary: cssVar('--color-primary', '#409eff'),
    level: {
      L1: cssVar('--color-info', '#909399'),
      L2: cssVar('--color-warning', '#e6a23c'),
      L3: cssVar('--color-danger', '#f56c6c'),
      L4: cssVar('--color-danger', '#ff4949')
    }
  }
}

export const echartsPalette = {
  /** 每次取色时实时从 CSS 变量读取（确保主题切换生效） */
  get(isDark: boolean): EchartsPalette {
    return buildFromCss(isDark)
  }
}

/**
 * 将基础色板注入到 ECharts option 中的工具函数
 *  - 自动处理 textStyle / grid / xAxis / yAxis / legend / tooltip 背景等
 */
export const applyPalette = (option: any, p: EchartsPalette): any => {
  if (!option) return option
  const next: any = { ...option }

  // 背景
  if (p.bg) next.backgroundColor = p.bg

  // 文字
  next.textStyle = { ...(option.textStyle || {}), color: p.text }

  // 标题
  if (option.title) {
    next.title = { ...option.title, textStyle: { ...(option.title.textStyle || {}), color: p.text } }
  }

  // 图例
  if (option.legend) {
    next.legend = { ...option.legend, textStyle: { ...(option.legend.textStyle || {}), color: p.textSub } }
  }

  // tooltip
  if (option.tooltip) {
    next.tooltip = {
      ...option.tooltip,
      backgroundColor: p.isDark ? '#1c1e26' : '#ffffff',
      borderColor: p.splitLine,
      textStyle: { color: p.text }
    }
  }

  // 坐标轴
  const applyAxis = (axis: any) => ({
    ...axis,
    axisLine: { ...(axis?.axisLine || {}), lineStyle: { ...(axis?.axisLine?.lineStyle || {}), color: p.axisLine } },
    axisLabel: { ...(axis?.axisLabel || {}), color: p.textSub },
    splitLine: { ...(axis?.splitLine || {}), lineStyle: { ...(axis?.splitLine?.lineStyle || {}), color: p.splitLine } },
    nameTextStyle: { ...(axis?.nameTextStyle || {}), color: p.textSub }
  })
  if (Array.isArray(option.xAxis)) next.xAxis = option.xAxis.map(applyAxis)
  else if (option.xAxis) next.xAxis = applyAxis(option.xAxis)
  if (Array.isArray(option.yAxis)) next.yAxis = option.yAxis.map(applyAxis)
  else if (option.yAxis) next.yAxis = applyAxis(option.yAxis)

  return next
}
