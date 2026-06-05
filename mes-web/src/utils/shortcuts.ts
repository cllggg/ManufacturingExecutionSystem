/**
 * 全局快捷键
 *  - /  打开搜索（事件 'mes:shortcut' detail.search）
 *  - ?  打开快捷键面板（事件 'mes:shortcut' detail.help）
 *  - Ctrl+Enter 打开「生产报工」对话框（事件 'mes:shortcut' detail.openReport）
 *  - g i / g d / g r / g e / g m / g t 跳转到对应页面
 *  - Esc 关闭弹窗/抽屉
 */
import { onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

let lastG: number | null = null
let helpDispatcher: (() => void) | null = null  // 由 Layout 注册

type Handler = (e: KeyboardEvent) => void

const useKeyHandler = (handler: Handler) => {
  onMounted(() => { window.addEventListener('keydown', handler) })
  onUnmounted(() => { window.removeEventListener('keydown', handler) })
}

/** 由 Layout 在挂载时调用，绑定「打开帮助面板」的处理器 */
export const setHelpDispatcher = (fn: () => void) => { helpDispatcher = fn }

/** 在 Layout 顶层注册：/ 搜索  + ? 帮助 + g+键 跳转 + Ctrl+Enter 报工 */
export const useGlobalShortcuts = () => {
  const router = useRouter()

  const isTyping = (e: KeyboardEvent) => {
    const t = e.target as HTMLElement
    if (!t) return false
    const tag = t.tagName
    return tag === 'INPUT' || tag === 'TEXTAREA' || t.isContentEditable
  }

  const handler = (e: KeyboardEvent) => {
    // Ctrl+Enter / Cmd+Enter：全局触发「打开生产报工」事件
    if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
      e.preventDefault()
      window.dispatchEvent(new CustomEvent('mes:shortcut', { detail: { action: 'openReport' } }))
      return
    }
    // ? 打开快捷键面板（视觉化呈现）
    if (e.key === '?' && !isTyping(e)) {
      e.preventDefault()
      if (helpDispatcher) helpDispatcher()
      else window.dispatchEvent(new CustomEvent('mes:shortcut', { detail: { action: 'help' } }))
      return
    }
    if (e.key === '/' && !isTyping(e)) {
      e.preventDefault()
      window.dispatchEvent(new CustomEvent('mes:shortcut', { detail: { action: 'search' } }))
      return
    }
    if ((e.key === 'g' || e.key === 'G') && !isTyping(e)) {
      lastG = Date.now()
      setTimeout(() => { lastG = null }, 1200)
      return
    }
    if (lastG && Date.now() - lastG < 1200 && !isTyping(e)) {
      const map: Record<string, string> = {
        i: '/work-orders', d: '/dashboard', r: '/reports',
        e: '/exceptions', m: '/master-data', t: '/trace'
      }
      const dest = map[e.key.toLowerCase()]
      if (dest) {
        e.preventDefault()
        router.push(dest).then(() => {
          ElMessage.success(`已跳转到 ${dest}`)
        })
        lastG = null
      }
    }
  }

  useKeyHandler(handler)
}


