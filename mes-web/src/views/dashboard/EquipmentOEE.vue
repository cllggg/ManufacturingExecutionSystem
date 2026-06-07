<template>
  <div class="equipment-oee-page">
    <!-- 头部筛选 -->
    <el-card class="filter-card" shadow="never">
      <div class="filter-row">
        <div class="filter-item">
          <span class="label">设备</span>
          <el-select v-model="equipmentId" filterable placeholder="选择设备" style="width: 320px" @change="loadDetail">
            <el-option
              v-for="e in equipmentList"
              :key="e.id"
              :label="`[${e.code}] ${e.name}${e.lineName ? ' · ' + e.lineName : ''}`"
              :value="e.id"
            />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="label">时间窗</span>
          <el-radio-group v-model="days" @change="loadDetail">
            <el-radio-button :value="7">近 7 天</el-radio-button>
            <el-radio-button :value="30">近 30 天</el-radio-button>
            <el-radio-button :value="90">近 90 天</el-radio-button>
          </el-radio-group>
        </div>
        <el-button @click="loadDetail" :loading="loading" icon="Refresh">刷新</el-button>
      </div>
    </el-card>

    <el-empty v-if="!equipmentId" description="请选择设备以查看 OEE 深钻详情" :image-size="120" />

    <template v-else>
      <!-- 设备本体信息 -->
      <el-card v-if="detail.equipmentId" class="info-card" shadow="hover">
        <div class="equipment-info">
          <div class="info-main">
            <div class="info-title">
              <span class="code">[{{ detail.equipmentCode }}]</span>
              <span class="name">{{ detail.equipmentName }}</span>
              <el-tag v-if="detail.status" :type="statusTagType(detail.status)" size="small">
                {{ statusLabel(detail.status) }}
              </el-tag>
            </div>
            <div class="info-sub">
              <span>所属产线：<b>{{ detail.lineName || '—' }}</b></span>
              <span>规格：<b>{{ detail.spec || '—' }}</b></span>
            </div>
          </div>
          <div class="info-stats">
            <div class="stat-cell">
              <div class="num" :class="oeeLevel(detail.oeeScore)">{{ detail.oeeScore || 0 }}</div>
              <div class="label">OEE 总分</div>
              <div class="sub" :class="deltaClass(detail.oeeDelta)">
                环比 {{ deltaPrefix(detail.oeeDelta) }}{{ formatDelta(detail.oeeDelta) }} pt
              </div>
            </div>
            <div class="stat-cell">
              <div class="num">{{ detail.qualityRate || 0 }}%</div>
              <div class="label">质量合格率</div>
              <div class="sub" :class="deltaClass(detail.qualityDelta)">
                环比 {{ deltaPrefix(detail.qualityDelta) }}{{ formatDelta(detail.qualityDelta) }} pt
              </div>
            </div>
            <div class="stat-cell">
              <div class="num">{{ detail.utilization || 0 }}%</div>
              <div class="label">活跃度</div>
            </div>
            <div class="stat-cell">
              <div class="num">{{ detail.totalReportQty || 0 }}</div>
              <div class="label">报工总数</div>
              <div class="sub muted">上周期 {{ detail.prevReportCount || 0 }} 次</div>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 趋势图 -->
      <el-row :gutter="16" class="row-cards">
        <el-col :xs="24" :lg="14">
          <el-card shadow="hover">
            <template #header>
              <span class="section-title">日报工 / 质量趋势</span>
            </template>
            <v-chart :option="trendOption" style="height: 320px" autoresize />
          </el-card>
        </el-col>
        <el-col :xs="24" :lg="10">
          <el-card shadow="hover">
            <template #header>
              <span class="section-title">健康度指标</span>
            </template>
            <div class="metric-list">
              <div class="metric-row">
                <span class="m-label">报工次数</span>
                <span class="m-value">{{ detail.reportCount || 0 }} 次</span>
              </div>
              <div class="metric-row">
                <span class="m-label">活跃天数</span>
                <span class="m-value">{{ detail.activeDays || 0 }} / {{ detail.days || 30 }} 天</span>
              </div>
              <div class="metric-row">
                <span class="m-label">良品数</span>
                <span class="m-value text-success">{{ detail.totalGoodQty || 0 }}</span>
              </div>
              <div class="metric-row">
                <span class="m-label">不良数</span>
                <span class="m-value text-danger">{{ detail.totalDefectQty || 0 }}</span>
              </div>
              <div class="metric-row">
                <span class="m-label">期间异常</span>
                <span class="m-value text-warning">{{ detail.exceptionCount || 0 }} 次</span>
              </div>
              <div class="metric-row">
                <span class="m-label">期间不良记录</span>
                <span class="m-value">{{ detail.defectCount || 0 }} 条</span>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 最近异常 -->
      <el-card class="row-cards" shadow="hover">
        <template #header>
          <div class="card-header-row">
            <span class="section-title">最近 5 条异常</span>
            <el-tag v-if="!detail.recentExceptions || detail.recentExceptions.length === 0" type="info" size="small" effect="plain">
              暂无异常
            </el-tag>
          </div>
        </template>
        <el-table v-if="detail.recentExceptions && detail.recentExceptions.length" :data="detail.recentExceptions" stripe>
          <el-table-column prop="exceptionNo" label="异常编号" width="180" />
          <el-table-column prop="typeName" label="类型" min-width="160" />
          <el-table-column label="等级" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="levelTagType(row.level)" size="small" effect="light">{{ row.level }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="excStatusTagType(row.status)" size="small" effect="light">{{ excStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="上报时间" width="180">
            <template #default="{ row }">
              {{ formatTime(row.createdTime) }}
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- V3.11 健康度预警事件 -->
      <el-card class="row-cards" shadow="hover">
        <template #header>
          <div class="card-header-row">
            <span class="section-title">健康度预警</span>
            <el-radio-group v-model="alertStatus" size="small" @change="loadAlerts">
              <el-radio-button value="open">待处理</el-radio-button>
              <el-radio-button value="acknowledged">已确认</el-radio-button>
              <el-radio-button value="resolved">已解决</el-radio-button>
            </el-radio-group>
          </div>
        </template>
        <el-alert
          v-if="alerts.length === 0"
          type="success" :closable="false" show-icon
          title="该设备暂无相关预警,运行健康"
        />
        <el-table v-else :data="alerts" stripe>
          <el-table-column label="级别" width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="alertSevType(row.severity)" size="small" effect="light">{{ sevLabel(row.severity) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
          <el-table-column prop="content" label="详情" min-width="280" show-overflow-tooltip />
          <el-table-column label="触发时间" width="170">
            <template #default="{ row }">{{ formatTime(row.triggeredAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'open'" text type="primary" @click="ackAlert(row)">确认</el-button>
              <el-button v-if="row.status !== 'resolved'" text type="success" @click="resolveAlert(row)">标记解决</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { dashboardApi, masterDataApi, equipmentAlertApi } from '@/api'

const equipmentId = ref<number | undefined>(undefined)
const equipmentList = ref<any[]>([])
const days = ref(30)
const loading = ref(false)
const detail = ref<any>({})

const trendOption = computed(() => {
  const data = detail.value.trend || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['报工数', '合格数', '不良数', '合格率(%)'] },
    grid: { left: 50, right: 50, bottom: 50, top: 30 },
    xAxis: { type: 'category', data: data.map((d: any) => d.date) },
    yAxis: [
      { type: 'value', name: '数量', position: 'left' },
      { type: 'value', name: '合格率%', position: 'right', max: 100 }
    ],
    series: [
      { name: '报工数', type: 'bar', data: data.map((d: any) => d.reportQty) },
      { name: '合格数', type: 'bar', data: data.map((d: any) => d.goodQty) },
      { name: '不良数', type: 'bar', data: data.map((d: any) => d.defectQty) },
      { name: '合格率(%)', type: 'line', yAxisIndex: 1, smooth: true, data: data.map((d: any) => d.qualityRate) }
    ]
  }
})

const statusTagType = (s: string) => ({ active: 'success', maintain: 'warning', scrapped: 'danger' } as any)[s] || 'info'
const statusLabel = (s: string) => ({ active: '运行中', maintain: '维护中', scrapped: '已报废' } as any)[s] || s
const levelTagType = (lv: string) => ({ L1: 'info', L2: '', L3: 'warning', L4: 'danger' } as any)[lv] || ''
const excStatusTagType = (s: string) => ({ open: 'danger', handling: 'warning', closed: 'success' } as any)[s] || 'info'
const excStatusLabel = (s: string) => ({ open: '待处理', handling: '处理中', closed: '已关闭' } as any)[s] || s
const oeeLevel = (v: number) => v >= 80 ? 'oee-good' : v >= 60 ? 'oee-warn' : 'oee-bad'
const formatTime = (t: string) => t ? new Date(t).toLocaleString('zh-CN') : '—'

const loadEquipmentList = async () => {
  try {
    const r = await masterDataApi.equipment()
    equipmentList.value = r.data.data || []
  } catch {
    equipmentList.value = []
  }
}

const loadDetail = async () => {
  if (!equipmentId.value) return
  loading.value = true
  try {
    const r = await dashboardApi.equipmentOEEDetail(equipmentId.value, days.value)
    detail.value = r.data.data || {}
  } catch (e) {
    detail.value = {}
  } finally {
    loading.value = false
  }
  loadAlerts()
}

// V3.11 - 预警事件
const alerts = ref<any[]>([])
const alertStatus = ref('open')
const alertSevType = (s: string) => ({ info: '', warn: 'warning', error: 'danger' } as any)[s] || 'info'
const sevLabel = (s: string) => ({ info: '提示', warn: '警告', error: '严重' } as any)[s] || s

const loadAlerts = async () => {
  if (!equipmentId.value) return
  try {
    const r = await equipmentAlertApi.list({ equipmentId: equipmentId.value, status: alertStatus.value })
    alerts.value = r.data.data || []
  } catch {
    alerts.value = []
  }
}

const ackAlert = async (row: any) => {
  await equipmentAlertApi.ack(row.id)
  ElMessage.success('已确认')
  loadAlerts()
}
const resolveAlert = async (row: any) => {
  await equipmentAlertApi.resolve(row.id)
  ElMessage.success('已标记解决')
  loadAlerts()
}

// V3.12 - 同比/环比辅助
const deltaClass = (n: any) => {
  const v = Number(n || 0)
  if (v > 0) return 'up'
  if (v < 0) return 'down'
  return 'flat'
}
const deltaPrefix = (n: any) => {
  const v = Number(n || 0)
  if (v > 0) return '+'
  return ''
}
const formatDelta = (n: any) => {
  const v = Number(n || 0)
  return v.toFixed(2)
}

onMounted(() => {
  loadEquipmentList()
})
</script>

<style scoped>
.equipment-oee-page {
  padding: 16px;
}
.filter-card { margin-bottom: 16px; }
.filter-row {
  display: flex; align-items: center; gap: 24px; flex-wrap: wrap;
}
.filter-item { display: flex; align-items: center; gap: 8px; }
.filter-item .label { font-size: 14px; color: #606266; }

.info-card { margin-bottom: 16px; }
.equipment-info {
  display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 24px;
}
.info-title { font-size: 18px; display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.info-title .code { color: #909399; }
.info-title .name { font-weight: 600; }
.info-sub { display: flex; gap: 24px; color: #606266; font-size: 13px; }
.info-sub b { color: #303133; }
.info-stats { display: flex; gap: 32px; }
.stat-cell { text-align: center; }
.stat-cell .num { font-size: 28px; font-weight: 600; line-height: 1; color: #303133; }
.stat-cell .label { font-size: 12px; color: #909399; margin-top: 6px; }
.stat-cell .sub { font-size: 11px; color: #c0c4cc; margin-top: 2px; }
.stat-cell .sub.up { color: #67c23a; }
.stat-cell .sub.down { color: #f56c6c; }
.stat-cell .sub.flat { color: #909399; }
.stat-cell .sub.muted { color: #c0c4cc; }
.oee-good { color: #67c23a; }
.oee-warn { color: #e6a23c; }
.oee-bad { color: #f56c6c; }

.row-cards { margin-bottom: 16px; }
.section-title { font-weight: 600; }

.metric-list { padding: 8px 0; }
.metric-row {
  display: flex; justify-content: space-between; padding: 10px 4px;
  border-bottom: 1px dashed #ebeef5;
}
.metric-row:last-child { border-bottom: none; }
.m-label { color: #909399; }
.m-value { font-weight: 600; color: #303133; }
.text-success { color: #67c23a; }
.text-danger { color: #f56c6c; }
.text-warning { color: #e6a23c; }
</style>
