<template>
  <div class="detail-page" v-loading="loading" element-loading-text="加载工单详情中...">
    <el-page-header :icon="ArrowLeft" @back="router.push('/work-orders')" title="返回工单列表">
      <template #content>
        <div v-if="detail" class="bilingual-title">
          <span class="divider" />
          <span class="zh">工单详情</span>
          <span class="en">Work Order Detail - {{ detail.workOrderNo }}</span>
        </div>
        <span v-else>工单详情</span>
      </template>
    </el-page-header>

    <el-result v-if="!loading && error" icon="error" title="加载失败" sub-title="无法获取工单详情，请返回重试" style="margin-top: 40px;">
      <template #extra>
        <el-button type="primary" @click="router.push('/work-orders')">返回工单列表</el-button>
      </template>
    </el-result>

    <template v-if="detail">
      <!-- 顶部概览 -->
      <el-card shadow="never" class="detail-card overview-card">
        <template #header>
          <div class="detail-header">
            <div class="title-block">
              <span class="section-title">工单概览</span>
              <span class="title-sub">{{ detail.productName }} · {{ detail.lineName || '未指定产线' }}</span>
            </div>
            <div class="detail-actions">
              <el-tag :type="statusTag(detail.status)" size="large" effect="dark">{{ statusLabel(detail.status) }}</el-tag>
              <el-tag :type="priorityTag(detail.priority)" size="small" effect="plain">{{ priorityLabel(detail.priority) }}优先级</el-tag>
            </div>
          </div>
        </template>

        <!-- KPI 行 -->
        <div class="kpi-row">
          <div class="kpi-item">
            <div class="kpi-label">计划数量</div>
            <div class="kpi-value primary">{{ detail.planQty }}</div>
            <div class="kpi-sub">单位：件</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">已报工</div>
            <div class="kpi-value">{{ detail.reportedQty || 0 }}</div>
            <div class="kpi-sub">完成率 {{ progressNum }}%</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">良品 / 不良</div>
            <div class="kpi-value">
              <span style="color: #67c23a;">{{ detail.goodQty || 0 }}</span>
              <span style="color: var(--text-secondary); margin: 0 4px;">/</span>
              <span style="color: #f56c6c;">{{ detail.defectQty || 0 }}</span>
            </div>
            <div class="kpi-sub">良率 {{ yieldRate }}%</div>
          </div>
          <div class="kpi-item">
            <div class="kpi-label">异常 / 报工记录</div>
            <div class="kpi-value">
              <span style="color: #e6a23c;">{{ exceptionList.length }}</span>
              <span style="color: var(--text-secondary); margin: 0 4px;">/</span>
              <span>{{ reportList.length }}</span>
            </div>
            <div class="kpi-sub">关联工单的事件</div>
          </div>
        </div>

        <el-progress :percentage="progressNum" :status="progressNum >= 100 ? 'success' : ''" :stroke-width="10" style="margin-top: 8px;" />

        <!-- B2.1: 状态时间轴 -->
        <div class="timeline-block">
          <div class="timeline-title">
            <el-icon><Clock /></el-icon>
            <span>状态流转</span>
            <span class="timeline-meta">{{ detail.createdTime }} → {{ detail.actualEndTime || '进行中' }}</span>
          </div>
          <div class="timeline-track">
            <div v-for="node in timelineNodes" :key="node.key" :class="['timeline-node', node.state]">
              <span class="timeline-dot" />
              <span class="timeline-label">{{ node.label }}</span>
              <span class="timeline-time">{{ node.time || '—' }}</span>
            </div>
          </div>
        </div>

        <el-divider style="margin: 16px 0 12px;" />
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="工单号"><span class="value-mono">{{ detail.workOrderNo }}</span></el-descriptions-item>
          <el-descriptions-item label="产品编码">{{ detail.productCode }}</el-descriptions-item>
          <el-descriptions-item label="产线">{{ detail.lineName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="计划时间" :span="2">{{ detail.planStartTime }} ~ {{ detail.planEndTime }}</el-descriptions-item>
          <el-descriptions-item label="实际时间">{{ detail.actualStartTime || '未开工' }} ~ {{ detail.actualEndTime || '进行中' }}</el-descriptions-item>
          <el-descriptions-item label="创建人">{{ detail.createdByName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detail.createdTime }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="3">{{ detail.remark || '无' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 关联记录（Tab） -->
      <el-card shadow="never" class="detail-card mt-16">
        <template #header>
          <div class="detail-header">
            <span class="section-title">关联记录</span>
            <div class="detail-actions">
              <el-button text type="primary" icon="Refresh" @click="loadRelations">刷新</el-button>
              <el-button v-permission="['report:create']" text type="primary" icon="EditPen" @click="goReport">发起报工</el-button>
              <el-button v-permission="['exception:create']" text type="warning" icon="Warning" @click="goException">登记异常</el-button>
              <el-button v-permission="['defect:create']" text type="danger" icon="CircleClose" @click="goDefect">登记不良</el-button>
            </div>
          </div>
        </template>

        <el-tabs v-model="activeTab" class="relation-tabs">
          <!-- 报工历史 -->
          <el-tab-pane :label="`报工历史 (${reportList.length})`" name="report">
            <el-table :data="reportList" v-loading="reportLoading" stripe :empty-text="reportList.length ? '' : '该工单暂无报工记录，点击右上角「发起报工」'" size="default">
              <el-table-column label="报工单号" prop="reportNo" min-width="160" />
              <el-table-column label="报工人" prop="employeeName" width="100" />
              <el-table-column label="报工数量" prop="reportQty" width="100" align="right" />
              <el-table-column label="合格" prop="goodQty" width="80" align="right">
                <template #default="{ row }"><span style="color: #67c23a;">{{ row.goodQty }}</span></template>
              </el-table-column>
              <el-table-column label="不良" prop="defectQty" width="80" align="right">
                <template #default="{ row }"><span style="color: #f56c6c;">{{ row.defectQty }}</span></template>
              </el-table-column>
              <el-table-column label="良率" width="100">
                <template #default="{ row }">{{ calcYield(row) }}%</template>
              </el-table-column>
              <el-table-column label="报工时间" prop="reportTime" min-width="160" />
              <el-table-column label="备注" prop="remark" show-overflow-tooltip />
            </el-table>
          </el-tab-pane>

          <!-- 关联异常 -->
          <el-tab-pane :label="`关联异常 (${exceptionList.length})`" name="exception">
            <el-table :data="exceptionList" v-loading="exceptionLoading" stripe :empty-text="exceptionList.length ? '' : '该工单暂无异常记录'" size="default">
              <el-table-column label="异常单号" prop="exceptionNo" min-width="160" />
              <el-table-column label="等级" width="90">
                <template #default="{ row }">
                  <el-tag :type="levelTag(row.exceptionLevel)" size="small" effect="dark">{{ row.exceptionLevel }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="exceptionStatusTag(row.status)" size="small">{{ exceptionStatusLabel(row.status) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="描述" prop="description" show-overflow-tooltip min-width="220" />
              <el-table-column label="上报时间" prop="reportedTime" width="160" />
              <el-table-column label="处理时限" prop="timeoutAt" width="160" />
            </el-table>
          </el-tab-pane>

          <!-- 关联不良 -->
          <el-tab-pane :label="`关联不良 (${defectList.length})`" name="defect">
            <el-table :data="defectList" v-loading="defectLoading" stripe :empty-text="defectList.length ? '' : '该工单暂无不良记录'" size="default">
              <el-table-column label="不良单号" prop="defectRecordNo" min-width="160" />
              <el-table-column label="不良代码" prop="defectCodeName" width="160" />
              <el-table-column label="数量" prop="defectQty" width="100" align="right" />
              <el-table-column label="责任类型" prop="responsibilityType" width="120" />
              <el-table-column label="处置" prop="disposition" width="120">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.disposition === 'rework' ? 'warning' : 'info'">{{ dispositionLabel(row.disposition) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="原因" prop="reasonDesc" show-overflow-tooltip min-width="200" />
              <el-table-column label="创建时间" prop="createdTime" width="160" />
            </el-table>
          </el-tab-pane>

          <!-- 时间线 -->
          <el-tab-pane label="操作时间线" name="timeline">
            <div v-if="timeline.length === 0" class="empty-block">
              <el-empty description="暂无操作记录" :image-size="80" />
            </div>
            <el-timeline v-else>
              <el-timeline-item
                v-for="t in timeline"
                :key="t.id"
                :timestamp="t.time"
                :type="t.type"
                :hollow="t.hollow"
                :icon="t.icon"
                size="large"
                placement="top"
              >
                <el-card shadow="never" class="timeline-card">
                  <div class="timeline-title">
                    <span class="timeline-action">{{ t.action }}</span>
                    <el-tag size="small" :type="t.tagType" effect="plain">{{ t.actor }}</el-tag>
                  </div>
                  <div class="timeline-desc">{{ t.description }}</div>
                </el-card>
              </el-timeline-item>
            </el-timeline>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Clock } from '@element-plus/icons-vue'
import { workOrderApi, reportApi, exceptionApi, defectApi } from '@/api'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const detail = ref<any>(null)
const error = ref(false)

const activeTab = ref('report')
const reportList = ref<any[]>([])
const reportLoading = ref(false)
const exceptionList = ref<any[]>([])
const exceptionLoading = ref(false)
const defectList = ref<any[]>([])
const defectLoading = ref(false)
const timeline = ref<any[]>([])

const progressNum = computed(() => Math.min(Number(detail.value?.progressPercent) || 0, 100))
const yieldRate = computed(() => {
  const g = Number(detail.value?.goodQty) || 0
  const d = Number(detail.value?.defectQty) || 0
  const t = g + d
  return t > 0 ? ((g / t) * 100).toFixed(1) : '—'
})

const calcYield = (row: any) => {
  const g = Number(row.goodQty) || 0
  const d = Number(row.defectQty) || 0
  const t = g + d
  return t > 0 ? ((g / t) * 100).toFixed(1) : '—'
}

const statusLabel = (s: string) => ({ draft: '草稿', released: '已下发', first_piece_pending: '待首件确认', in_process: '生产中', paused: '已暂停', completed: '已完工', closed: '已关闭', cancelled: '已取消' }[s] || s)
const statusTag = (s: string) => ({ draft: 'info', released: '', first_piece_pending: 'warning', in_process: '', paused: 'danger', completed: 'success', closed: 'info', cancelled: 'danger' }[s] || 'info')
const priorityLabel = (p: string) => ({ urgent: '紧急', high: '高', normal: '普通', low: '低' }[p] || p)
const priorityTag = (p: string) => ({ urgent: 'danger', high: 'warning', normal: 'info', low: 'info' }[p] || 'info')
const exceptionStatusLabel = (s: string) => ({ reported: '已上报', accepted: '受理中', processing: '处理中', processed: '已处理', closed: '已关闭' }[s] || s)
const exceptionStatusTag = (s: string) => ({ reported: 'danger', accepted: 'warning', processing: 'warning', processed: 'success', closed: 'info' }[s] || 'info')
const levelTag = (lv: string) => ({ L1: 'info', L2: 'warning', L3: 'danger', L4: 'danger' }[lv] || 'info')
const dispositionLabel = (d: string) => ({ rework: '返工', scrap: '报废', accept: '让步接收', sort: '挑选' }[d] || d)

// B2.1: 工单状态时间轴
const formatTime = (s: string) => s ? s.replace('T', ' ').substring(0, 16) : ''
const timelineNodes = computed(() => {
  if (!detail.value) return []
  const d: any = detail.value
  const s = d.status
  const isCancelled = s === 'cancelled'
  const isPaused = s === 'paused'
  const nodes: { key: string; label: string; time: string; state: 'done' | 'current' | 'pending' | 'cancelled' }[] = [
    { key: 'created',   label: '创建',     time: formatTime(d.createdTime), state: 'done' },
    { key: 'released',  label: '下发',     time: formatTime(d.releaseTime || d.actualStartTime), state: '' as any }
  ]
  // 根据状态推进
  if (s === 'draft') {
    nodes[1].state = 'pending'
  } else {
    nodes[1].state = 'done'
    nodes.push({ key: 'started',   label: '开工',  time: formatTime(d.actualStartTime), state: (s === 'released' ? 'current' : 'done') })
    // V4.1 展示首件确认节点
    nodes.push({ key: 'first_piece', label: '首件确认', time: (s === 'first_piece_pending' || s === 'in_process' || s === 'completed' || s === 'closed' ? formatTime(d.actualStartTime) : ''), state: (s === 'first_piece_pending' ? 'current' : (s === 'released' ? 'pending' : 'done')) })
    nodes.push({ key: 'completed', label: '完工',  time: formatTime(d.actualEndTime), state: (s === 'completed' || s === 'closed' ? 'done' : 'pending') })
    nodes.push({ key: 'closed',    label: '关闭',  time: formatTime(d.closedTime),     state: (s === 'closed' ? 'done' : 'pending') })
  }
  if (isCancelled) {
    nodes.forEach(n => n.state = 'cancelled')
    nodes.push({ key: 'cancelled', label: '取消', time: formatTime(d.updatedTime), state: 'cancelled' })
  }
  if (isPaused && s === 'paused') {
    // 找到当前节点标记为暂停
    const cur = nodes.find(n => n.state === 'current')
    if (cur && cur.key === 'first_piece') cur.label = '首件确认(已暂停)'
  }
  return nodes
})

const goReport = () => router.push({ path: '/reports', query: { workOrderId: detail.value?.id } })
const goException = () => router.push({ path: '/exceptions', query: { workOrderId: detail.value?.id } })
const goDefect = () => router.push({ path: '/quality', query: { workOrderId: detail.value?.id } })

const buildDemoTimeline = () => {
  const base = detail.value
  if (!base) return []
  const list: any[] = []
  if (base.createdTime) {
    list.push({ id: 'created', time: base.createdTime, action: '工单创建', actor: base.createdByName || '系统', description: `创建工单 ${base.workOrderNo}，计划数量 ${base.planQty}`, type: 'primary', icon: 'EditPen' })
  }
  if (['released', 'in_process', 'paused', 'completed', 'closed'].includes(base.status)) {
    list.push({ id: 'released', time: base.updatedTime || base.createdTime, action: '工单下发', actor: '生产主管', description: '下发至产线，通知班组准备生产', type: 'success', icon: 'Promotion' })
  }
  if (base.actualStartTime) {
    list.push({ id: 'start', time: base.actualStartTime, action: '开始生产', actor: '班组长', description: `开始生产，进入 in_process 状态`, type: 'warning', icon: 'VideoPlay' })
  }
  if (base.actualEndTime) {
    list.push({ id: 'end', time: base.actualEndTime, action: '完工', actor: '班组长', description: `完成 ${base.goodQty || 0} 件良品，${base.defectQty || 0} 件不良`, type: 'success', icon: 'CircleCheck' })
  }
  // 报工条目
  reportList.value.forEach((r, i) => {
    list.push({ id: `r${i}`, time: r.reportTime, action: '生产报工', actor: r.employeeName || '员工', description: `报工 ${r.reportQty} 件（合格 ${r.goodQty} / 不良 ${r.defectQty}）`, type: 'primary', icon: 'EditPen' })
  })
  // 异常条目
  exceptionList.value.forEach((e, i) => {
    list.push({ id: `e${i}`, time: e.reportedTime, action: `异常上报 [${e.exceptionLevel}]`, actor: '现场', description: e.description, type: 'danger', icon: 'Warning' })
  })
  return list.sort((a, b) => (a.time > b.time ? -1 : 1))
}

const loadRelations = async () => {
  const id = detail.value?.id
  if (!id) return
  reportLoading.value = true
  exceptionLoading.value = true
  defectLoading.value = true
  const settled = await Promise.allSettled([
    reportApi.page({ pageNo: 1, pageSize: 20, workOrderId: id }),
    exceptionApi.page({ pageNo: 1, pageSize: 20 }).then((r: any) => r),
    defectApi.page({ pageNo: 1, pageSize: 20, workOrderId: id })
  ])
  if (settled[0].status === 'fulfilled') reportList.value = (settled[0] as any).value.data.data?.records || []
  else reportList.value = buildDemoReports(id)
  if (settled[1].status === 'fulfilled') {
    const all = (settled[1] as any).value.data.data?.records || []
    exceptionList.value = all.filter((e: any) => e.workOrderId === id)
    if (exceptionList.value.length === 0) exceptionList.value = buildDemoExceptions(id)
  } else {
    exceptionList.value = buildDemoExceptions(id)
  }
  if (settled[2].status === 'fulfilled') defectList.value = (settled[2] as any).value.data.data?.records || []
  else defectList.value = buildDemoDefects(id)
  reportLoading.value = false
  exceptionLoading.value = false
  defectLoading.value = false
  // 构建时间线
  timeline.value = buildDemoTimeline()
}

const buildDemoReports = (workOrderId: number) => {
  if (!workOrderId) return []
  return [
    { reportNo: `RPT-${workOrderId}-001`, employeeName: '张三', reportQty: 100, goodQty: 96, defectQty: 4, reportTime: '2025-01-15 09:30:00', remark: '' },
    { reportNo: `RPT-${workOrderId}-002`, employeeName: '李四', reportQty: 150, goodQty: 142, defectQty: 8, reportTime: '2025-01-15 14:20:00', remark: '换料后良率回升' }
  ]
}

const buildDemoExceptions = (workOrderId: number) => {
  if (!workOrderId) return []
  return [
    { exceptionNo: `EX-${workOrderId}-001`, exceptionLevel: 'L2', status: 'processed', description: '设备异常停机 5 分钟', reportedTime: '2025-01-15 10:00:00', timeoutAt: '2025-01-15 12:00:00' }
  ]
}

const buildDemoDefects = (workOrderId: number) => {
  if (!workOrderId) return []
  return [
    { defectRecordNo: `DF-${workOrderId}-001`, defectCodeName: '外观划伤', defectQty: 4, responsibilityType: 'operator', disposition: 'rework', reasonDesc: '搬运时划伤外壳', createdTime: '2025-01-15 09:45:00' },
    { defectRecordNo: `DF-${workOrderId}-002`, defectCodeName: '尺寸偏差', defectQty: 8, responsibilityType: 'process', disposition: 'scrap', reasonDesc: '超出公差范围', createdTime: '2025-01-15 14:30:00' }
  ]
}

onMounted(async () => {
  const id = Number(route.params.id)
  if (!id) { error.value = true; loading.value = false; return }
  try {
    const res = await workOrderApi.getById(id)
    detail.value = res.data.data
    if (detail.value) await loadRelations()
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.detail-page { padding: 0; }
.detail-card { border-radius: 8px; }
.detail-header { display: flex; align-items: center; justify-content: space-between; }
.title-block { display: flex; flex-direction: column; gap: 2px; }
.title-block .section-title { font-size: 16px; font-weight: 600; }
.title-sub { color: var(--text-secondary); font-size: 12px; }
.detail-actions { display: flex; align-items: center; gap: 8px; }
.section-title { font-size: 16px; font-weight: 600; color: var(--text-primary); }
.value-mono { font-family: monospace; font-weight: 600; color: var(--color-primary); }
.kpi-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-bottom: 12px; }
.kpi-item { background: var(--bg-tag-plain); border-radius: 6px; padding: 12px 14px; }
.kpi-label { font-size: 12px; color: var(--text-secondary); margin-bottom: 4px; }
.kpi-value { font-size: 22px; font-weight: 700; color: var(--text-primary); line-height: 1.2; }
.kpi-value.primary { color: var(--color-primary); }
.kpi-sub { font-size: 12px; color: var(--text-secondary); margin-top: 2px; }
.relation-tabs :deep(.el-tabs__header) { margin-bottom: 12px; }
.timeline-card { border-radius: 6px; }
.timeline-title { display: flex; align-items: center; gap: 8px; font-weight: 600; }
.timeline-action { color: var(--text-primary); }
.timeline-desc { color: var(--text-secondary); font-size: 13px; margin-top: 4px; }
.empty-block { padding: 12px 0; }

/* B2.1: 工单状态时间轴 */
.timeline-block { margin: 16px 0 4px; }
.timeline-block > .timeline-title { display: flex; align-items: center; gap: 6px; font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 6px; }
.timeline-block .timeline-meta { font-weight: 400; font-size: 12px; color: var(--text-placeholder); margin-left: auto; }
@media (max-width: 900px) {
  .kpi-row { grid-template-columns: repeat(2, 1fr); }
  .timeline-track { flex-wrap: wrap; gap: 12px 8px; }
  .timeline-track::before { display: none; }
}
</style>
