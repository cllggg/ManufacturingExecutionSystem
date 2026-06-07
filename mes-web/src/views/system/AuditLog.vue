<template>
  <div class="page-container audit-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">操作审计日志</span>
        <span class="en">Operation Audit Log</span>
      </div>
      <p class="page-desc">记录系统内关键操作（新建 / 修改 / 删除 / 状态变更等），用于追溯责任、复盘问题、合规审计。审计日志不可篡改、不可删除。</p>
    </div>

    <!-- KPI 概览 -->
    <el-row :gutter="16" class="stats-row">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card total" shadow="hover">
          <div class="stat-inner">
            <div class="stat-info">
              <p class="stat-label">今日操作总数</p>
              <p class="stat-value count-up">{{ fmtThousands(kpi.todayTotal) }}</p>
              <p class="stat-sub">含成功 / 失败</p>
            </div>
            <el-icon :size="32" class="stat-icon"><Document /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card success" shadow="hover">
          <div class="stat-inner">
            <div class="stat-info">
              <p class="stat-label">成功操作</p>
              <p class="stat-value count-up">{{ fmtThousands(kpi.successTotal) }}</p>
              <p class="stat-sub">成功率 {{ successRate }}%</p>
            </div>
            <el-icon :size="32" class="stat-icon"><CircleCheck /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card danger" shadow="hover">
          <div class="stat-inner">
            <div class="stat-info">
              <p class="stat-label">失败操作</p>
              <p class="stat-value count-up">{{ fmtThousands(kpi.failTotal) }}</p>
              <p class="stat-sub">需关注异常</p>
            </div>
            <el-icon :size="32" class="stat-icon"><CircleClose /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card warning" shadow="hover">
          <div class="stat-inner">
            <div class="stat-info">
              <p class="stat-label">活跃操作员</p>
              <p class="stat-value count-up">{{ fmtThousands(kpi.activeOperators) }}</p>
              <p class="stat-sub">24 小时内</p>
            </div>
            <el-icon :size="32" class="stat-icon"><User /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline @submit.prevent="handleSearch">
        <el-form-item label="模块">
          <el-select v-model="query.module" placeholder="全部" style="width: 120px;" clearable>
            <el-option label="工单" value="WORK_ORDER" />
            <el-option label="报工" value="REPORT" />
            <el-option label="质量" value="QUALITY" />
            <el-option label="异常" value="EXCEPTION" />
            <el-option label="主数据" value="MASTER_DATA" />
            <el-option label="登录" value="AUTH" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作">
          <el-select v-model="query.action" placeholder="全部" style="width: 130px;" clearable filterable>
            <el-option label="新建" value="CREATE" />
            <el-option label="更新" value="UPDATE" />
            <el-option label="删除" value="DELETE" />
            <el-option label="下发" value="RELEASE" />
            <el-option label="开工" value="START" />
            <el-option label="暂停" value="PAUSE" />
            <el-option label="恢复" value="RESUME" />
            <el-option label="完工" value="COMPLETE" />
            <el-option label="关闭" value="CLOSE" />
            <el-option label="取消" value="CANCEL" />
            <el-option label="登录" value="LOGIN" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作员">
          <el-input v-model="query.operatorName" placeholder="按姓名搜索" style="width: 140px;" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" style="width: 100px;" clearable>
            <el-option label="成功" value="SUCCESS" />
            <el-option label="失败" value="FAIL" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker
            v-model="dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 360px;"
            :shortcuts="dateShortcuts"
          />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="业务编号/IP/描述" style="width: 200px;" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 快捷筛选：高频操作员 + 模块分布（来自 stats 全量数据，不随分页变化） -->
      <div v-if="topOperators.length > 0 || moduleDist.length > 0" class="quick-filter-stack">
        <!-- 第 1 行：高频操作员 -->
        <div v-if="topOperators.length > 0" class="quick-filter-row">
          <span class="qf-label"><el-icon><User /></el-icon> 高频操作员：</span>
          <el-check-tag
            v-for="op in topOperators"
            :key="op.name"
            :checked="query.operatorName === op.name"
            class="qf-chip"
            @change="(v) => onPickOperator(op.name, v as boolean)"
          >
            {{ op.name }} <span class="qf-count">{{ op.count }}</span>
          </el-check-tag>
          <el-button v-if="query.operatorName" link type="primary" size="small" class="qf-clear" @click="query.operatorName = ''; handleSearch()">
            清除操作员筛选
          </el-button>
        </div>
        <!-- 第 2 行：模块分布（独立行，避免挤压） -->
        <div v-if="moduleDist.length > 0" class="quick-filter-row">
          <span class="qf-label">模块分布：</span>
          <el-tag
            v-for="m in moduleDist"
            :key="m.module"
            :type="moduleTagType(m.module) as any"
            size="small"
            effect="plain"
            class="qf-mod"
          >
            {{ moduleLabel(m.module) }} {{ m.count }}
          </el-tag>
        </div>
      </div>
    </el-card>

    <!-- 表格 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <div>
            <span class="section-title">审计记录</span>
            <span class="table-sub">共 {{ total }} 条</span>
            <el-tag v-if="isMockData" type="warning" size="small" effect="plain" class="mock-tag">
              ⚠ 当前展示为演示数据（后端未实装）
            </el-tag>
          </div>
          <div class="card-actions">
            <el-tag v-if="autoRefresh" type="success" effect="plain" size="small">
              <span class="status-dot success" style="margin-right: 4px;" />自动刷新中
            </el-tag>
            <el-button :icon="Refresh" size="small" @click="fetchData">刷新</el-button>
            <el-button :icon="autoRefresh ? VideoPause : VideoPlay" size="small" @click="toggleAuto">
              {{ autoRefresh ? '暂停' : '开启' }}自动刷新
            </el-button>
            <el-button :icon="Download" :loading="exporting" size="small" @click="handleExport">导出</el-button>
          </div>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="records"
        stripe
        size="default"
        :empty-text="emptyText"
        @header-dragend="tablePrefs.saveColumnWidth(...arguments as any)"
        @sort-change="onSortChange"
      >
        <el-table-column prop="createdTime" label="时间" width="160" fixed="left" sortable="custom">
          <template #default="{ row }">
            <span class="time-mono">{{ formatTime(row.createdTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="模块" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="moduleTagType(row.module)">{{ moduleLabel(row.module) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <span class="audit-action-tag">{{ row.action }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="targetNo" label="业务编号" width="160">
          <template #default="{ row }">
            <span class="record-no">{{ row.targetNo || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作员" width="100">
          <template #default="{ row }">
            <el-icon size="14" style="color: var(--text-secondary); margin-right: 2px;"><User /></el-icon>
            <span>{{ row.operatorName }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="耗时" width="90">
          <template #default="{ row }">
            <span :class="['duration', row.costMs > 1000 ? 'slow' : '']">{{ row.costMs }}ms</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.status === 'SUCCESS'" type="success" size="small" effect="dark">成功</el-tag>
            <el-tooltip v-else :content="row.errorMsg || '失败'" placement="top">
              <el-tag type="danger" size="small" effect="dark">失败</el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="detail" label="描述" min-width="240" show-overflow-tooltip />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="showDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :page-sizes="[20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </el-card>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="审计详情" size="540px" destroy-on-close>
      <div v-if="current" class="detail-pane">
        <el-descriptions :column="1" border size="default">
          <el-descriptions-item label="操作时间">{{ formatTime(current.createdTime) }}</el-descriptions-item>
          <el-descriptions-item label="模块">{{ moduleLabel(current.module) }}</el-descriptions-item>
          <el-descriptions-item label="操作动作"><span class="audit-action-tag">{{ current.action }}</span></el-descriptions-item>
          <el-descriptions-item label="对象类型">{{ current.targetType }}</el-descriptions-item>
          <el-descriptions-item label="业务编号"><span class="record-no">{{ current.targetNo }}</span></el-descriptions-item>
          <el-descriptions-item label="操作员">{{ current.operatorName }} (ID: {{ current.operatorId }})</el-descriptions-item>
          <el-descriptions-item label="来源 IP">{{ current.ip }}</el-descriptions-item>
          <el-descriptions-item label="耗时">{{ current.costMs }} ms</el-descriptions-item>
          <el-descriptions-item label="结果">
            <el-tag v-if="current.status === 'SUCCESS'" type="success" effect="dark">成功</el-tag>
            <el-tag v-else type="danger" effect="dark">失败</el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="current.errorMsg" label="错误信息">
            <span class="error-text">{{ current.errorMsg }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">变更详情</el-divider>
        <pre v-if="current.detail" class="detail-json">{{ current.detail }}</pre>
        <el-empty v-else description="无变更详情" :image-size="80" />
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, CircleCheck, CircleClose, User, Search, Refresh, Download, VideoPlay, VideoPause } from '@element-plus/icons-vue'
import { auditApi, type AuditLogVO } from '@/api'
import { useTablePrefs } from '@/utils/table-prefs'
import { fmtThousands } from '@/utils/number-format'
import { exportByCurrent, type ExportColumn } from '@/utils/export-current'

const loading = ref(false)
const exporting = ref(false)
const records = ref<AuditLogVO[]>([])
const total = ref(0)
const current = ref<AuditLogVO | null>(null)
const detailVisible = ref(false)
const autoRefresh = ref(false)
// A2: 是否回退到了本地演示数据
const isMockData = ref(false)
let refreshTimer: any = null

const dateRange = ref<[string, string] | null>(null)

const query = reactive({
  pageNo: 1, pageSize: 20,
  module: '', action: '', operatorName: '', status: '', keyword: '',
  startTime: '', endTime: '',
  sortProp: 'createdTime', sortOrder: 'descending'
})
const tablePrefs = useTablePrefs('audit-log-list')
const onSortChange = (s: any) => {
  query.sortProp = s.prop || 'createdTime'
  query.sortOrder = s.order || 'descending'
  tablePrefs.saveSort({ prop: query.sortProp, order: query.sortOrder } as any)
  handleSearch()
}

const dateShortcuts = [
  { text: '近 1 小时', value: () => { const e = new Date(); return [new Date(e.getTime() - 3600 * 1000), e] } },
  { text: '今日', value: () => { const s = new Date(); s.setHours(0, 0, 0, 0); return [s, new Date()] } },
  { text: '近 7 天', value: () => { const e = new Date(); return [new Date(e.getTime() - 7 * 86400 * 1000), e] } },
  { text: '近 30 天', value: () => { const e = new Date(); return [new Date(e.getTime() - 30 * 86400 * 1000), e] } }
]

const emptyText = computed(() => loading.value ? '加载中...' : '暂无审计记录')

// KPI 与快捷筛选改用后端 stats 全量聚合（避免只反映当前页）
const kpi = reactive({
  todayTotal: 0,
  successTotal: 0,
  failTotal: 0,
  activeOperators: 0
})
const successRate = computed(() => {
  const total = kpi.successTotal + kpi.failTotal
  return total > 0 ? Math.round((kpi.successTotal / total) * 100) : 0
})

// 全量快捷筛选（来自后端聚合，不随分页变化）
const topOperators = ref<{ name: string; count: number }[]>([])
const moduleDist = ref<{ module: string; count: number }[]>([])

const moduleLabel = (m: string) => ({ WORK_ORDER: '工单', REPORT: '报工', QUALITY: '质量', EXCEPTION: '异常', MASTER_DATA: '主数据', AUTH: '登录' } as any)[m] || m
const moduleTagType = (m: string) => ({ WORK_ORDER: 'primary', REPORT: 'success', QUALITY: 'warning', EXCEPTION: 'danger', MASTER_DATA: 'info', AUTH: 'info' } as any)[m] || 'info'

// 20: 快捷筛选——前 5 高频操作员 + 当前结果模块分布
// 注：topOperators / moduleDist 来自 fetchStats 注入的全量数据，不随分页变化
const onPickOperator = (name: string, checked: boolean) => {
  query.operatorName = checked ? name : ''
  query.pageNo = 1
  handleSearch()
}

const formatTime = (s: string) => s ? s.replace('T', ' ').substring(0, 19) : '-'

const fetchData = async () => {
  loading.value = true
  try {
    const params: any = { pageNo: query.pageNo, pageSize: query.pageSize }
    if (query.module) params.module = query.module
    if (query.action) params.action = query.action
    if (query.operatorName) params.operatorName = query.operatorName
    if (query.status) params.status = query.status
    if (query.keyword) params.keyword = query.keyword
    if (query.startTime) params.startTime = query.startTime
    if (query.endTime) params.endTime = query.endTime
    const res = await auditApi.page(params)
    records.value = res.data.data.records
    total.value = res.data.data.total
    isMockData.value = false
  } catch {
    // 后端未实装时回退到本地演示数据
    records.value = mockData()
    total.value = records.value.length
    isMockData.value = true
  } finally {
    loading.value = false
  }
}

/**
 * 全量聚合统计：拉取 KPI / 快捷筛选 / 模块分布（不随分页变化）
 */
const fetchStats = async () => {
  try {
    const params: any = {}
    if (query.module) params.module = query.module
    if (query.action) params.action = query.action
    if (query.operatorName) params.operatorName = query.operatorName
    if (query.status) params.status = query.status
    if (query.keyword) params.keyword = query.keyword
    if (query.startTime) params.startTime = query.startTime
    if (query.endTime) params.endTime = query.endTime
    const res = await auditApi.stats(params)
    const s = res.data.data || {}
    kpi.todayTotal      = Number(s.todayTotal || 0)
    kpi.successTotal    = Number(s.successTotal || 0)
    kpi.failTotal       = Number(s.failTotal || 0)
    kpi.activeOperators = Number(s.activeOperators || 0)
    topOperators.value  = s.topOperators || []
    moduleDist.value    = s.moduleDist || []
  } catch {
    // stats 失败时静默（KPI/快捷筛选为空，不影响主表）
  }
}

// 本地兜底：模拟最近 24h 的若干条审计记录
const mockData = (): AuditLogVO[] => {
  const now = Date.now()
  const modules: any[] = ['WORK_ORDER', 'REPORT', 'QUALITY', 'EXCEPTION', 'MASTER_DATA', 'AUTH']
  const actions: any[] = ['CREATE', 'UPDATE', 'DELETE', 'RELEASE', 'START', 'PAUSE', 'COMPLETE', 'CLOSE']
  const ops = ['张工', '李工', '王工', '赵工', 'admin', '孙工']
  const targets: any[] = [
    { type: 'WORK_ORDER', no: 'WO20260604001' },
    { type: 'WORK_ORDER', no: 'WO20260603018' },
    { type: 'REPORT',      no: 'RP20260604001' },
    { type: 'REPORT',      no: 'RP20260603022' },
    { type: 'QUALITY',     no: 'QC20260604001' },
    { type: 'EXCEPTION',   no: 'EX20260604001' },
    { type: 'MASTER_DATA', no: 'PROD-001' }
  ]
  return Array.from({ length: 36 }, (_, i) => {
    const m = modules[i % modules.length]
    const a = actions[i % actions.length]
    const t = targets[i % targets.length]
    const success = i % 9 !== 0
    return {
      id: 1000 + i,
      module: m,
      action: a,
      targetType: t.type,
      targetId: 100 + i,
      targetNo: t.no,
      operatorId: 1 + (i % 6),
      operatorName: ops[i % ops.length],
      ip: `192.168.10.${10 + (i % 50)}`,
      costMs: 30 + Math.floor(Math.random() * 1200),
      status: success ? 'SUCCESS' : 'FAIL',
      errorMsg: success ? undefined : (i % 2 ? '工单状态不允许此操作' : '数据库唯一约束冲突'),
      detail: success
        ? JSON.stringify({ before: { status: 'DRAFT' }, after: { status: 'IN_PROCESS' } }, null, 2)
        : undefined,
      createdTime: new Date(now - i * 600 * 1000).toISOString()
    }
  })
}

const handleSearch = () => {
  if (dateRange.value) {
    query.startTime = dateRange.value[0]
    query.endTime = dateRange.value[1]
  } else {
    query.startTime = ''
    query.endTime = ''
  }
  query.pageNo = 1
  fetchData()
  fetchStats()
}

const handleReset = () => {
  query.module = ''; query.action = ''; query.operatorName = ''
  query.status = ''; query.keyword = ''; query.startTime = ''; query.endTime = ''
  query.pageNo = 1; query.pageSize = 20
  dateRange.value = null
  fetchData()
  fetchStats()
}

const toggleAuto = () => {
  autoRefresh.value = !autoRefresh.value
  if (autoRefresh.value) {
    refreshTimer = setInterval(() => { fetchData(); fetchStats() }, 10000)
    ElMessage.success('已开启 10s 自动刷新')
  } else {
    clearInterval(refreshTimer)
  }
}

const handleExport = async () => {
  if (exporting.value) return
  exporting.value = true
  try {
    await exportByCurrent({
      name: '审计日志',
      columns: [
        { label: '时间', key: 'createdTime', format: (v) => formatTime(v) },
        { label: '模块', key: 'module', format: (v) => moduleLabel(v) },
        { label: '操作', key: 'action' },
        { label: '业务编号', key: 'targetNo' },
        { label: '操作员', key: 'operatorName' },
        { label: 'IP', key: 'ip' },
        { label: '耗时ms', key: 'costMs' },
        { label: '状态', key: 'status', format: (v) => v === 'SUCCESS' ? '成功' : '失败' },
        { label: '描述', key: 'detail', format: (v, r) => (r.detail || r.errorMsg || '').replace(/[\n,]/g, ' ') }
      ],
      query,
      fetcher: async (params) => {
        const res = await auditApi.page(params)
        return { records: res.data.data.records, total: res.data.data.total }
      }
    })
  } finally {
    exporting.value = false
  }
}

const showDetail = (row: AuditLogVO) => {
  current.value = row
  detailVisible.value = true
}

onMounted(() => { fetchData(); fetchStats() })
onUnmounted(() => clearInterval(refreshTimer))
</script>

<style scoped>
.audit-page { padding: 0 4px; }

/* KPI 卡片：4列等宽并排 + 副标题样式（确保 HMR 立即生效） */
.audit-page .stats-row.el-row { margin-bottom: 16px; }
.audit-page .stats-row .el-col { margin-bottom: 8px; }
.audit-page .stats-row .stat-card { height: 100%; }
.audit-page .stat-sub {
  font-size: 12px;
  color: var(--text-secondary);
  margin: 4px 0 0;
  line-height: 1.4;
}
@media (max-width: 768px) {
  .audit-page .stats-row .el-col { width: 50%; }
}

.table-sub { margin-left: 8px; font-size: 12px; color: var(--text-secondary); }
.time-mono { font-family: 'SF Mono', 'JetBrains Mono', Consolas, monospace; font-size: 12px; color: var(--text-regular); }
.duration { font-size: 12px; color: var(--text-secondary); }
.duration.slow { color: var(--color-warning); font-weight: 600; }
.error-text { color: var(--color-danger); font-size: 12px; }
.detail-pane { padding: 0 8px 24px; }
.detail-json {
  background: #f5f7fa;
  border: 1px solid var(--border-color-light);
  border-radius: 4px;
  padding: 8px 10px;
  font-family: 'SF Mono', 'JetBrains Mono', Consolas, monospace;
  font-size: 12px;
  color: var(--text-regular);
  max-height: 200px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
}

/* 20: 快捷筛选：分两行展示，避免标签拥挤 */
.quick-filter-stack {
  display: flex; flex-direction: column; gap: 8px;
  padding-top: 12px;
  border-top: 1px dashed var(--border-color-lighter);
  margin-top: 4px;
}
.quick-filter-row {
  display: flex; flex-wrap: wrap; align-items: center; gap: 6px;
}
.qf-label {
  font-size: 12px; color: var(--text-secondary);
  display: inline-flex; align-items: center; gap: 4px;
}
.qf-divider {
  width: 1px; height: 14px; background: var(--border-color-light);
  margin: 0 8px;
}
.qf-chip {
  border-radius: 12px;
  font-size: 12px;
  padding: 0 4px;
}
.qf-count {
  display: inline-block;
  min-width: 18px;
  text-align: center;
  margin-left: 4px;
  padding: 0 5px;
  font-size: 11px;
  background: var(--el-color-primary-light-9);
  color: var(--color-primary);
  border-radius: 8px;
  font-weight: 600;
}
.qf-chip.is-checked .qf-count {
  background: rgba(255, 255, 255, 0.25);
  color: #fff;
}
.qf-mod { font-size: 11px; }

/* A2: 演示数据警示样式 */
.mock-tag {
  margin-left: 12px;
  font-weight: 500;
  vertical-align: middle;
}
</style>
