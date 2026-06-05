<template>
  <teleport to="body">
    <!-- 遮罩：挖洞 + 描边被指引元素 -->
    <transition name="tour-fade">
      <div v-if="visible" class="tour-overlay" @click.self="onOverlayClick">
        <svg v-if="holeBox" class="tour-svg-mask" :style="svgStyle">
          <defs>
            <mask id="tour-mask">
              <rect width="100%" height="100%" fill="white" />
              <rect :x="holeBox.x - 6" :y="holeBox.y - 6" :width="holeBox.w + 12" :height="holeBox.h + 12" rx="8" fill="black" />
            </mask>
          </defs>
          <rect width="100%" height="100%" fill="rgba(15, 23, 42, 0.55)" mask="url(#tour-mask)" />
        </svg>
        <!-- 高亮边框 -->
        <div
          v-if="holeBox"
          class="tour-highlight"
          :style="highlightStyle"
          :class="{ 'tour-pulse': true }"
        />

        <!-- 引导卡片 -->
        <transition name="tour-card" mode="out-in">
          <div
            v-if="step"
            :key="currentIndex"
            class="tour-card"
            :style="cardStyle"
            :class="`tour-card-${step.placement || 'bottom'}`"
          >
            <!-- 步骤指示 -->
            <div class="tour-header">
              <div class="tour-progress">
                <div
                  v-for="(s, i) in steps"
                  :key="i"
                  class="tp-dot"
                  :class="{ active: i === currentIndex, done: i < currentIndex }"
                  @click="goTo(i)"
                />
              </div>
              <el-button text size="small" @click="skip">
                <el-icon><Close /></el-icon> 跳过
              </el-button>
            </div>

            <div class="tour-body">
              <div class="tour-illust" :class="`illust-${step.color}`" v-html="step.svg" />
              <h2 class="tour-title">{{ step.title }}</h2>
              <p class="tour-desc">{{ step.desc }}</p>
              <ul v-if="step.bullets?.length" class="tour-bullets">
                <li v-for="(b, i) in step.bullets" :key="i">
                  <el-icon class="tb-check"><Check /></el-icon>
                  <span>{{ b }}</span>
                </li>
              </ul>
            </div>

            <div class="tour-footer">
              <span class="tour-step-hint">
                <strong>{{ currentIndex + 1 }}</strong> / {{ totalSteps }}
              </span>
              <div class="tour-actions">
                <el-button v-if="currentIndex > 0" :icon="Back" size="small" @click="prev">上一步</el-button>
                <el-button v-if="!isLast" type="primary" size="small" @click="next">
                  下一步 <el-icon class="el-icon--right"><Right /></el-icon>
                </el-button>
                <el-button v-else type="success" size="small" :icon="Check" @click="finish">立即开始</el-button>
              </div>
            </div>
          </div>
        </transition>
      </div>
    </transition>
  </teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Close, Check, Back, Right } from '@element-plus/icons-vue'
import { userStore } from '@/store/user'

const router = useRouter()
const visible = ref(false)
const currentIndex = ref(0)

const TOUR_KEY = 'mes:tour:finished'

interface Step {
  title: string
  desc: string
  bullets?: string[]
  color: 'blue' | 'green' | 'orange' | 'red' | 'purple'
  svg: string
  /** 选择器或 DOM 元素，命中后高亮 + 卡片靠近 */
  anchor?: string
  /** 卡片相对 anchor 的位置 */
  placement?: 'top' | 'bottom' | 'left' | 'right' | 'center'
  goTo?: string
}

const props = withDefaults(defineProps<{
  /** 启动时是否自动检测完成状态 */
  autoStart?: boolean
}>(), { autoStart: true })

const svgFor = (color: string, kind: 'flag' | 'scan' | 'chart' | 'shield' | 'team' | 'cursor') => {
  const colors: any = {
    blue: ['#dbeafe', '#3b82f6'], green: ['#dcfce7', '#22c55e'],
    orange: ['#ffedd5', '#f97316'], red: ['#fee2e2', '#ef4444'],
    purple: ['#f3e8ff', '#a855f7']
  }
  const [bg, fg] = colors[color] || colors.blue
  const paths: any = {
    cursor: `<rect x="80" y="160" width="160" height="160" rx="20" fill="${bg}"/>
      <path d="M140 200 L165 200 L155 240 L150 250 L145 240 L140 260 L130 220 L120 215 Z" fill="${fg}" stroke="white" stroke-width="3" stroke-linejoin="round"/>`,
    flag: `<rect x="80" y="160" width="160" height="160" rx="20" fill="${bg}"/>
      <path d="M120 220 L160 260 L220 180" stroke="${fg}" stroke-width="14" fill="none" stroke-linecap="round" stroke-linejoin="round"/>`,
    scan: `<rect x="80" y="160" width="160" height="160" rx="20" fill="${bg}"/>
      <rect x="120" y="200" width="80" height="80" fill="none" stroke="${fg}" stroke-width="6"/>
      <line x1="135" y1="220" x2="135" y2="260" stroke="${fg}" stroke-width="3"/><line x1="150" y1="210" x2="150" y2="270" stroke="${fg}" stroke-width="3"/>
      <line x1="165" y1="225" x2="165" y2="255" stroke="${fg}" stroke-width="3"/><line x1="180" y1="220" x2="180" y2="260" stroke="${fg}" stroke-width="3"/>
      <line x1="195" y1="215" x2="195" y2="265" stroke="${fg}" stroke-width="3"/>`,
    chart: `<rect x="80" y="160" width="160" height="160" rx="20" fill="${bg}"/>
      <rect x="115" y="260" width="20" height="40" fill="${fg}" rx="3"/><rect x="145" y="240" width="20" height="60" fill="${fg}" rx="3"/>
      <rect x="175" y="220" width="20" height="80" fill="${fg}" rx="3"/><rect x="205" y="200" width="20" height="100" fill="${fg}" rx="3"/>
      <polyline points="115,255 145,235 175,215 205,195" stroke="${fg}" stroke-width="4" fill="none"/>`,
    shield: `<rect x="80" y="160" width="160" height="160" rx="20" fill="${bg}"/>
      <path d="M160 200 L200 220 V260 C200 280 180 290 160 295 C140 290 120 280 120 260 V220 Z" fill="${fg}"/>
      <path d="M145 250 L155 260 L175 235" stroke="white" stroke-width="5" fill="none" stroke-linecap="round" stroke-linejoin="round"/>`,
    team: `<rect x="80" y="160" width="160" height="160" rx="20" fill="${bg}"/>
      <circle cx="140" cy="225" r="14" fill="${fg}"/><circle cx="180" cy="225" r="14" fill="${fg}"/>
      <path d="M115 270 C115 250 125 245 140 245 C155 245 165 250 165 270" fill="${fg}"/>
      <path d="M155 270 C155 250 165 245 180 245 C195 245 205 250 205 270" fill="${fg}"/>`
  }
  return `<svg viewBox="0 0 320 320" xmlns="http://www.w3.org/2000/svg" class="tour-svg">${paths[kind] || paths.flag}</svg>`
}

const stepDefs: Record<string, Step[]> = {
  PROD_OPERATOR: [
    {
      title: '欢迎加入车间 👋', desc: '我是您的智能生产助手，下面 4 步带您熟悉核心操作。',
      color: 'blue', svg: svgFor('blue', 'flag'),
      placement: 'center'
    },
    {
      title: '「❓」快捷键面板', desc: '点击顶部 ❓ 或随时按 ? 键打开快捷键面板，不用来回切鼠标。',
      color: 'green', svg: svgFor('green', 'cursor'),
      anchor: '.theme-toggle:nth-of-type(3)', placement: 'bottom'
    },
    {
      title: '扫码报工 · 一键完成', desc: '工位现场配备扫码枪，扫一下工单条码即可自动填入计划数量、报工数量。',
      bullets: ['无需手工输入工单号', '默认填入「待报工」剩余数', '回车直接提交'],
      color: 'orange', svg: svgFor('orange', 'scan'),
      anchor: 'a[href="/workorder"], a[href="/report"]', placement: 'left'
    },
    {
      title: '实时通知 + 异常上报', desc: '消息中心会同步推工单状态与异常。点击顶部 🔔 即可查看，紧急情况会声音提醒。',
      color: 'red', svg: svgFor('red', 'shield'),
      anchor: '.notify-toggle', placement: 'bottom'
    }
  ],
  PROD_MGR: [
    { title: '欢迎，班组长 🎯', desc: '下面 4 步带您熟悉车间管理核心流程。', color: 'blue', svg: svgFor('blue', 'flag'), placement: 'center' },
    { title: '生产看板', desc: '在这里看全车间工单进度、异常数量、产线利用率。', color: 'green', svg: svgFor('green', 'chart'), anchor: 'a[href="/dashboard"]', placement: 'right' },
    { title: '工单管理', desc: '一键下发到产线，分配给指定操作工。', color: 'orange', svg: svgFor('orange', 'scan'), anchor: 'a[href="/workorder"]', placement: 'right' },
    { title: '异常分派', desc: '异常上报后第一时间推送给您，及时分派给维修或调整计划。', color: 'red', svg: svgFor('red', 'shield'), anchor: 'a[href="/exceptions"]', placement: 'right' }
  ],
  SYS_ADMIN: [
    { title: '欢迎，系统管理员 ⚙️', desc: '下面 4 步带您熟悉系统配置。', color: 'blue', svg: svgFor('blue', 'flag'), placement: 'center' },
    { title: '用户与角色', desc: '创建用户、分配角色、设置数据范围。', color: 'green', svg: svgFor('green', 'team'), anchor: 'a[href="/system/user"]', placement: 'right' },
    { title: '审计日志', desc: '所有关键操作均有记录，可按时间、操作员、模块筛选。', color: 'orange', svg: svgFor('orange', 'chart'), anchor: 'a[href="/system/audit-log"]', placement: 'right' },
    { title: '主数据维护', desc: '产品 BOM、工艺路线、产线、班次统一管理。', color: 'purple', svg: svgFor('purple', 'shield'), anchor: 'a[href="/master-data"]', placement: 'right' }
  ],
  default: [
    { title: '欢迎使用 MES 智造平台', desc: '下面 4 步带您快速了解系统。', color: 'blue', svg: svgFor('blue', 'flag'), placement: 'center' },
    { title: '实时数据看板', desc: '生产、品质、异常关键指标一目了然。', color: 'green', svg: svgFor('green', 'chart'), anchor: 'a[href="/dashboard"]', placement: 'right' },
    { title: '工单与报工', desc: '工单流转全流程，扫码即可报工。', color: 'orange', svg: svgFor('orange', 'scan'), anchor: 'a[href="/workorder"]', placement: 'right' },
    { title: '异常处理', desc: '异常实时推送，全链路追溯。', color: 'purple', svg: svgFor('purple', 'shield'), anchor: 'a[href="/exceptions"]', placement: 'right' }
  ]
}

const steps = computed(() => {
  const code = userStore.current?.roleCode || 'default'
  return stepDefs[code] || stepDefs.default
})
const step = computed(() => steps.value[currentIndex.value])
const isLast = computed(() => currentIndex.value === steps.value.length - 1)

const holeBox = ref<{ x: number; y: number; w: number; h: number } | null>(null)

const resolveAnchor = (): HTMLElement | null => {
  const sel = step.value?.anchor
  if (!sel) return null
  if (sel instanceof HTMLElement) return sel
  try { return document.querySelector(sel) as HTMLElement | null } catch { return null }
}

const recompute = () => {
  const el = resolveAnchor()
  if (!el) {
    holeBox.value = null
    return
  }
  const r = el.getBoundingClientRect()
  holeBox.value = { x: r.left, y: r.top, w: r.width, h: r.height }
  // 滚动到可视区
  if (r.top < 80 || r.bottom > window.innerHeight - 80) {
    el.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

const svgStyle = computed(() => ({ position: 'fixed' as const, inset: 0, width: '100vw', height: '100vh', pointerEvents: 'none' as const, zIndex: 9998 }))
const highlightStyle = computed(() => {
  const b = holeBox.value
  if (!b) return { display: 'none' as const }
  return {
    position: 'fixed' as const,
    left: `${b.x - 8}px`, top: `${b.y - 8}px`,
    width: `${b.w + 16}px`, height: `${b.h + 16}px`,
    zIndex: 9999
  }
})

const cardStyle = computed(() => {
  const b = holeBox.value
  const cardW = 360
  if (!b) return { left: '50%', top: '50%', transform: 'translate(-50%, -50%)' }
  const placement = step.value?.placement || 'bottom'
  const pad = 16
  const vw = window.innerWidth, vh = window.innerHeight
  let left = 0, top = 0
  if (placement === 'center') {
    left = vw / 2 - cardW / 2
    top = vh / 2 - 120
  } else if (placement === 'bottom') {
    left = Math.min(Math.max(b.x + b.w / 2 - cardW / 2, 12), vw - cardW - 12)
    top = b.y + b.h + pad
    if (top + 240 > vh) top = Math.max(12, b.y - 240 - pad)
  } else if (placement === 'top') {
    left = Math.min(Math.max(b.x + b.w / 2 - cardW / 2, 12), vw - cardW - 12)
    top = Math.max(12, b.y - 240 - pad)
  } else if (placement === 'left') {
    left = Math.max(12, b.x - cardW - pad)
    top = Math.max(12, Math.min(b.y, vh - 240))
  } else { // right
    left = Math.min(vw - cardW - 12, b.x + b.w + pad)
    top = Math.max(12, Math.min(b.y, vh - 240))
  }
  return { left: `${left}px`, top: `${top}px` }
})

let resizeObs: ResizeObserver | null = null
let observedEl: HTMLElement | null = null
const startObserver = () => {
  stopObserver()
  const el = resolveAnchor()
  if (!el) return
  observedEl = el
  resizeObs = new ResizeObserver(() => recompute())
  resizeObs.observe(el)
  window.addEventListener('scroll', recompute, true)
  window.addEventListener('resize', recompute)
}
const stopObserver = () => {
  if (resizeObs && observedEl) { try { resizeObs.unobserve(observedEl) } catch {} }
  resizeObs = null
  observedEl = null
  window.removeEventListener('scroll', recompute, true)
  window.removeEventListener('resize', recompute)
}

const next = () => { if (currentIndex.value < steps.value.length - 1) currentIndex.value++ }
const prev = () => { if (currentIndex.value > 0) currentIndex.value-- }
const goTo = (i: number) => { currentIndex.value = i }
const skip = () => { localStorage.setItem(TOUR_KEY, '1'); visible.value = false }
const finish = () => {
  localStorage.setItem(TOUR_KEY, '1')
  visible.value = false
  const last = steps.value[steps.value.length - 1]
  if (last.goTo) {
    router.push(last.goTo)
    ElMessage.success('引导完成，欢迎使用！')
  }
}
const onOverlayClick = () => {
  // 引导中点击遮罩空白处不做任何事（避免误关）
  // 如需允许空白处跳过：visible.value = false; skip()
}

const show = () => {
  currentIndex.value = 0
  visible.value = true
}

onMounted(() => {
  if (props.autoStart && !localStorage.getItem(TOUR_KEY)) {
    setTimeout(() => show(), 600)
  }
})
onBeforeUnmount(() => stopObserver())

watch(visible, (v) => {
  if (v) nextTick(() => { recompute(); startObserver() })
  else stopObserver()
})
watch([visible, currentIndex], () => {
  if (visible.value) nextTick(() => { recompute(); startObserver() })
})

defineExpose({ show })
</script>

<style scoped>
.tour-overlay {
  position: fixed; inset: 0; z-index: 9997;
}
.tour-svg-mask { position: fixed; inset: 0; pointer-events: none; }
.tour-highlight {
  border: 2px solid var(--el-color-primary, #3b82f6);
  border-radius: 8px;
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.15);
  pointer-events: none;
  transition: all 0.2s ease;
}
.tour-pulse {
  animation: tour-pulse-anim 1.8s ease-in-out infinite;
}
@keyframes tour-pulse-anim {
  0%, 100% { box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.15); }
  50% { box-shadow: 0 0 0 8px rgba(59, 130, 246, 0.05); }
}

.tour-card {
  position: fixed; z-index: 10000;
  width: 360px; max-width: calc(100vw - 24px);
  background: var(--bg-card, #fff); border-radius: 12px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.18);
  padding: 14px 16px 12px;
}
.tour-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 4px; }
.tour-progress { display: flex; gap: 6px; }
.tp-dot { width: 22px; height: 4px; border-radius: 2px; background: var(--border-color-lighter, #e5e7eb); cursor: pointer; transition: all 0.2s; }
.tp-dot.active { background: var(--el-color-primary, #3b82f6); width: 32px; }
.tp-dot.done { background: var(--el-color-success, #22c55e); }
.tour-body { padding: 6px 4px 12px; }
.tour-illust { display: flex; align-items: center; justify-content: center; height: 110px; margin-bottom: 4px; }
:deep(.tour-svg) { width: 100px; height: 100px; }
.tour-title { font-size: 16px; font-weight: 700; margin: 4px 0 6px; color: var(--text-primary, #1f2937); }
.tour-desc { font-size: 13px; color: var(--text-regular, #4b5563); line-height: 1.6; margin: 0 0 10px; }
.tour-bullets { list-style: none; padding: 8px 12px; margin: 0; background: var(--bg-tag-plain, #f3f4f6); border-radius: 6px; }
.tour-bullets li { display: flex; align-items: flex-start; gap: 6px; padding: 3px 0; font-size: 12px; color: var(--text-regular, #4b5563); }
.tb-check { color: var(--el-color-success, #22c55e); margin-top: 2px; flex-shrink: 0; }
.tour-footer { display: flex; align-items: center; justify-content: space-between; padding-top: 8px; border-top: 1px solid var(--border-color-lighter, #e5e7eb); }
.tour-step-hint { font-size: 12px; color: var(--text-secondary, #6b7280); }
.tour-step-hint strong { color: var(--text-primary, #1f2937); }
.tour-actions { display: flex; gap: 8px; }

.tour-fade-enter-active, .tour-fade-leave-active { transition: opacity 0.25s; }
.tour-fade-enter-from, .tour-fade-leave-to { opacity: 0; }
.tour-card-enter-active, .tour-card-leave-active { transition: all 0.3s; }
.tour-card-enter-from { opacity: 0; transform: translateY(8px) scale(0.96); }
.tour-card-leave-to { opacity: 0; transform: translateY(-4px) scale(0.98); }
</style>
