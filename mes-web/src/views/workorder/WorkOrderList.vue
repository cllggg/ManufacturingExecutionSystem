<template>
  <div class="work-order-page">
    <!-- 页面一级标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">工单管理</span>
        <span class="en">Work Order Management</span>
      </div>
      <p class="page-desc">管理工单全生命周期：草稿 → 下发 → 生产中 → 完工 → 关闭，支持暂停/恢复/取消</p>
    </div>

    <!-- 操作指引横幅 -->
    <el-alert
      title="工单生命周期：草稿 → 下发 → 开工(待首件确认) → 生产中 → 完工 → 关闭 | 可暂停/恢复/取消"
      type="info"
      show-icon
      :closable="true"
      class="guide-banner"
    />

    <!-- 状态快捷筛选卡片 -->
    <ScopeBar />
    <el-card shadow="never" class="stats-row">
      <div class="stat-cards">
        <div v-for="s in statusCards" :key="s.value"
          class="stat-item"
          :class="{ active: query.status === s.value }"
          @click="quickFilter(s.value)">
          <span class="stat-count" :style="{ color: s.color }">{{ s.count }}</span>
          <span class="stat-label">{{ s.label }}</span>
        </div>
      </div>
    </el-card>

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline size="default">
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 140px;">
            <el-option label="草稿" value="draft" />
            <el-option label="已下发" value="released" />
            <el-option label="待首件确认" value="first_piece_pending" />
            <el-option label="生产中" value="in_process" />
            <el-option label="已暂停" value="paused" />
            <el-option label="已完工" value="completed" />
            <el-option label="已关闭" value="closed" />
            <el-option label="已取消" value="cancelled" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="query.priority" clearable placeholder="全部" style="width: 120px;">
            <el-option label="紧急" value="urgent" />
            <el-option label="高" value="high" />
            <el-option label="普通" value="normal" />
            <el-option label="低" value="low" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="工单号/产品编码/名称" clearable style="width: 200px;" @keyup.enter="handleSearch" />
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

    <!-- 表格 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            <div class="bilingual-title">
              <span class="divider" />
              <span class="zh">工单列表</span>
              <span class="en">Work Order List</span>
            </div>
          </span>
          <div class="card-actions">
            <el-tag type="info" size="small" effect="plain">共 {{ total }} 条记录</el-tag>
            <el-button v-permission="['workOrder:export']" icon="Download" :loading="exporting" @click="onExport">导出</el-button>
            <el-button v-permission="['workOrder:create']" type="primary" icon="Plus" @click="showCreate = true">新建工单</el-button>
          </div>
        </div>
      </template>
      <div v-if="loading && tableData.length === 0" class="wo-skeleton">
        <div v-for="i in 6" :key="i" class="wo-skel-row">
          <div class="skel-cell skel-no" />
          <div class="skel-cell skel-product" />
          <div class="skel-cell skel-tag" />
          <div class="skel-cell skel-num" />
          <div class="skel-cell skel-num" />
          <div class="skel-cell skel-num" />
          <div class="skel-cell skel-status" />
          <div class="skel-cell skel-action" />
        </div>
      </div>
      <el-table v-if="!loading && tableData.length > 0" :data="tableData" v-loading="loading" stripe style="width: 100%" :empty-text="emptyText" highlight-current-row
        @header-dragend="tablePrefs.saveColumnWidth(...arguments as any)"
        @sort-change="onSortChange"
      >
        <el-table-column type="index" label="序号" width="55" fixed />
        <el-table-column prop="workOrderNo" label="工单号" width="180" fixed sortable="custom" />
        <el-table-column prop="productName" label="产品名称" min-width="160" />
        <el-table-column prop="lotNo" label="批次号" width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.lotNo" style="color: #409eff; font-weight: 500;">{{ row.lotNo }}</span>
            <span v-else style="color: #c0c4cc;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="priorityTag(row.priority)" size="small" effect="dark">{{ priorityLabel(row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="planQty" label="计划数" width="90" align="right" sortable="custom">
          <template #default="{ row }">{{ fmtQty(row.planQty) }}</template>
        </el-table-column>
        <el-table-column prop="reportedQty" label="已报工" width="90" align="right" sortable="custom">
          <template #default="{ row }">{{ fmtQty(row.reportedQty) }}</template>
        </el-table-column>
        <el-table-column prop="goodQty" label="良品" width="80" align="right">
          <template #default="{ row }">{{ fmtQty(row.goodQty) }}</template>
        </el-table-column>
        <el-table-column prop="defectQty" label="不良" width="80" align="right">
          <template #default="{ row }">{{ fmtQty(row.defectQty) }}</template>
        </el-table-column>
        <el-table-column label="超发比" width="100" align="right">
          <template #default="{ row }">
            <el-tag :type="overRatio(row) > 0 ? 'warning' : 'success'" size="small" effect="plain">
              {{ overRatio(row) > 0 ? '+' : '' }}{{ (overRatio(row) * 100).toFixed(1) }}%
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="150">
          <template #default="{ row }">
            <el-progress :percentage="Math.min(Number(row.progressPercent) || 0, 100)" :status="row.progressPercent >= 100 ? 'success' : ''" />
          </template>
        </el-table-column>
        <!-- V3.7 工序进度(简易可视化) -->
        <el-table-column label="工序进度" width="200">
          <template #default="{ row }">
            <div v-if="row.routingProgress?.hasRouting" class="routing-mini">
              <div class="rm-text">
                <span class="rm-name">{{ row.routingProgress.routingName }}</span>
                <span class="rm-stat">
                  {{ row.routingProgress.items.filter((x: any) => x.status === 'completed').length }}
                  / {{ row.routingProgress.items.length }}
                </span>
              </div>
              <div class="rm-bar">
                <div
                  v-for="(it, idx) in row.routingProgress.items"
                  :key="idx"
                  class="rm-cell"
                  :class="['rm-' + it.status, { 'rm-current': it.isCurrent }]"
                  :title="`${it.seqNo}. ${it.operationName} (${it.status})`"
                ></div>
              </div>
              <div v-if="row.routingProgress.currentSeqNo" class="rm-hint">
                当前: {{ currentOpName(row.routingProgress) }}
              </div>
            </div>
            <span v-else class="text-muted">未配置工艺路线</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small" effect="dark">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdTime" label="创建时间" width="170" />
        <el-table-column label="操作" min-width="360" fixed="right">
          <template #default="{ row }">
            <div class="action-btns">
              <el-button text type="primary" @click="showDetail(row)">详情</el-button>
              <el-divider direction="vertical" />
              <template v-if="row.status === 'draft'">
                <el-button text type="primary" @click="handleRelease(row)" title="下发至产线，通知班组准备生产">下发</el-button>
                <el-divider direction="vertical" />
                <el-button text type="danger" @click="handleCancel(row)" title="取消工单，需填写取消原因">取消</el-button>
              </template>
              <template v-if="row.status === 'released'">
                <el-button text type="primary" @click="handleStart(row)" title="开始生产，系统开始记录工时">开工</el-button>
                <el-divider direction="vertical" />
                <el-button text type="danger" @click="handleCancel(row)" title="取消工单，需填写取消原因">取消</el-button>
              </template>
              <template v-if="row.status === 'in_process'">
                <el-button text type="warning" @click="handlePause(row)" title="暂停生产，需填写暂停原因">暂停</el-button>
                <el-tooltip :content="canComplete(row) ? '已具备完工条件' : '至少需要一次报工才能完工'" placement="top">
                  <span>
                    <el-button text type="success" :disabled="!canComplete(row)" @click="handleComplete(row)" title="全部生产完成，不可再报工">完工</el-button>
                  </span>
                </el-tooltip>
                <el-divider direction="vertical" />
              </template>
              <template v-if="row.status === 'paused'">
                <el-button text type="primary" @click="handleResume(row)" title="恢复生产">恢复</el-button>
                <el-divider direction="vertical" />
              </template>
              <template v-if="row.status === 'completed'">
                <el-button text type="primary" @click="handleClose(row)" title="关闭工单，归档处理">关闭</el-button>
                <el-divider direction="vertical" />
              </template>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <EmptyState
        v-else
        variant="workorder"
        :title="hasFilter ? '没有找到匹配的工单' : '还没有工单数据'"
        :desc="hasFilter ? '试着调整筛选条件或清空关键字，看看其他工单。' : '先创建一个工单，把它下发到产线，班组收到后就能开始报工了。'"
        :suggestions="emptySuggestions"
      >
        <template #action>
          <el-space>
            <el-button v-if="hasFilter" @click="handleReset">清空筛选</el-button>
            <el-button v-permission="['workOrder:create']" type="primary" icon="Plus" @click="showCreate = true">新建工单</el-button>
          </el-space>
        </template>
      </EmptyState>
      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="fetchData"
          @size-change="fetchData"
        />
      </div>
    </el-card>

    <!-- Create Dialog -->
    <CreateWorkOrderDialog v-model:visible="showCreate" @success="handleCreateSuccess" />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { workOrderApi } from '@/api'
import { useBusinessEvent } from '@/utils/event-bus'
import { useTablePrefs } from '@/utils/table-prefs'
import EmptyState from '@/components/EmptyState.vue'
import { exportByCurrent, type ExportColumn } from '@/utils/export-current'
import { fmtQty, fmtPercent } from '@/utils/number-format'
import { useViewScope } from '@/composables/useViewScope'
import ScopeBar from '@/components/ScopeBar.vue'
import CreateWorkOrderDialog from './CreateWorkOrderDialog.vue'

const router = useRouter()
const loading = ref(false)
const exporting = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const showCreate = ref(false)

const query = reactive({ pageNo: 1, pageSize: 20, status: '', keyword: '', priority: '', lotNo: '', sortProp: '', sortOrder: '' })
const tablePrefs = useTablePrefs('work-order-list')

const onSortChange = (s: any) => {
  query.sortProp = s.prop || ''
  query.sortOrder = s.order || ''
  tablePrefs.saveSort({ prop: s.prop, order: s.order } as any)
  handleSearch()
}

// 状态快捷卡片（label 与下方 statusLabel 保持完全一致，避免视觉错位）
const statusList = [
  { value: 'draft', label: '草稿', color: '#909399' },
  { value: 'released', label: '已下发', color: '#409eff' },
  { value: 'first_piece_pending', label: '待首件确认', color: '#e6a23c' },
  { value: 'in_process', label: '生产中', color: '#67c23a' },
  { value: 'paused', label: '已暂停', color: '#f56c6c' },
  { value: 'completed', label: '已完工', color: '#409eff' },
  { value: 'closed', label: '已关闭', color: '#909399' },
  { value: 'cancelled', label: '已取消', color: '#c0c4cc' }
]
const statusCards = ref(statusList.map(s => ({ ...s, count: 0 })))

const emptyText = computed(() => {
  if (loading.value) return '加载中...'
  return query.keyword || query.status || query.priority
    ? '未找到符合条件的工单，请调整筛选条件'
    : '暂无工单数据，点击「新建工单」开始创建'
})
const hasFilter = computed(() => !!(query.keyword || query.status || query.priority || query.lotNo))
const emptySuggestions = computed(() => {
  if (hasFilter.value) {
    return [
      { text: '检查关键字是否有错别字，或换个更宽泛的词', tag: '搜索' },
      { text: '试着清除状态/优先级筛选，看全部工单', tag: '筛选' }
    ]
  }
  return [
    { text: '从「主数据 → 产品库」先准备好产品 BOM', tag: '前置' },
    { text: '选择产线、计划数量、计划时间后即可下发', tag: '必填' },
    { text: '工单下发后操作工即可在「我的工作台」看到任务', tag: '流程' }
  ]
})

const priorityTag = (p: string) => {
  const map: any = { urgent: 'danger', high: 'warning', normal: '', low: 'info' }
  return map[p] || 'info'
}

const fetchData = async () => {
  loading.value = true
  try {
    // 合并视图范围参数（lineId/teamId/employeeId）→ 服务端过滤
    // V3.7 携带 withRoutingProgress=true 以渲染「工序进度」列
    const params = { ...query, ...apiParams.value, withRoutingProgress: true }
    const res = await workOrderApi.page(params)
    tableData.value = res.data.data.records
    total.value = res.data.data.total
    // 顶部统计卡片（接口失败不阻塞列表）—— 统计也跟随 scope
    try {
      const statsRes = await workOrderApi.stats(apiParams.value)
      const stats = statsRes.data.data || {}
      statusCards.value = statusList.map(s => ({ ...s, count: stats[s.value] || 0 }))
    } catch {
      statusCards.value = statusList.map(s => ({ ...s, count: 0 }))
    }
  } catch (e) {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const quickFilter = (status: string) => {
  query.status = query.status === status ? '' : status
  query.pageNo = 1
  fetchData()
}

const handleSearch = () => { query.pageNo = 1; fetchData() }
const handleReset = () => {
  query.status = ''
  query.keyword = ''
  query.priority = ''
  query.lotNo = ''
  query.pageNo = 1
  fetchData()
}

const handleRelease = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确认将工单 [${row.workOrderNo}] 下发至产线？下发后班组可开始生产。`,
      '下发确认',
      { confirmButtonText: '确认下发', cancelButtonText: '取消', type: 'info' }
    )
    await workOrderApi.release(row.id)
    ElMessage.success('工单已下发')
    fetchData()
  } catch { /* cancelled */ }
}
const handleStart = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确认开工工单 [${row.workOrderNo}]？系统将开始记录生产工时。`,
      '开工确认',
      { confirmButtonText: '确认开工', cancelButtonText: '取消', type: 'info' }
    )
    await workOrderApi.start(row.id)
    ElMessage.success('工单已开工')
    fetchData()
  } catch { /* cancelled */ }
}
const handlePause = async (row: any) => {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入暂停原因（必填，最多500字）',
      `暂停工单 - ${row.workOrderNo}`,
      {
        inputPlaceholder: '如：设备故障、缺料、质量异常等',
        confirmButtonText: '确认暂停',
        cancelButtonText: '取消',
        inputPattern: /^[\s\S]{2,500}$/,
        inputErrorMessage: '原因至少2字且不超过500字',
        type: 'warning'
      }
    )
    await workOrderApi.pause(row.id, value)
    ElMessage.success('工单已暂停')
    fetchData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message) ElMessage.warning(e.message)
  }
}
const handleResume = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确认恢复工单 [${row.workOrderNo}] 生产？`,
      '恢复确认',
      { confirmButtonText: '确认恢复', cancelButtonText: '取消', type: 'info' }
    )
    await workOrderApi.resume(row.id)
    ElMessage.success('工单已恢复')
    fetchData()
  } catch { /* cancelled */ }
}
const handleComplete = async (row: any) => {
  if (!canComplete(row)) {
    ElMessage.warning('该工单暂无任何报工记录，至少需要一次报工才能完工')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认工单 [${row.workOrderNo}] 已全部完工？\n当前已报工 ${row.reportedQty || 0} 件，完工后将不可再提交报工。`,
      '完工确认',
      { confirmButtonText: '确认完工', cancelButtonText: '取消', type: 'warning' }
    )
    await workOrderApi.complete(row.id)
    ElMessage.success('工单已完工')
    fetchData()
  } catch { /* cancelled */ }
}
const handleCancel = async (row: any) => {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入取消原因（必填）',
      `取消工单 - ${row.workOrderNo}`,
      {
        inputPlaceholder: '如：计划变更、订单取消等',
        confirmButtonText: '确认取消',
        cancelButtonText: '不取消',
        inputPattern: /^[\s\S]{2,500}$/,
        inputErrorMessage: '原因至少2字且不超过500字',
        type: 'warning'
      }
    )
    await workOrderApi.cancel(row.id, value)
    ElMessage.success('工单已取消')
    fetchData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message) ElMessage.warning(e.message)
  }
}
const handleClose = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确认关闭工单 [${row.workOrderNo}]？\n关闭后不可再报工或修改，系统将归档处理。`,
      '关闭确认',
      { confirmButtonText: '确认关闭', cancelButtonText: '取消', type: 'warning' }
    )
    await workOrderApi.close(row.id)
    ElMessage.success('工单已关闭')
    fetchData()
  } catch { /* cancelled */ }
}
const showDetail = (row: any) => router.push(`/work-orders/${row.id}`)
const handleCreateSuccess = () => { showCreate.value = false; fetchData() }

// 28: 按当前筛选导出
const woExportColumns: ExportColumn[] = [
  { label: '工单号', key: 'workOrderNo' },
  { label: '产品名称', key: 'productName' },
  { label: '优先级', key: 'priority', format: (v) => priorityLabel(v) },
  { label: '计划数', key: 'planQty' },
  { label: '已报工', key: 'reportedQty' },
  { label: '良品', key: 'goodQty' },
  { label: '不良', key: 'defectQty' },
  { label: '状态', key: 'status', format: (v) => statusLabel(v) },
  { label: '创建时间', key: 'createdTime' }
]
const onExport = async () => {
  exporting.value = true
  try {
    await exportByCurrent({
      name: '工单',
      columns: woExportColumns,
      query: { ...query, ...apiParams.value },
      fetcher: async (params) => {
        const res = await workOrderApi.page(params)
        return { records: res.data.data.records, total: res.data.data.total }
      }
    })
  } finally {
    exporting.value = false
  }
}

const statusLabel = (s: string) => {
  const map: any = { draft: '草稿', released: '已下发', first_piece_pending: '待首件确认', in_process: '生产中', paused: '已暂停', completed: '已完工', closed: '已关闭', cancelled: '已取消' }
  return map[s] || s
}
const statusTag = (s: string) => {
  const map: any = { draft: 'info', released: '', first_piece_pending: 'warning', in_process: '', paused: 'danger', completed: 'success', closed: 'info', cancelled: 'danger' }
  return map[s] || 'info'
}
const priorityLabel = (p: string) => {
  const map: any = { urgent: '紧急', high: '高', normal: '普通', low: '低' }
  return map[p] || p
}

const overRatio = (row: any) => {
  if (!row.planQty || row.planQty <= 0) return 0
  return (Number(row.reportedQty || 0) - Number(row.planQty)) / Number(row.planQty)
}

// V3.7 工序进度辅助:返回当前应进行工序的中文名
const currentOpName = (rp: any) => {
  if (!rp || !rp.items) return ''
  const cur = rp.items.find((x: any) => x.isCurrent)
  return cur ? cur.operationName : '已全部完成'
}

// 完工前置条件：至少一次报工（设计文档 §5.1.6 / 错误码 20006）
const canComplete = (row: any) => Number(row.reportedQty || 0) > 0

// 视图范围（来自 useViewScope 顶部选择）
const { apiParams } = useViewScope()
const onScopeChange = () => { query.pageNo = 1; fetchData() }

/** 22: 局部刷新——收到工单状态变化时，仅更新该行的状态标签，不重新拉全表 */
const updateRowStatus = (workOrderNo: string, newStatus: string) => {
  const row = tableData.value.find(r => r.workOrderNo === workOrderNo)
  if (row) {
    row.status = newStatus
    ElMessage.success(`工单 ${workOrderNo} 状态已更新为：${statusLabel(newStatus)}`)
  } else {
    // 不在当前页（如已翻页或被过滤），静默刷新分页
    fetchData()
  }
}

onMounted(() => {
  fetchData()
  window.addEventListener('mes:scope-change', onScopeChange)
  useBusinessEvent('workOrder:statusChanged', (p) => updateRowStatus(p.workOrderNo, p.status))
  useBusinessEvent('workOrder:progressUpdated', (p) => {
    // 进度变化时静默拉取（不弹 toast，避免噪音）
    const row = tableData.value.find(r => r.workOrderNo === p.workOrderNo)
    if (row) fetchData()
  })
})
onUnmounted(() => {
  window.removeEventListener('mes:scope-change', onScopeChange)
})
</script>

<style scoped>
/* Only page-specific styles, global styles are in src/styles/global.css */

/* V3.7 工序进度(列内嵌迷你可视化) */
.routing-mini {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 12px;
  line-height: 1.3;
}
.rm-text {
  display: flex;
  justify-content: space-between;
  color: #606266;
}
.rm-name {
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 120px;
}
.rm-stat {
  color: #67c23a;
  font-weight: 600;
  white-space: nowrap;
}
.rm-bar {
  display: flex;
  gap: 2px;
  height: 8px;
}
.rm-cell {
  flex: 1;
  border-radius: 2px;
  transition: transform 0.15s;
}
.rm-cell:hover { transform: scaleY(1.4); }
.rm-pending { background: #e4e7ed; }
.rm-in_progress { background: #e6a23c; }
.rm-completed { background: #67c23a; }
.rm-current {
  outline: 2px solid #409eff;
  outline-offset: 1px;
}
.rm-hint {
  color: #409eff;
  font-size: 11px;
}
.text-muted { color: #c0c4cc; }

/* F1: 操作列 disabled 按钮弱化提示 */
.action-btns .el-button.is-disabled {
  color: var(--text-placeholder) !important;
  cursor: not-allowed;
  opacity: 0.55;
}

/* 14: 首次加载骨架屏（避免遮罩弹跳） */
.wo-skeleton {
  padding: 12px 0;
  display: flex;
  flex-direction: column;
}
.wo-skel-row {
  display: grid;
  grid-template-columns: 60px 200px 90px 100px 100px 100px 100px 120px;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--border-color-lighter);
}
.skel-cell {
  height: 14px;
  border-radius: 4px;
  background: linear-gradient(90deg, var(--bg-tag-plain) 0%, var(--bg-card-hover) 50%, var(--bg-tag-plain) 100%);
  background-size: 200% 100%;
  animation: shimmer 1.4s ease-in-out infinite;
}
.skel-no { width: 80%; }
.skel-product { width: 70%; }
.skel-tag { width: 60%; height: 18px; }
.skel-num { width: 70%; }
.skel-status { width: 60%; height: 18px; }
.skel-action { width: 80%; }
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* F2: 状态卡片 hover 反馈 */
.stats-row .stat-item {
  transition: transform 0.18s, box-shadow 0.18s, background 0.18s;
}
.stats-row .stat-item:hover {
  background: var(--bg-card-hover);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}
.stats-row .stat-item.active {
  background: var(--el-color-primary-light-9);
  outline: 1px solid var(--color-primary);
}
</style>