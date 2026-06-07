<template>
  <div class="report-page">
    <!-- 页面一级标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">生产报工</span>
        <span class="en">Production Report</span>
      </div>
      <p class="page-desc">记录车间实际产出：合格数 / 不良数 / 工时，支持工单进度联动更新</p>
    </div>

    <!-- 操作指引横幅 -->
    <el-alert
      title="报工管理：选择生产中工单 → 提交报工（填写合格/不良数量）→ 查看报工记录。如有不良品可联动登记不良原因。"
      type="info"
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
              <span class="stat-label">今日报工</span>
              <span class="stat-value">{{ stats?.todayCount ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><Document /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card total">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">累计报工</span>
              <span class="stat-value">{{ stats?.totalCount ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><List /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card success">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">总良品数</span>
              <span class="stat-value">{{ stats?.totalGoodQty ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><Check /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card danger">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">不良率</span>
              <span class="stat-value">{{ stats?.defectRate ?? '0.0' }}%</span>
            </div>
            <el-icon class="stat-icon"><Warning /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline @submit.prevent="handleSearch">
        <el-form-item label="工单号">
          <el-input v-model="query.keyword" placeholder="工单号/产品名称" style="width: 180px;" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="操作人员">
          <el-select v-model="query.employeeName" placeholder="选择人员" style="width: 140px;" clearable filterable>
            <el-option v-for="e in employeeOptions" :key="e.id" :label="e.name" :value="e.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="工序" v-if="operationOptions.length > 0">
          <el-select v-model="query.operationId" placeholder="选择工序" style="width: 160px;" clearable filterable>
            <el-option v-for="o in operationOptions" :key="o.id" :label="`${o.code} ${o.name}`" :value="o.id" />
          </el-select>
        </el-form-item>
        <!-- V3.8 设备筛选项(联动产线) -->
        <el-form-item label="设备" v-if="equipmentOptions.length > 0">
          <el-select v-model="query.equipmentId" placeholder="选择设备" style="width: 180px;" clearable filterable>
            <el-option v-for="eq in equipmentOptions" :key="eq.id" :label="`${eq.code} ${eq.name}`" :value="eq.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="报工日期">
          <el-date-picker
            v-model="query.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px;"
            value-format="YYYY-MM-DD"
            clearable
          />
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="query.lotNo" placeholder="批次号" style="width: 140px;" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 报工记录列表 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            <div class="bilingual-title">
              <span class="divider" />
              <span class="zh">报工记录</span>
              <span class="en">Report Records</span>
            </div>
          </span>
          <div class="card-actions">
            <el-tag type="info" size="small" effect="plain">
              共 {{ total }} 条记录
            </el-tag>
            <el-button type="primary" icon="Plus" @click="showSubmit = true">新建报工</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" v-loading="loading" stripe empty-text="暂无报工记录"
        @header-dragend="tablePrefs.saveColumnWidth(...arguments as any)"
        @sort-change="onSortChange"
      >
        <el-table-column prop="reportNo" label="报工编号" width="160" sortable="custom">
          <template #default="{ row }">
            <span class="report-no">{{ row.reportNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="workOrderNo" label="工单号" width="160">
          <template #default="{ row }">
            <span class="report-no">{{ workOrderMap[row.workOrderId] || ('#' + row.workOrderId) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="operationName" label="工序" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.operationName" type="info" size="small" effect="plain">
              <el-icon><Aim /></el-icon>
              {{ row.operationName }}
            </el-tag>
            <span v-else class="text-muted">未指定</span>
          </template>
        </el-table-column>
        <!-- V3.8 设备列 -->
        <el-table-column prop="equipmentName" label="设备" width="130">
          <template #default="{ row }">
            <el-tag v-if="row.equipmentName" size="small" effect="plain" type="warning">
              <el-icon><Cpu /></el-icon>
              {{ row.equipmentName }}
            </el-tag>
            <span v-else class="text-muted">未指定</span>
          </template>
        </el-table-column>
        <el-table-column prop="lotNo" label="批次号" width="130" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.lotNo" style="color: #409eff; font-weight: 500;">{{ row.lotNo }}</span>
            <span v-else class="text-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="employeeName" label="操作人员" width="100" />
        <el-table-column prop="reportQty" label="报工总数" width="90" align="right" sortable="custom">
          <template #default="{ row }">
            <span class="qty-value">{{ fmtQty(row.reportQty) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="goodQty" label="合格品" width="80" align="right" sortable="custom">
          <template #default="{ row }">
            <span class="good-qty">{{ fmtQty(row.goodQty) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="defectQty" label="不良品" width="80" align="right" sortable="custom">
          <template #default="{ row }">
            <span :class="['defect-qty', row.defectQty > 0 ? 'has-defect' : '']">{{ fmtQty(row.defectQty) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="良品率" width="100" align="center">
          <template #default="{ row }">
            <el-progress
              :percentage="row.reportQty > 0 ? Math.round((row.goodQty / row.reportQty) * 100) : 0"
              :status="row.defectQty > 0 ? 'warning' : 'success'"
              :stroke-width="8"
              style="width: 80px; display: inline-block;"
            />
          </template>
        </el-table-column>
        <el-table-column prop="reportTime" label="报工时间" width="170" />
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button
              text
              type="danger"
              size="small"
              @click="handleDelete(row)"
              title="删除后工单数量将同步回滚"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 空状态引导 -->
      <EmptyState
        v-if="!loading && tableData.length === 0"
        variant="report"
        :title="hasFilter ? '没有找到匹配的报工' : '还没有报工记录'"
        :desc="hasFilter ? '试着清除筛选条件或换个时间范围。' : '工单「开工」后就可以开始报工了。报工会实时推送到看板，班组能立即看到进度。'"
        :suggestions="emptySuggestions"
      >
        <template #action>
          <el-button type="primary" icon="Plus" @click="showSubmit = true">新建报工</el-button>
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

    <!-- 提交报工对话框 -->
    <SubmitReportDialog
      v-model:visible="showSubmit"
      @success="handleSubmitSuccess"
      @defectLink="handleDefectLink"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, List, Check, Warning, Aim, Cpu } from '@element-plus/icons-vue'
import { reportApi, masterDataApi, workOrderApi } from '@/api'
import { useTablePrefs } from '@/utils/table-prefs'
import EmptyState from '@/components/EmptyState.vue'
import { exportByCurrent, type ExportColumn } from '@/utils/export-current'
import { fmtQty } from '@/utils/number-format'
import { useViewScope } from '@/composables/useViewScope'
import ScopeBar from '@/components/ScopeBar.vue'
import SubmitReportDialog from './SubmitReportDialog.vue'

const router = useRouter()
const loading = ref(false)
const exporting = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const showSubmit = ref(false)
const employeeOptions = ref<any[]>([])
// V3.7 工序下拉数据
const operationOptions = ref<any[]>([])
// V3.8 设备下拉数据
const equipmentOptions = ref<any[]>([])
// 工单号映射（后端VO未包含workOrderNo，前端构建）
const workOrderMap = ref<Record<number, string>>({})

const stats = reactive({
  todayCount: 0,
  totalCount: 0,
  totalGoodQty: 0,
  defectRate: '0.0'
})

const query = reactive({
  pageNo: 1,
  pageSize: 20,
  keyword: '',
  employeeName: '',
  dateRange: null as [string, string] | null,
  // V3.7 工序筛选
  operationId: undefined as number | undefined,
  // V3.8 设备筛选
  equipmentId: undefined as number | undefined,
  // V4.1 批次号筛选
  lotNo: '',
  sortProp: '',
  sortOrder: ''
})
const hasFilter = computed(() => !!(query.keyword || query.employeeName || query.dateRange || query.operationId || query.equipmentId || query.lotNo))
const emptySuggestions = computed(() => {
  if (hasFilter.value) {
    return [
      { text: '清空关键字/操作员/时间范围，看全部报工', tag: '筛选' },
      { text: '确认查询日期是否选错', tag: '时间' }
    ]
  }
  return [
    { text: '工单状态必须为「生产中」才能提交报工', tag: '前置' },
    { text: '良品 + 不良品 = 报工总数（系统会自动校核）', tag: '校验' },
    { text: '提交后会立即在生产看板和工单进度中体现', tag: '实时' }
  ]
})
const tablePrefs = useTablePrefs('report-list')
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
    if (query.keyword) params.keyword = query.keyword
    if (query.employeeName) params.employeeName = query.employeeName
    if (query.dateRange) {
      params.startDate = query.dateRange[0]
      params.endDate = query.dateRange[1]
    }
    // V3.7 工序筛选
    if (query.operationId) params.operationId = query.operationId
    // V3.8 设备筛选
    if (query.equipmentId) params.equipmentId = query.equipmentId
    // V4.1 批次号筛选
    if (query.lotNo) params.lotNo = query.lotNo
    // 视图范围：self → 透传 employeeId；team → 透传 teamId/lineId
    Object.assign(params, apiParams.value)
    const res = await reportApi.page(params)
    tableData.value = res.data.data.records || []
    total.value = res.data.data.total

    // 从当前页数据计算统计
    const records = res.data.data.records || []
    stats.totalCount = res.data.data.total
    stats.todayCount = records.filter((r: any) => {
      const today = new Date().toISOString().slice(0, 10)
      return r.reportTime && r.reportTime.slice(0, 10) === today
    }).length
    const totalGood = records.reduce((sum: number, r: any) => sum + (r.goodQty || 0), 0)
    const totalQty = records.reduce((sum: number, r: any) => sum + (r.reportQty || 0), 0)
    stats.totalGoodQty = totalGood
    stats.defectRate = totalQty > 0 ? ((1 - totalGood / totalQty) * 100).toFixed(1) : '0.0'
  } catch {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const loadEmployeeOptions = async () => {
  try {
    const res = await masterDataApi.employees()
    employeeOptions.value = res.data.data || []
  } catch {
    /* ignore */
  }
}

// V3.7 加载工序下拉(用于工序筛选)
const loadOperationOptions = async () => {
  try {
    const res = await masterDataApi.operations({ pageNo: 1, pageSize: 200, keyword: '' })
    operationOptions.value = res.data.data?.records || []
  } catch {
    /* ignore */
  }
}

// V3.8 加载设备下拉(用于报工记录筛选)
const loadEquipmentOptions = async () => {
  try {
    const res = await masterDataApi.equipment()
    equipmentOptions.value = res.data.data || []
  } catch {
    /* ignore */
  }
}

const loadWorkOrderMap = async () => {
  try {
    const res = await workOrderApi.page({ pageNo: 1, pageSize: 500 })
    const map: Record<number, string> = {}
    ;(res.data.data.records || []).forEach((w: any) => { map[w.id] = w.workOrderNo })
    workOrderMap.value = map
  } catch {
    /* ignore */
  }
}

const handleSearch = () => {
  query.pageNo = 1
  fetchData()
}

const handleReset = () => {
  query.keyword = ''
  query.employeeName = ''
  query.dateRange = null
  query.operationId = undefined
  query.equipmentId = undefined  // V3.8
  query.lotNo = ''  // V4.1
  query.pageNo = 1
  fetchData()
}

const handleSubmitSuccess = () => {
  showSubmit.value = false
  fetchData()
}

const handleDefectLink = (data: { workOrderId: number; defectQty: number }) => {
  router.push({ path: '/quality', query: { workOrderId: String(data.workOrderId), defectQty: String(data.defectQty), autoOpen: '1' } })
}

const handleDelete = (row: any) => {
  ElMessageBox.confirm(
    `确认删除报工记录 [${row.reportNo}]？工单相关信息将同步回滚。`,
    '删除确认',
    {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消'
    }
  ).then(async () => {
    try {
      await reportApi.delete(row.id)
      ElMessage.success('已删除并回滚工单数量')
      fetchData()
    } catch {
      /* Error already handled by interceptor */
    }
  }).catch(() => {})
}

// 视图范围：self 自动按 employeeId 过滤；team 按 teamId/lineId
const { apiParams } = useViewScope()
const onScopeChange = () => { query.pageNo = 1; fetchData() }

// 28: 按当前筛选导出
const reportExportColumns: ExportColumn[] = [
  { label: '工单号', key: 'workOrderNo' },
  { label: '产品名称', key: 'productName' },
  { label: '批次号', key: 'lotNo' },
  { label: '操作员', key: 'employeeName' },
  { label: '报工数量', key: 'reportQty' },
  { label: '良品', key: 'goodQty' },
  { label: '不良', key: 'defectQty' },
  { label: '良率', key: 'yieldRate', format: (v) => v ? `${(Number(v) * 100).toFixed(2)}%` : '' },
  { label: '报工时间', key: 'reportTime' }
]
const onExport = async () => {
  exporting.value = true
  try {
    await exportByCurrent({
      name: '报工',
      columns: reportExportColumns,
      query: { ...query, ...apiParams.value },
      fetcher: async (params) => {
        const res = await reportApi.page(params)
        return { records: res.data.data.records, total: res.data.data.total }
      }
    })
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  fetchData()
  loadEmployeeOptions()
  loadOperationOptions()
  loadEquipmentOptions()  // V3.8
  loadWorkOrderMap()
  window.addEventListener('mes:scope-change', onScopeChange)
})
onUnmounted(() => {
  window.removeEventListener('mes:scope-change', onScopeChange)
})
</script>

<style scoped>
/* Page-specific overrides only */
.report-page {
  padding: 0;
}
.stat-card {
  transition: transform 0.2s, box-shadow 0.2s;
}
.text-muted {
  color: #c0c4cc;
  font-size: 12px;
}
.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}
</style>