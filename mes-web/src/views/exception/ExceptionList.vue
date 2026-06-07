<template>
  <div class="exception-page">
    <!-- 页面一级标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">异常管理</span>
        <span class="en">Exception Management</span>
      </div>
      <p class="page-desc">上报生产异常 → 受理 → 处理 → 关闭 全流程闭环。L1(提示)/ L2(一般)/ L3(严重)/ L4(紧急) 四级分类</p>
    </div>

    <!-- 操作指引 -->
    <el-alert
      title="异常管理：上报生产异常 → 受理 → 处理 → 关闭。异常等级 L1(提示) / L2(一般) / L3(严重) / L4(紧急)。支持暂停关联工单。"
      type="warning"
      show-icon
      :closable="true"
      class="guide-banner"
    />

    <ScopeBar />

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stats-row">
      <el-col :span="6">
        <el-card shadow="never" class="stat-card total">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">异常总数</span>
              <span class="stat-value">{{ stats?.total ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><AlarmClock /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card danger">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">待处理</span>
              <span class="stat-value">{{ stats?.pending ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><WarningFilled /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card warning">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">受理中</span>
              <span class="stat-value">{{ stats?.accepted ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><Refresh /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card success">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">本月关闭</span>
              <span class="stat-value">{{ stats?.closed ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><CircleCheck /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline @submit.prevent="handleSearch">
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="异常编号/工单号/描述" style="width: 220px;" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" style="width: 130px;" clearable>
            <el-option label="待处理" value="pending" />
            <el-option label="受理中" value="accepted" />
            <el-option label="已处理" value="processed" />
            <el-option label="已关闭" value="closed" />
          </el-select>
        </el-form-item>
        <el-form-item label="异常等级">
          <el-select v-model="query.level" placeholder="全部等级" style="width: 120px;" clearable>
            <el-option label="L1 提示" value="L1" />
            <el-option label="L2 一般" value="L2" />
            <el-option label="L3 严重" value="L3" />
            <el-option label="L4 紧急" value="L4" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
        <el-form-item style="float: right;">
          <el-button v-permission="['exception:export']" icon="Download" :loading="exporting" @click="onExport">导出</el-button>
          <el-button type="danger" icon="AlarmClock" @click="showCreate = true">上报异常</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 异常列表 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            <div class="bilingual-title">
              <span class="divider" />
              <span class="zh">异常记录</span>
              <span class="en">Exception Records</span>
            </div>
          </span>
          <el-tag type="info" size="small" effect="plain">共 {{ total }} 条记录</el-tag>
        </div>
      </template>

      <el-table
        :data="tableData"
        v-loading="loading"
        stripe
        empty-text="暂无异常记录"
        :row-class-name="rowClass"
        @header-dragend="tablePrefs.saveColumnWidth(...arguments as any)"
        @sort-change="onSortChange"
      >
        <el-table-column prop="exceptionNo" label="异常编号" width="160" sortable="custom">
          <template #default="{ row }">
            <span class="exception-no">{{ row.exceptionNo }}</span>
          </template>
        </el-table-column>
        <el-table-column label="异常等级" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="levelTag(row.exceptionLevel)" size="small" effect="dark">
              {{ row.exceptionLevel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="异常类型" width="150">
          <template #default="{ row }">
            {{ row.exceptionTypeName || ('ID:' + row.exceptionTypeId) }}
          </template>
        </el-table-column>
        <el-table-column prop="description" label="异常描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small" effect="light">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理时限 (SLA)" width="220" align="center">
          <template #default="{ row }">
            <div v-if="row.status !== 'closed' && row.status !== 'processed'" :class="slaClass(row)">
              <span class="sla-bar"><span :style="{ width: slaPercent(row) + '%' }" /></span>
              <span class="sla-text">{{ deadlineText(row) }}</span>
            </div>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="reportedTime" label="上报时间" width="170" />
        <el-table-column label="操作" min-width="220" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'pending'"
              text type="primary"
              @click="handleAccept(row)"
              title="受理异常，开始处理"
            >
              受理
            </el-button>
            <el-button
              v-if="row.status === 'accepted'"
              text type="warning"
              @click="handleProcess(row)"
              title="填写处理结果"
            >
              处理
            </el-button>
            <el-button
              v-if="row.status === 'processed'"
              text type="success"
              @click="handleClose(row)"
              title="确认异常已解决，关闭记录"
            >
              关闭
            </el-button>
            <span v-if="row.status === 'closed'" class="closed-text">已关闭</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 空状态 -->
      <EmptyState
        v-if="!loading && tableData.length === 0"
        variant="exception"
        :title="hasFilter ? '没有找到匹配的异常' : '当前没有需要处理的异常'"
        :desc="hasFilter ? '试着清除筛选条件或换个时间范围。' : '太好了，这意味着产线一切正常运转。如发现设备故障、物料短缺或品质异常，请及时上报。'"
        :suggestions="emptySuggestions"
      >
        <template #action>
          <el-button type="danger" icon="AlarmClock" @click="showCreate = true">上报异常</el-button>
        </template>
      </EmptyState>

      <!-- 分页 -->
      <div v-if="total > 0" class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </el-card>

    <!-- 上报异常对话框 -->
    <CreateExceptionDialog v-model:visible="showCreate" @success="handleSuccess" />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount, onUnmounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { AlarmClock, WarningFilled, Refresh, CircleCheck } from '@element-plus/icons-vue'
import { exceptionApi } from '@/api'
import { useTablePrefs } from '@/utils/table-prefs'
import { useViewScope } from '@/composables/useViewScope'
import EmptyState from '@/components/EmptyState.vue'
import ScopeBar from '@/components/ScopeBar.vue'
import CreateExceptionDialog from './CreateExceptionDialog.vue'

const loading = ref(false)
const exporting = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const showCreate = ref(false)

const stats = reactive({
  total: 0, pending: 0, accepted: 0, closed: 0
})

const query = reactive({
  pageNo: 1, pageSize: 20, status: '', level: '', keyword: '', sortProp: '', sortOrder: ''
})
const hasFilter = computed(() => !!(query.keyword || query.status || query.level))
const emptySuggestions = computed(() => {
  if (hasFilter.value) {
    return [
      { text: '清除状态/等级/关键字筛选，看全部异常', tag: '筛选' },
      { text: '切换到「全部」数据范围（不一定是当前班组上报的）', tag: '范围' }
    ]
  }
  return [
    { text: '设备故障选择「设备类」并标记为严重/紧急', tag: '类型' },
    { text: '附上照片能帮助维修人员快速定位（30KB ~ 5MB）', tag: '附件' },
    { text: '提交后班组长会立即收到通知，紧急情况会电话提醒', tag: '时效' }
  ]
})
const tablePrefs = useTablePrefs('exception-list')
const onSortChange = (s: any) => {
  query.sortProp = s.prop || ''
  query.sortOrder = s.order || ''
  tablePrefs.saveSort({ prop: s.prop, order: s.order } as any)
  handleSearch()
}

const fetchData = async () => {
  loading.value = true
  try {
    const params: any = { pageNo: query.pageNo, pageSize: query.pageSize }
    if (query.status) params.status = query.status
    if (query.level) params.level = query.level
    if (query.keyword) params.keyword = query.keyword
    // 视图范围：self → assignee=me；team → lineId
    Object.assign(params, apiParams.value)
    const res = await exceptionApi.page(params)
    const records = res.data.data.records || []
    tableData.value = records
    total.value = res.data.data.total

    // 计算统计
    stats.total = total.value
    stats.pending = records.filter((r: any) => r.status === 'pending').length
    stats.accepted = records.filter((r: any) => r.status === 'accepted').length
    stats.closed = records.filter((r: any) => r.status === 'closed').length
  } catch {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const levelTag = (l: string) => {
  const map: any = { L1: 'info', L2: 'warning', L3: 'danger', L4: '' }
  return map[l] || 'info'
}
const statusLabel = (s: string) => {
  const map: any = { pending: '待处理', accepted: '受理中', processed: '已处理', closed: '已关闭' }
  return map[s] || s
}
const statusTag = (s: string) => {
  const map: any = { pending: 'danger', accepted: 'warning', processed: 'primary', closed: 'success' }
  return map[s] || 'info'
}

// 处理时限（设计文档 §5.4.4 / §5.4.5）
const LEVEL_DEADLINE_HOURS: Record<string, number> = { L1: 24, L2: 8, L3: 4, L4: 1 }

const calcDeadline = (row: any): Date | null => {
  if (!row.reportedTime) return null
  const start = new Date(row.reportedTime).getTime()
  if (isNaN(start)) return null
  const hours = LEVEL_DEADLINE_HOURS[row.exceptionLevel] ?? 8
  return new Date(start + hours * 3600 * 1000)
}

const isOverdue = (row: any) => {
  if (row.status === 'closed' || row.status === 'processed') return false
  const d = calcDeadline(row)
  return d ? d.getTime() < Date.now() : false
}

const remainingMs = (row: any) => {
  const d = calcDeadline(row)
  return d ? d.getTime() - Date.now() : 0
}

const deadlineText = (row: any) => {
  if (row.status === 'closed' || row.status === 'processed') return '—'
  const ms = remainingMs(row)
  if (ms <= 0) {
    const overMs = -ms
    const h = Math.floor(overMs / 3600000)
    const m = Math.floor((overMs % 3600000) / 60000)
    return `超时 ${h}小时${m}分`
  }
  const h = Math.floor(ms / 3600000)
  const m = Math.floor((ms % 3600000) / 60000)
  if (h > 0) return `剩余 ${h}小时${m}分`
  const s = Math.floor((ms % 60000) / 1000)
  return `剩余 ${m}分${s}秒`
}

const deadlineTag = (row: any) => {
  if (row.status === 'closed' || row.status === 'processed') return 'success'
  const ms = remainingMs(row)
  if (ms <= 0) return 'danger'
  if (ms <= 1800000) return 'danger' // 30 分钟内
  if (ms <= 3600000) return 'warning' // 1 小时内
  return 'info'
}

const rowClass = ({ row }: { row: any }) => {
  if (isOverdue(row)) return 'row-overdue'
  const ms = remainingMs(row)
  if (row.status !== 'closed' && row.status !== 'processed' && ms <= 1800000) return 'row-warning'
  return ''
}

// B3.1: SLA 视觉化（带进度条）
const slaPercent = (row: any) => {
  if (row.status === 'closed' || row.status === 'processed') return 100
  const ms = remainingMs(row)
  if (ms <= 0) return 100
  const hours = LEVEL_DEADLINE_HOURS[row.exceptionLevel] ?? 8
  return Math.max(8, Math.min(100, Math.round(((hours * 3600000 - ms) / (hours * 3600000)) * 100)))
}
const slaClass = (row: any) => {
  if (isOverdue(row)) return 'sla-cell overdue'
  const ms = remainingMs(row)
  if (ms <= 1800000) return 'sla-cell danger'
  if (ms <= 3600000) return 'sla-cell warning'
  return 'sla-cell normal'
}

// 倒计时刷新（每 10 秒重算剩余时间）
const now = ref(Date.now())
let timer: any = null
onMounted(() => {
  timer = setInterval(() => { now.value = Date.now() }, 10000)
})
onBeforeUnmount(() => { if (timer) clearInterval(timer) })

const handleSearch = () => { query.pageNo = 1; fetchData() }
const handleReset = () => { query.status = ''; query.level = ''; query.keyword = ''; query.pageNo = 1; fetchData() }

const handleAccept = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确认受理异常「${row.exceptionNo}」？受理后将由您跟进处理。`,
      '受理确认',
      { type: 'warning', confirmButtonText: '确认受理', cancelButtonText: '取消' }
    )
    await exceptionApi.accept(row.id)
    ElMessage.success('已受理异常')
    fetchData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message) ElMessage.error(e.message)
  }
}

const handleProcess = async (row: any) => {
  try {
    // V4.1 如果异常暂停了工单，提示是否恢复工单
    const hasPaused = row.isPausedWorkOrder && row.workOrderId
    const { value } = await ElMessageBox.prompt(
      '请输入处理结果，说明异常原因及解决方案',
      '处理异常 - ' + row.exceptionNo,
      {
        inputPlaceholder: '请详细描述处理过程和结果',
        confirmButtonText: '提交处理',
        cancelButtonText: '取消',
        inputType: 'textarea'
      }
    )
    if (value) {
      let resumeWo = false
      if (hasPaused) {
        try {
          await ElMessageBox.confirm(
            '该异常曾暂停关联工单，是否在处理后恢复工单生产？',
            '恢复工单',
            { confirmButtonText: '恢复工单', cancelButtonText: '暂不恢复', type: 'info' }
          )
          resumeWo = true
        } catch { /* 用户选择暂不恢复 */ }
      }
      await exceptionApi.process(row.id, value, resumeWo)
      ElMessage.success(resumeWo ? '异常已处理，工单已恢复' : '异常已处理')
      fetchData()
    }
  } catch { /* cancelled */ }
}

const handleClose = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确认关闭异常 [${row.exceptionNo}]？关闭后不可恢复。`,
      '关闭确认',
      { confirmButtonText: '确认关闭', cancelButtonText: '取消', type: 'info' }
    )
    await exceptionApi.close(row.id)
    ElMessage.success('异常已关闭')
    fetchData()
  } catch { /* cancelled */ }
}

const handleSuccess = () => { showCreate.value = false; fetchData() }

// 视图范围：self 自动按 assignee 过滤；team 按 lineId
const { apiParams } = useViewScope()
const onScopeChange = () => { query.pageNo = 1; fetchData() }

// 28: 按当前筛选导出
const exceptionExportColumns: ExportColumn[] = [
  { label: '异常编号', key: 'exceptionNo' },
  { label: '工单号', key: 'workOrderId' },
  { label: '异常等级', key: 'exceptionLevel' },
  { label: '异常类型', key: 'exceptionTypeId' },
  { label: '描述', key: 'description' },
  { label: '状态', key: 'status' },
  { label: '受理人', key: 'assignedTo' },
  { label: '上报时间', key: 'reportedTime' }
]
const onExport = async () => {
  exporting.value = true
  try {
    await exportByCurrent({
      name: '异常',
      columns: exceptionExportColumns,
      query: { ...query, ...apiParams.value },
      fetcher: async (params) => {
        const res = await exceptionApi.page(params)
        return { records: res.data.data.records, total: res.data.data.total }
      }
    })
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  fetchData()
  window.addEventListener('mes:scope-change', onScopeChange)
})
onUnmounted(() => {
  window.removeEventListener('mes:scope-change', onScopeChange)
})
</script>

<style scoped>
/* Page-specific overrides only */
.exception-page {
  padding: 0;
}
.row-overdue {
  background-color: #fef0f0 !important;
}
.row-overdue td {
  background-color: #fef0f0 !important;
  border-color: #fbc4c4 !important;
}
.row-warning {
  background-color: #fdf6ec !important;
}
.row-warning td {
  background-color: #fdf6ec !important;
}
.deadline-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}
.blink-icon {
  color: #f56c6c;
  animation: blinker 1s linear infinite;
}
@keyframes blinker {
  50% { opacity: 0.3; }
}
.muted {
  color: #c0c4cc;
}
.closed-text {
  color: #909399;
  font-size: 13px;
}
</style>