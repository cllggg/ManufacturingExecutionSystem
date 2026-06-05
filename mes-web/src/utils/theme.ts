/**
 * 全局主题切换工具
 *  - 支持 'light' | 'dark'
 *  - 通过 html.class 切换 + localStorage 持久化
 */
type Theme = 'light' | 'dark'
const STORAGE_KEY = 'mes:theme'

export const getTheme = (): Theme => {
  const t = localStorage.getItem(STORAGE_KEY) as Theme | null
  return t === 'dark' ? 'dark' : 'light'
}

export const applyTheme = (theme: Theme) => {
  const html = document.documentElement
  if (theme === 'dark') {
    html.classList.add('theme-dark')
  } else {
    html.classList.remove('theme-dark')
  }
  localStorage.setItem(STORAGE_KEY, theme)
}

export const toggleTheme = (): Theme => {
  const next: Theme = getTheme() === 'dark' ? 'light' : 'dark'
  applyTheme(next)
  return next
}

export const initTheme = () => {
  applyTheme(getTheme())
}
