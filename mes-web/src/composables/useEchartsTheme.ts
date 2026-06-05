/**
 * 图表主题 hook
 *  - 监听 html.theme-dark 切换，返回当前色板
 *  - 暴露 applyTo(option) 便捷方法
 */
import { ref, onMounted, onUnmounted } from 'vue'
import { echartsPalette, applyPalette, type EchartsPalette } from '../utils/echarts-theme'

export function useEchartsTheme() {
  const isDark = ref(false)
  let observer: MutationObserver | null = null

  const check = () => {
    isDark.value = document.documentElement.classList.contains('theme-dark')
  }

  onMounted(() => {
    check()
    observer = new MutationObserver(check)
    observer.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] })
  })

  onUnmounted(() => {
    observer?.disconnect()
  })

  const palette = (): EchartsPalette => echartsPalette.get(isDark.value)
  const applyTo = (option: any) => applyPalette(option, palette())

  return { isDark, palette, applyTo }
}
