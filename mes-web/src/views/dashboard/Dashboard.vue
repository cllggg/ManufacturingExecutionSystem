<template>
  <div class="dashboard">
    <!-- Loading Skeleton -->
    <template v-if="!loaded">
      <div class="welcome-section">
        <div class="skeleton-block" style="width: 300px; height: 28px; border-radius: 4px;" />
        <div class="skeleton-block" style="width: 100px; height: 24px; border-radius: 12px;" />
      </div>
      <div class="stats-row">
        <div v-for="i in 4" :key="i" class="skeleton-card stat-card">
          <div class="skeleton-block" style="width: 60%; height: 16px; margin-bottom: 12px;" />
          <div class="skeleton-block" style="width: 40%; height: 32px; margin-bottom: 8px;" />
          <div class="skeleton-block" style="width: 50%; height: 14px;" />
        </div>
      </div>
    </template>

    <!-- Content -->
    <template v-if="loaded">
    <!-- 顶部欢迎区域 -->
    <div class="welcome-section">
      <div class="welcome-text">
        <div class="bilingual-title lg">
          <span class="divider" />
          <span class="zh">{{ greeting }}，欢迎回到生产管理系统</span>
          <span class="en">Production Dashboard</span>
        </div>
        <p class="welcome-time">{{ currentTime }}</p>
      </div>
      <div class="connection-status">
        <el-tooltip :content="`当前数据范围：${scopeLabel}`" placement="bottom">
          <el-tag size="small" :type="scope === 'self' ? 'warning' : scope === 'team' ? 'success' : 'primary'" effect="dark">
            <el-icon style="vertical-align: -2px; margin-right: 2px;">
              <User v-if="scope === 'self'" />
              <Connection v-else-if="scope === 'team'" />
              <DataAnalysis v-else />
            </el-icon>
            视图：{{ scopeLabel }}
          </el-tag>
        </el-tooltip>
        <span class="dashboard-freshness" :title="`最后更新：${lastUpdated}`">
          <span class="dot" :class="stale ? 'warning' : ''" />
          <span>{{ freshText }}</span>
        </span>
        <el-divider direction="vertical" />
        <el-button text size="small" :icon="Refresh" @click="fetchData">刷新</el-button>
        <el-divider direction="vertical" />
        <span class="status-dot" :class="connected ? 'online' : 'offline'" />
        <span class="status-text">{{ connected ? '实时连接' : '连接中...' }}</span>
      </div>
    </div>

    <!-- B3.2: 异常 SLA 告警条 -->
    <transition name="el-fade-in">
      <el-alert
        v-if="slaAlert.visible"
        :type="slaAlert.type"
        :title="slaAlert.title"
        :description="slaAlert.desc"
        show-icon
        :closable="false"
        class="sla-alert"
      >
        <template #default>
          <div class="sla-alert-content">
            <div class="sla-alert-text">
              <div class="sla-alert-title">{{ slaAlert.title }}</div>
              <div class="sla-alert-desc">{{ slaAlert.desc }}</div>
            </div>
            <el-button type="primary" size="small" @click="goTo('/exceptions')">立即处理 →</el-button>
          </div>
        </template>
      </el-alert>
    </transition>

    <!-- 统计卡片 -->
    <div class="stats-row">
      <el-card class="stat-card" shadow="hover">
        <div class="stat-content">
          <div class="stat-info">
            <p class="stat-label">生产中工单</p>
            <p class="stat-value primary">{{ fmtThousands(data.production?.inProcessWorkOrders ?? 0) }}</p>
            <p class="stat-sub">今日计划: {{ fmtQty(data.production?.todayPlanQty ?? 0) }}</p>
          </div>
          <div class="stat-icon-wrap primary">
            <el-icon :size="32"><Document /></el-icon>
          </div>
        </div>
      </el-card>
      <el-card class="stat-card" shadow="hover">
        <div class="stat-content">
          <div class="stat-info">
            <p class="stat-label">今日良品数</p>
            <p class="stat-value success">{{ fmtQty(data.production?.todayGoodQty ?? 0) }}</p>
            <p class="stat-sub">达成率: {{ fmtPercent(data.production?.todayYield ?? 0) }}</p>
          </div>
          <div class="stat-icon-wrap success">
            <el-icon :size="32"><Check /></el-icon>
          </div>
        </div>
      </el-card>
      <el-card class="stat-card" shadow="hover">
        <div class="stat-content">
          <div class="stat-info">
            <p class="stat-label">今日不良</p>
            <p class="stat-value danger">{{ fmtQty(data.production?.todayDefectQty ?? 0) }}</p>
            <p class="stat-sub">不良率: {{ fmtPercent(defectRate) }}</p>
          </div>
          <div class="stat-icon-wrap danger">
            <el-icon :size="32"><Warning /></el-icon>
          </div>
        </div>
      </el-card>
      <el-card class="stat-card" shadow="hover">
        <div class="stat-content">
          <div class="stat-info">
            <p class="stat-label">待处理异常</p>
            <p class="stat-value warning">{{ fmtThousands(data.exception?.pendingCount ?? 0) }}</p>
            <p class="stat-sub">含 {{ fmtThousands(data.exception?.timeoutCount ?? 0) }} 条超时</p>
          </div>
          <div class="stat-icon-wrap warning">
            <el-icon :size="32"><AlarmClock /></el-icon>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 快捷操作 -->
    <el-card shadow="never" class="quick-actions-card">
      <template #header>
        <span class="section-title">快捷操作</span>
      </template>
      <div class="quick-actions">
        <el-button class="action-btn" @click="goTo('/work-orders')">
          <el-icon><Document /></el-icon>
          <span>工单管理</span>
        </el-button>
        <el-button class="action-btn" type="primary" @click="goTo('/reports')">
          <el-icon><Edit /></el-icon>
          <span>生产报工</span>
        </el-button>
        <el-button class="action-btn" type="warning" @click="goTo('/quality')">
          <el-icon><Warning /></el-icon>
          <span>质量管理</span>
        </el-button>
        <el-button class="action-btn" type="danger" @click="goTo('/exceptions')">
          <el-icon><AlarmClock /></el-icon>
          <span>异常处理</span>
        </el-button>
        <el-button class="action-btn" type="success" @click="goTo('/master-data')">
          <el-icon><DataBoard /></el-icon>
          <span>基础资料</span>
        </el-button>
      </div>
    </el-card>

    <!-- 产线占用状态 -->
    <el-card shadow="never" class="quick-actions-card">
      <template #header>
        <div class="card-header-row">
          <span class="section-title">产线占用状态</span>
          <el-tag size="small" effect="plain" type="info">{{ lineStatus.length }} 条</el-tag>
        </div>
      </template>
      <div v-if="lineStatus.length > 0" class="line-grid">
        <div v-for="l in lineStatus" :key="l.lineId || l.id" class="line-tile" :class="l.busy ? 'busy' : 'idle'">
          <div class="lt-name">{{ l.lineName || l.name }}</div>
          <el-tag :type="l.busy ? 'danger' : 'success'" size="small" effect="dark">
            {{ l.busy ? '占用' : '空闲' }}
          </el-tag>
          <div class="lt-meta" v-if="l.currentWorkOrderNo">{{ l.currentWorkOrderNo }}</div>
        </div>
      </div>
      <el-empty v-else description="暂无产线数据" :image-size="60" />
    </el-card>

    <!-- 图表区域 -->
    <div class="charts-row">
      <el-card class="chart-card" shadow="hover">
        <template #header><span class="section-title">今日良率</span></template>
        <div class="chart-container">
          <v-chart :option="yieldOption" style="height: 280px" />
        </div>
      </el-card>
      <el-card class="chart-card" shadow="hover">
        <template #header><span class="section-title">异常状态分布</span></template>
        <div class="chart-container">
          <v-chart :option="exceptionOption" style="height: 280px" />
        </div>
      </el-card>
    </div>

    <div class="charts-row">
      <el-card class="chart-card chart-card-wide" shadow="hover">
        <template #header>
          <div class="card-header-row">
            <span class="section-title">
              近 {{ trendDays }} 日产量与良率趋势
              <el-tag v-if="isMockTrend" type="warning" size="small" effect="plain" class="mock-tag">演示数据</el-tag>
            </span>
            <el-radio-group v-model="trendDays" size="small" @change="loadTrend">
              <el-radio-button :value="7">7日</el-radio-button>
              <el-radio-button :value="14">14日</el-radio-button>
              <el-radio-button :value="30">30日</el-radio-button>
            </el-radio-group>
          </div>
        </template>
        <div class="chart-container">
          <v-chart :option="trendOption" style="height: 320px" />
        </div>
      </el-card>
    </div>

    <div class="charts-row">
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header-row">
            <span class="section-title">产线利用率</span>
            <el-tag size="small" effect="plain" type="info">实时</el-tag>
          </div>
        </template>
        <div class="chart-container">
          <v-chart :option="lineUtilOption" style="height: 280px" />
        </div>
      </el-card>
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <span class="section-title">
            不良代码 TOP{{ defectTopLimit }}
            <el-tag v-if="isMockDefectTop" type="warning" size="small" effect="plain" class="mock-tag">演示数据</el-tag>
          </span>
        </template>
        <div class="chart-container">
          <v-chart :option="defectTopOption" style="height: 280px" />
        </div>
      </el-card>
    </div>

    <div class="charts-row">
      <el-card class="chart-card" shadow="hover">
        <template #header><span class="section-title">异常等级分布</span></template>
        <div class="chart-container">
          <v-chart :option="exceptionLevelOption" style="height: 280px" />
        </div>
      </el-card>
      <!-- V3.7 工序良率柱图 -->
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header-row">
            <span class="section-title">工序良率 Top10（近 30 天）</span>
            <el-tag v-if="operationQuality.length === 0" type="info" size="small" effect="plain">暂无工序报工数据</el-tag>
            <el-radio-group v-model="opDays" size="small" @change="loadOperationQuality">
              <el-radio-button :value="7">7日</el-radio-button>
              <el-radio-button :value="30">30日</el-radio-button>
              <el-radio-button :value="90">90日</el-radio-button>
            </el-radio-group>
          </div>
        </template>
        <div class="chart-container">
          <v-chart :option="operationQualityOption" style="height: 280px" />
        </div>
      </el-card>
      <!-- V3.9 设备 OEE 排行 -->
      <el-card class="chart-card" shadow="hover">
        <template #header>
          <div class="card-header-row">
            <span class="section-title">设备 OEE 排行（近 30 天）</span>
            <el-tag v-if="equipmentOEE.length === 0" type="info" size="small" effect="plain">暂无设备报工数据</el-tag>
            <el-radio-group v-model="eqDays" size="small" @change="loadEquipmentOEE">
              <el-radio-button :value="7">7日</el-radio-button>
              <el-radio-button :value="30">30日</el-radio-button>
              <el-radio-button :value="90">90日</el-radio-button>
            </el-radio-group>
            <!-- V3.11 - 跳转到设备 OEE 深钻页 -->
            <el-button text type="primary" size="small" @click="$router.push('/equipment-oee')">
              <el-icon><DataAnalysis /></el-icon>设备深钻
            </el-button>
          </div>
        </template>
        <div class="chart-container">
          <v-chart :option="equipmentOEEOption" style="height: 280px" />
        </div>
      </el-card>
      <el-card class="chart-card" shadow="hover">
        <template #header><span class="section-title">关键指标速览</span></template>
        <div class="kpi-list">
          <div class="kpi-item">
            <span class="kpi-label">今日开工数</span>
            <span class="kpi-value">{{ fmtThousands(data.production?.todayStartCount ?? 0) }}</span>
          </div>
          <div class="kpi-item">
            <span class="kpi-label">今日完工数</span>
            <span class="kpi-value" style="color:#67c23a;">{{ fmtThousands(data.production?.todayCompleteCount ?? 0) }}</span>
          </div>
          <div class="kpi-item">
            <span class="kpi-label">平均工时(h)</span>
            <span class="kpi-value">{{ data.quality?.avgWorkHours ?? 0 }}</span>
          </div>
          <div class="kpi-item">
            <span class="kpi-label">返工率</span>
            <span class="kpi-value" style="color:#e6a23c;">{{ fmtPercent(data.quality?.reworkRate ?? 0) }}</span>
          </div>
          <div class="kpi-item">
            <span class="kpi-label">报废率</span>
            <span class="kpi-value" style="color:#f56c6c;">{{ fmtPercent(data.quality?.scrapRate ?? 0) }}</span>
          </div>
          <div class="kpi-item">
            <span class="kpi-label">异常按时关闭率</span>
            <span class="kpi-value" style="color:#409eff;">{{ fmtPercent((data.exception?.onTimeCloseRate ?? 0) / 100) }}</span>
          </div>
        </div>
      </el-card>
    </div>
  </template>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { dashboardApi } from '@/api'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, GaugeChart, LineChart, BarChart } from 'echarts/charts'
import { TooltipComponent, TitleComponent, LegendComponent, GridComponent } from 'echarts/components'
import { ElNotification } from 'element-plus'
import { Document, Check, Warning, AlarmClock, Edit, DataBoard, Refresh, User, Connection, DataAnalysis } from '@element-plus/icons-vue'
import { useEchartsTheme } from '@/composables/useEchartsTheme'
import { wsClient } from '@/utils/websocket'
import { useBusinessEvent } from '@/utils/event-bus'
import { fmtThousands, fmtQty, fmtPercent } from '@/utils/number-format'
import { useViewScope } from '@/composables/useViewScope'

use([CanvasRenderer, PieChart, GaugeChart, LineChart, BarChart, TooltipComponent, TitleComponent, LegendComponent, GridComponent])

const router = useRouter()
const { palette: paletteOf, applyTo: applyEchartsTheme } = useEchartsTheme()

const data = reactive({
  production: null as any,
  quality: null as any,
  exception: null as any
})

const loaded = ref(false)
const lineStatus = ref<any[]>([])
const trendDays = ref(7)
const defectTopLimit = 5
// V3.7 工序良率图
const opDays = ref(30)
const operationQuality = ref<any[]>([])
// V3.9 设备 OEE 排行
const eqDays = ref(30)
const equipmentOEE = ref<any[]>([])
const trendData = ref<any[]>([])
const defectTopData = ref<any[]>([])
const lineUtilData = ref<any[]>([])
const exceptionLevelData = ref<any>(null)

const connected = ref(false)
const currentTime = ref('')

// B3.2: SLA 告警提示
// 严格区分 "已超时"（timeoutCount）与 "未超时但待处理"（pending - timeout）
// 避免文案说"另有 N 条待处理"导致用户误把两条累加
const slaAlert = computed(() => {
  const ex = data.exception || {}
  const timeout = Number(ex.timeoutCount || 0)
  const pending = Number(ex.pendingCount || 0)
  const normalPending = Math.max(pending - timeout, 0)
  if (timeout > 0) {
    return {
      visible: true,
      type: 'error',
      title: `${timeout} 条异常已超时未处理`,
      desc: `另有 ${normalPending} 条未超时但待处理，请尽快分派给责任人，避免影响生产。`
    }
  }
  if (pending >= 5) {
    return {
      visible: true,
      type: 'warning',
      title: `当前 ${pending} 条异常待处理`,
      desc: '超过安全水位（5 条），建议立即分派处理。'
    }
  }
  return { visible: false, type: 'info', title: '', desc: '' }
})

// C1: 数据新鲜度指示
const lastUpdated = ref('')
const freshSeconds = ref(0)
let freshTimer: any = null
const freshText = computed(() => {
  if (!lastUpdated.value) return '未加载'
  if (freshSeconds.value < 5) return '刚刚更新'
  if (freshSeconds.value < 60) return `${freshSeconds.value} 秒前更新`
  return `${Math.floor(freshSeconds.value / 60)} 分钟前更新`
})
const stale = computed(() => freshSeconds.value >= 60)

// A1: 检测当前是否在使用演示数据（任一图表的真实数据为空）
const isMockTrend = computed(() => trendData.value.length === 0)
const isMockLineUtil = computed(() => lineUtilData.value.length === 0)
const isMockDefectTop = computed(() => defectTopData.value.length === 0)
const isMockExceptionLevel = computed(() => !exceptionLevelData.value)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const defectRate = computed(() => {
  const good = data.production?.todayGoodQty ?? 0
  const defect = data.production?.todayDefectQty ?? 0
  const total = good + defect
  return total > 0 ? defect / total : 0
})

const yieldOption = computed(() => {
  const p = paletteOf()
  return applyEchartsTheme({
    tooltip: { formatter: '{b}: {c}%' },
    series: [{
      type: 'gauge',
      startAngle: 200,
      endAngle: -20,
      center: ['50%', '55%'],
      radius: '85%',
      min: 0,
      max: 100,
      axisLine: {
        lineStyle: {
          width: 20,
          color: [
            [data.production?.todayYield ? data.production.todayYield / 100 : 0.85, p.success],
            [1, p.splitLine]
          ]
        }
      },
      pointer: { length: '60%', width: 4, itemStyle: { color: p.text } },
      detail: {
        fontSize: 24,
        formatter: '{value}%',
        color: p.text
      },
      data: [{ value: data.production?.todayYield ?? 85 }]
    }]
  })
})

const exceptionOption = computed(() => {
  const p = paletteOf()
  return applyEchartsTheme({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '50%'],
      label: { show: true, formatter: '{b}\n{d}%', color: p.textSub },
      // 严格互斥：已超时 是 待处理 的子集，需拆分避免累加
      data: [
        { value: Math.max(Number(data.exception?.timeoutCount || 0), 0), name: '已超时', itemStyle: { color: p.danger } },
        { value: Math.max(Number(data.exception?.pendingCount || 0) - Number(data.exception?.timeoutCount || 0), 0), name: '待处理(未超时)', itemStyle: { color: p.warning } },
        { value: data.exception?.acceptedCount ?? 0, name: '受理中', itemStyle: { color: p.primary } },
        { value: data.exception?.processedCount ?? 0, name: '已处理', itemStyle: { color: p.success } }
      ].filter(d => d.value > 0)
    }]
  })
})

// 近 N 日产量/良率趋势
const trendOption = computed(() => {
  const p = paletteOf()
  const dataSrc = trendData.value.length > 0 ? trendData.value : buildDemoTrend()
  const dates = dataSrc.map(d => d.date)
  const planSeries = dataSrc.map(d => d.planQty)
  const goodSeries = dataSrc.map(d => d.goodQty)
  const defectSeries = dataSrc.map(d => d.defectQty)
  const yieldSeries = dataSrc.map(d => Number(d.yield || 0))
  return applyEchartsTheme({
    tooltip: { trigger: 'axis', axisPointer: { type: 'cross' } },
    legend: { data: ['计划', '合格', '不良', '良率'], right: 10, top: 0 },
    grid: { left: 50, right: 60, top: 40, bottom: 30 },
    xAxis: { type: 'category', boundaryGap: false, data: dates },
    yAxis: [
      { type: 'value', name: '数量', position: 'left' },
      { type: 'value', name: '良率%', position: 'right', max: 100, splitLine: { show: false } }
    ],
    series: [
      { name: '计划', type: 'line', smooth: true, data: planSeries, itemStyle: { color: p.info }, areaStyle: { opacity: 0.05 } },
      { name: '合格', type: 'line', smooth: true, data: goodSeries, itemStyle: { color: p.success } },
      { name: '不良', type: 'bar', data: defectSeries, itemStyle: { color: p.danger }, barWidth: 14 },
      { name: '良率', type: 'line', yAxisIndex: 1, smooth: true, data: yieldSeries, itemStyle: { color: p.primary }, lineStyle: { width: 2, type: 'dashed' } }
    ]
  })
})

// 产线利用率
const lineUtilOption = computed(() => {
  const p = paletteOf()
  const arr = lineUtilData.value.length > 0 ? lineUtilData.value : buildDemoLineUtil()
  return applyEchartsTheme({
    tooltip: { trigger: 'axis', formatter: (pp: any) => `${pp[0].name}<br/>利用率：${pp[0].value}%` },
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value', max: 100 },
    yAxis: { type: 'category', data: arr.map((a: any) => a.lineName), axisLine: { show: false } },
    series: [{
      type: 'bar',
      data: arr.map((a: any) => ({
        value: a.utilization,
        itemStyle: {
          color: a.utilization >= 80 ? p.success : a.utilization >= 50 ? p.warning : p.info,
          borderRadius: [0, 4, 4, 0]
        }
      })),
      label: { show: true, position: 'right', formatter: '{c}%', color: p.textSub },
      barWidth: 18
    }]
  })
})

// 不良 TOP
const defectTopOption = computed(() => {
  const p = paletteOf()
  const arr = defectTopData.value.length > 0 ? defectTopData.value : buildDemoDefectTop()
  const palette = [p.danger, p.warning, p.info, p.splitLine, p.textSub]
  return applyEchartsTheme({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: arr.map((a: any) => a.name), axisLine: { show: false } },
    series: [{
      type: 'bar',
      data: arr.map((a: any, i: number) => ({
        value: a.count,
        itemStyle: { color: palette[i] || p.primary, borderRadius: [0, 4, 4, 0] }
      })),
      label: { show: true, position: 'right', color: p.textSub },
      barWidth: 16
    }]
  })
})

// 异常等级分布
const exceptionLevelOption = computed(() => {
  const p = paletteOf()
  const d = exceptionLevelData.value || buildDemoExceptionLevel()
  return applyEchartsTheme({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['35%', '65%'],
      center: ['50%', '45%'],
      label: { formatter: '{b}\n{c}', color: p.textSub },
      data: [
        { value: d.L1 ?? 0, name: 'L1 提示', itemStyle: { color: p.level.L1 } },
        { value: d.L2 ?? 0, name: 'L2 一般', itemStyle: { color: p.level.L2 } },
        { value: d.L3 ?? 0, name: 'L3 严重', itemStyle: { color: p.level.L3 } },
        { value: d.L4 ?? 0, name: 'L4 紧急', itemStyle: { color: p.level.L4 } }
      ].filter(x => x.value > 0)
    }]
  })
})

// V3.7 工序良率柱图(双 y 轴:左=良率%,右=报工数)
const operationQualityOption = computed(() => {
  const p = paletteOf()
  const data = operationQuality.value || []
  if (data.length === 0) {
    return applyEchartsTheme({
      title: { text: '尚无工序报工数据,请先在工单上做工序报工', left: 'center', top: 'middle', textStyle: { color: p.textSub, fontSize: 13, fontWeight: 'normal' } }
    })
  }
  const names = data.map(d => d.operationName || `工序#${d.operationId}`)
  const yields = data.map(d => Number(d.yieldRate ?? 0))
  const qty = data.map(d => Number(d.reportQty ?? 0))
  // 良率<90 标红,90-95 标黄,>95 标绿
  const colors = yields.map(v => v >= 95 ? p.success : v >= 90 ? p.warning : p.danger)
  return applyEchartsTheme({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params: any[]) => {
        const y = params.find(pp => pp.seriesName === '良率')
        const r = params.find(pp => pp.seriesName === '报工数')
        const d = data[params[0].dataIndex]
        return `<b>${params[0].axisValue}</b><br/>` +
          `良率: <b>${y?.value ?? 0}%</b><br/>` +
          `报工数: <b>${d.reportQty}</b><br/>` +
          `合格: ${d.goodQty} / 不良: ${d.defectQty}<br/>` +
          `报工次数: ${d.reportCount}`
      }
    },
    legend: { bottom: 0, data: ['良率', '报工数'] },
    grid: { left: 50, right: 50, top: 30, bottom: 40 },
    xAxis: { type: 'category', data: names, axisLabel: { rotate: 25, color: p.textSub, fontSize: 11 } },
    yAxis: [
      { type: 'value', name: '良率(%)', max: 100, axisLabel: { formatter: '{value}%', color: p.textSub } },
      { type: 'value', name: '报工数', axisLabel: { color: p.textSub } }
    ],
    series: [
      {
        name: '良率', type: 'bar', yAxisIndex: 0, data: yields.map((v, i) => ({ value: v, itemStyle: { color: colors[i] } })),
        label: { show: true, position: 'top', formatter: '{c}%', color: p.textSub, fontSize: 10 },
        barWidth: '40%'
      },
      {
        name: '报工数', type: 'line', yAxisIndex: 1, data: qty,
        smooth: true, symbol: 'circle', symbolSize: 6, lineStyle: { color: p.info, width: 2 },
        itemStyle: { color: p.info }
      }
    ]
  })
})

// V3.9 设备 OEE 柱图(双 y 轴:左=OEE分数,右=报工量)
const equipmentOEEOption = computed(() => {
  const p = paletteOf()
  const data = equipmentOEE.value || []
  if (data.length === 0) {
    return applyEchartsTheme({
      title: { text: '尚无设备报工数据,请先在工单上关联设备报工', left: 'center', top: 'middle', textStyle: { color: p.textSub, fontSize: 13, fontWeight: 'normal' } }
    })
  }
  const names = data.map(d => d.equipmentName || `设备#${d.equipmentId}`)
  const oees = data.map(d => Number(d.oeeScore ?? 0))
  const qty = data.map(d => Number(d.reportQty ?? 0))
  // OEE ≥ 85 绿, 70-85 黄, <70 红 (世界级 85%, 中位 60-70%, 应淘汰 <40%)
  const colors = oees.map(v => v >= 85 ? p.success : v >= 60 ? p.warning : p.danger)
  return applyEchartsTheme({
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params: any[]) => {
        const o = params.find(pp => pp.seriesName === 'OEE')
        const r = params.find(pp => pp.seriesName === '报工量')
        const d = data[params[0].dataIndex]
        return `<b>${params[0].axisValue}</b>` +
          (d.lineName ? `<br/>产线: ${d.lineName}` : '') +
          `<br/>OEE: <b>${o?.value ?? 0}</b> (质量 ${d.qualityRate}% × 利用率 ${(Number(d.utilization ?? 0) * 100).toFixed(1)}%)` +
          `<br/>报工量: <b>${d.reportQty}</b>` +
          `<br/>合格: ${d.goodQty} / 不良: ${d.defectQty}` +
          `<br/>报工次数: ${d.reportCount} · 活跃天数: ${d.activeDays}`
      }
    },
    legend: { bottom: 0, data: ['OEE', '报工量'] },
    grid: { left: 50, right: 50, top: 30, bottom: 40 },
    xAxis: { type: 'category', data: names, axisLabel: { rotate: 25, color: p.textSub, fontSize: 11 } },
    yAxis: [
      { type: 'value', name: 'OEE', max: 100, axisLabel: { formatter: '{value}', color: p.textSub } },
      { type: 'value', name: '报工量', axisLabel: { color: p.textSub } }
    ],
    series: [
      {
        name: 'OEE', type: 'bar', yAxisIndex: 0, data: oees.map((v, i) => ({ value: v, itemStyle: { color: colors[i] } })),
        label: { show: true, position: 'top', formatter: '{c}', color: p.textSub, fontSize: 10 },
        markLine: {
          symbol: 'none',
          lineStyle: { color: p.info, type: 'dashed' },
          data: [{ yAxis: 85, name: '世界级' }]
        },
        barWidth: '40%'
      },
      {
        name: '报工量', type: 'line', yAxisIndex: 1, data: qty,
        smooth: true, symbol: 'circle', symbolSize: 6, lineStyle: { color: p.info, width: 2 },
        itemStyle: { color: p.info }
      }
    ]
  })
})

const goTo = (path: string) => {
  router.push(path)
}

const updateTime = () => {
  const now = new Date()
  const dateStr = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
  const timeStr = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`
  currentTime.value = `${dateStr} ${timeStr}`
}

const fetchData = async () => {
  // 即使后端某些接口不存在，也能在第一次成功时立即展示数据
  const results = await Promise.allSettled([
    dashboardApi.production(),
    dashboardApi.quality(),
    dashboardApi.exception(),
    dashboardApi.lineStatus?.() || Promise.reject('no lineStatus api')
  ])
  if (results[0].status === 'fulfilled') data.production = results[0].value.data.data
  if (results[1].status === 'fulfilled') data.quality = results[1].value.data.data
  if (results[2].status === 'fulfilled') data.exception = results[2].value.data.data
  if (results[3].status === 'fulfilled') {
    lineStatus.value = results[3].value.data.data || []
  } else {
    // 接口不存在或失败：使用产线数据 + 工单数据推断
    await buildLineStatusFallback()
  }
  // C1: 记录最后更新时间
  lastUpdated.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
  freshSeconds.value = 0
  if (freshTimer) clearInterval(freshTimer)
  freshTimer = setInterval(() => { freshSeconds.value++ }, 1000)
  loaded.value = true
  // 加载辅助数据（趋势/排行/利用率/等级）
  loadTrend()
  loadAuxiliary()
}

const loadTrend = async () => {
  try {
    const res = await dashboardApi.productionTrend(trendDays.value)
    trendData.value = res.data.data || []
  } catch {
    trendData.value = []
  }
}

const loadAuxiliary = async () => {
  // 产线利用率
  try {
    const r = await dashboardApi.lineUtilization()
    lineUtilData.value = r.data.data || []
  } catch {
    // 兜底：从产线占用状态推断
    lineUtilData.value = (lineStatus.value || []).map(l => ({
      lineName: l.lineName || l.name,
      utilization: l.busy ? 85 : 20
    }))
  }
  // 不良 TOP
  try {
    const r = await dashboardApi.defectTop(defectTopLimit)
    defectTopData.value = r.data.data || []
  } catch {
    defectTopData.value = []
  }
  // 异常等级
  try {
    const r = await dashboardApi.exceptionByLevel()
    exceptionLevelData.value = r.data.data
  } catch {
    exceptionLevelData.value = null
  }
  // V3.7 工序良率
  loadOperationQuality()
  // V3.9 设备 OEE
  loadEquipmentOEE()
}

// V3.7 加载工序良率
const loadOperationQuality = async () => {
  try {
    const r = await dashboardApi.operationQuality(opDays.value)
    operationQuality.value = r.data.data || []
  } catch {
    operationQuality.value = []
  }
}

// V3.9 加载设备 OEE
const loadEquipmentOEE = async () => {
  try {
    const r = await dashboardApi.equipmentOEE(eqDays.value)
    equipmentOEE.value = r.data.data || []
  } catch {
    equipmentOEE.value = []
  }
}

const buildDemoTrend = () => {
  const arr: any[] = []
  for (let i = trendDays.value - 1; i >= 0; i--) {
    const d = new Date()
    d.setDate(d.getDate() - i)
    const plan = 800 + Math.floor(Math.random() * 300)
    const good = Math.floor(plan * (0.92 + Math.random() * 0.06))
    const defect = plan - good
    arr.push({
      date: `${d.getMonth() + 1}/${d.getDate()}`,
      planQty: plan,
      goodQty: good,
      defectQty: defect,
      yield: ((good / plan) * 100).toFixed(1)
    })
  }
  return arr
}

const buildDemoLineUtil = () => {
  const names = ['L1 组装线', 'L2 包装线', 'L3 注塑线', 'L4 喷涂线']
  return names.map(n => ({ lineName: n, utilization: Math.floor(40 + Math.random() * 60) }))
}

const buildDemoDefectTop = () => [
  { name: '外观划伤', count: 23 },
  { name: '尺寸偏差', count: 18 },
  { name: '色差', count: 12 },
  { name: '焊接不良', count: 8 },
  { name: '其他', count: 4 }
]

const buildDemoExceptionLevel = () => ({ L1: 5, L2: 3, L3: 2, L4: 1 })

const buildLineStatusFallback = async () => {
  try {
    const res = await import('@/api').then(m => m.workOrderApi.page({ pageNo: 1, pageSize: 200 }))
    const woList = res.data.data.records || []
    const lineRes = await import('@/api').then(m => m.masterDataApi.lines())
    const lines = lineRes.data.data || []
    lineStatus.value = lines.map((l: any) => {
      const cur = woList.find((w: any) => w.lineId === l.id && (w.status === 'in_process' || w.status === 'released'))
      return {
        lineId: l.id,
        lineName: l.name,
        busy: !!cur,
        currentWorkOrderNo: cur?.workOrderNo
      }
    })
  } catch {
    lineStatus.value = []
  }
}

let timer: any
let clockTimer: any
let unsubscribeWs: (() => void) | null = null
let unsubscribeScope: (() => void) | null = null
let lastRefreshAt = 0
let pendingRefresh: any = null
const REFRESH_THROTTLE = 5000  // 22: 5 秒内多次 WS 推送只触发一次实际拉取

// 节流刷新：5 秒内多次触发只执行最后一次（避免刷屏）
const smartRefresh = (reason?: string) => {
  const now = Date.now()
  const elapsed = now - lastRefreshAt
  if (elapsed >= REFRESH_THROTTLE) {
    lastRefreshAt = now
    if (reason) console.debug('[Dashboard] smart refresh:', reason)
    fetchData()
  } else {
    if (pendingRefresh) clearTimeout(pendingRefresh)
    pendingRefresh = setTimeout(() => {
      lastRefreshAt = Date.now()
      fetchData()
      pendingRefresh = null
    }, REFRESH_THROTTLE - elapsed)
  }
}

// 视图范围（我的/本班/全部）
const { scope, scopeLabel } = useViewScope()
const onScopeChange = () => { fetchData() }

onMounted(() => {
  updateTime()
  fetchData()
  timer = setInterval(fetchData, 30000)
  clockTimer = setInterval(updateTime, 1000)
  // 22: 订阅业务事件总线（节流刷新）
  unsubscribeWs = useBusinessEvent('dashboard:refresh', (p) => smartRefresh(p.reason))
  // 同步显示连接状态
  connected.value = wsClient.isConnected()
  const statusTimer = setInterval(() => { connected.value = wsClient.isConnected() }, 2000)
  // 卸载时一并清掉
  onUnmounted(() => clearInterval(statusTimer))
  // 视图范围切换时刷新
  const handler = () => onScopeChange()
  window.addEventListener('mes:scope-change', handler)
  unsubscribeScope = () => window.removeEventListener('mes:scope-change', handler)
})

onUnmounted(() => {
  clearInterval(timer)
  clearInterval(clockTimer)
  clearInterval(freshTimer)
  unsubscribeWs?.()
  unsubscribeScope?.()
})
</script>

<style scoped>
.dashboard {
  padding: 0;
}

/* 欢迎区域 */
.welcome-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}
.welcome-text h2 {
  margin: 0 0 4px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}
.welcome-time {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}
.connection-status {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--bg-tag-plain);
  padding: 6px 14px;
  border-radius: 20px;
}

/* C1: 数据新鲜度指示 */
.dashboard-freshness .dot.warning { background: var(--color-warning); }

/* B3.2: SLA 告警 */
.sla-alert { margin-bottom: 12px; border-radius: 6px; }
.sla-alert :deep(.el-alert__content) { display: flex; align-items: center; }
.sla-alert-content { display: flex; align-items: center; justify-content: space-between; gap: 16px; width: 100%; }
.sla-alert-text { flex: 1; }
.sla-alert-title { font-size: 14px; font-weight: 600; color: var(--text-primary); }
.sla-alert-desc { font-size: 12px; color: var(--text-secondary); margin-top: 2px; }
.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.status-dot.online {
  background: #67c23a;
  box-shadow: 0 0 6px rgba(103, 194, 58, 0.6);
}
.status-dot.offline {
  background: #909399;
}
.status-text {
  font-size: 12px;
  color: #606266;
}

/* 统计卡片 */
.stats-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}
.stat-card {
  border-radius: 8px;
  transition: transform 0.2s, box-shadow 0.2s;
}
.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}
.stat-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat-info {
  flex: 1;
}
.stat-label {
  font-size: 13px;
  color: var(--text-secondary);
  margin: 0 0 4px;
}
.stat-value {
  font-size: 28px;
  font-weight: 700;
  margin: 0 0 4px;
}
.stat-sub {
  font-size: 12px;
  color: var(--text-placeholder);
  margin: 0;
}
.primary { color: var(--color-primary); }
.success { color: var(--color-success); }
.danger  { color: var(--color-danger); }
.warning { color: var(--color-warning); }
.stat-icon-wrap {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.stat-icon-wrap.primary { background: var(--el-color-primary-light-9); color: var(--color-primary); }
.stat-icon-wrap.success { background: var(--el-color-success-light-9); color: var(--color-success); }
.stat-icon-wrap.danger  { background: var(--el-color-danger-light-9);  color: var(--color-danger); }
.stat-icon-wrap.warning { background: var(--el-color-warning-light-9); color: var(--color-warning); }

/* 快捷操作 */
.quick-actions-card {
  margin-bottom: 16px;
  border-radius: 8px;
}
.section-title {
  font-size: 15px;
  font-weight: 600;
}
.quick-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.action-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 20px;
  font-size: 14px;
  border-radius: 8px;
  transition: all 0.2s;
}
.action-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* 图表 */
.charts-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

/* 15: 移动端响应式适配 */
@media (max-width: 1024px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
  .charts-row { grid-template-columns: 1fr; }
  .kpi-list { grid-template-columns: 1fr; }
}
@media (max-width: 640px) {
  .stats-row { grid-template-columns: 1fr; gap: 10px; }
  .welcome-section { flex-direction: column; align-items: flex-start; gap: 10px; }
  .welcome-text h2 { font-size: 18px; }
  .quick-actions { grid-template-columns: 1fr 1fr; }
  .stat-value { font-size: 22px; }
  .stat-icon-wrap { width: 44px; height: 44px; }
  .stat-icon-wrap .el-icon { font-size: 22px; }
  .chart-card :deep(.echarts) { height: 220px !important; }
  .quick-actions { grid-template-columns: repeat(2, 1fr); gap: 10px; }
}
.chart-card {
  border-radius: 8px;
}
.chart-container {
  width: 100%;
}
.card-header-row { display: flex; align-items: center; justify-content: space-between; }
.line-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 12px;
}
.line-tile {
  border: 1px solid var(--border-color-light);
  border-radius: 8px;
  padding: 12px 14px;
  background: var(--bg-tag-plain);
  display: flex;
  flex-direction: column;
  gap: 6px;
  transition: all 0.2s;
}
.line-tile:hover { box-shadow: var(--shadow-hover); }
.line-tile.busy { border-color: #fbc4c4; background: #fef5f5; }
.line-tile.idle { border-color: #c2e7b0; background: #f5fbf0; }
.lt-name { font-size: 14px; font-weight: 600; color: var(--text-primary); }
.lt-meta { font-size: 12px; color: var(--text-secondary); font-family: monospace; }
.chart-card-wide { grid-column: 1 / -1; }
.kpi-list { display: grid; grid-template-columns: 1fr 1fr; gap: 14px 24px; padding: 12px 8px; }
.kpi-item { display: flex; justify-content: space-between; align-items: center; padding: 10px 14px; background: var(--bg-tag-plain); border-radius: 6px; }
.kpi-label { font-size: 13px; color: var(--text-regular); }
.kpi-value { font-size: 18px; font-weight: 700; color: var(--text-primary); }

/* A1: 演示数据标签 */
.mock-tag { margin-left: 8px; vertical-align: middle; font-weight: 500; }
.chart-card :deep(.el-card__header) { padding: 12px 16px; }
</style>