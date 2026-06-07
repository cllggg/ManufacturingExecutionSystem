<template>
  <div class="defect-page">
    <!-- 页面一级标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">质量管理</span>
        <span class="en">Quality Management</span>
      </div>
      <p class="page-desc">登记不良品、明确责任分类（物料/制程/设计）与处理方式（返工/报废/让步接收），支持报工联动</p>
    </div>

    <!-- 操作指引 -->
    <el-alert
      title="不良管理：登记生产过程中产生的不良品，明确责任分类（物料/制程/设计）和处理方式（返工/报废/让步接收）。可从报工页面联动进入。"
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
              <span class="stat-label">不良记录总数</span>
              <span class="stat-value">{{ stats?.totalCount ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><WarningFilled /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card danger">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">不良总件数</span>
              <span class="stat-value">{{ stats?.totalDefectQty ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><Close /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card warning">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">待返工记录</span>
              <span class="stat-value">{{ stats?.reworkCount ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><Refresh /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card info">
          <div class="stat-inner">
            <div class="stat-info">
              <span class="stat-label">已报废记录</span>
              <span class="stat-value">{{ stats?.scrapCount ?? 0 }}</span>
            </div>
            <el-icon class="stat-icon"><Delete /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline @submit.prevent="handleSearch">
        <el-form-item label="工单号">
          <el-input v-model="query.keyword" placeholder="工单号/记录编号" style="width: 180px;" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="责任分类">
          <el-select v-model="query.responsibilityType" placeholder="全部" style="width: 120px;" clearable>
            <el-option label="物料" value="material" />
            <el-option label="制程" value="process" />
            <el-option label="设计" value="design" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理方式">
          <el-select v-model="query.disposition" placeholder="全部" style="width: 120px;" clearable>
            <el-option label="返工" value="rework" />
            <el-option label="报废" value="scrap" />
            <el-option label="让步接收" value="concession" />
            <el-option label="待定" value="pending" />
          </el-select>
        </el-form-item>
        <el-form-item label="登记日期">
          <el-date-picker
            v-model="query.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 220px;"
            value-format="YYYY-MM-DD"
            clearable
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 不良记录列表 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">
            <div class="bilingual-title">
              <span class="divider" />
              <span class="zh">不良记录</span>
              <span class="en">Defect Records</span>
            </div>
          </span>
          <div class="card-actions">
            <el-tag type="info" size="small" effect="plain">共 {{ total }} 条记录</el-tag>
            <el-button type="primary" icon="Plus" @click="showCreate = true">登记不良</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" v-loading="loading" stripe empty-text="暂无不良记录"
        @header-dragend="tablePrefs.saveColumnWidth(...arguments as any)"
        @sort-change="onSortChange"
      >
        <el-table-column prop="defectRecordNo" label="记录编号" width="160" sortable="custom">
          <template #default="{ row }">
            <span class="record-no">{{ row.defectRecordNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="workOrderNo" label="工单号" width="160">
          <template #default="{ row }">
            <span class="record-no">{{ workOrderMap[row.workOrderId] || ('#' + row.workOrderId) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="不良代码" width="180">
          <template #default="{ row }">
            <el-tag size="small" type="danger" effect="plain">
              {{ defectCodeMap[row.defectCodeId] || ('ID:' + row.defectCodeId) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="defectQty" label="不良数量" width="90" align="right">
          <template #default="{ row }">
            <span class="defect-qty">{{ row.defectQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="责任分类" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="respTag(row.responsibilityType)" size="small" effect="light">
              {{ respLabel(row.responsibilityType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理方式" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="dispTag(row.disposition)" size="small" effect="light">
              {{ dispLabel(row.disposition) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="严重度" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="severityTag(row.severity)" size="small" effect="plain">
              {{ severityLabel(row.severity) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="hasRework" label="返工状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="reworkStatusTag(row.reworkStatus)" size="small" effect="light">
              {{ reworkStatusLabel(row.reworkStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reasonDesc" label="原因说明" min-width="180" show-overflow-tooltip />
        <el-table-column prop="createdTime" label="登记时间" width="170" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="row.disposition === 'rework'">
              <el-button v-if="row.reworkStatus !== 'completed'" text type="primary"
                @click="openRework(row)">
                {{ row.reworkStatus === 'in_progress' ? '完成复检' : '开始复检' }}
              </el-button>
              <el-tag v-else type="success" size="small">已复检</el-tag>
            </template>
            <el-button v-if="row.autoFromReport" text type="warning"
              @click="supplementDefect(row)">补充登记</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 空状态 -->
      <el-empty v-if="!loading && tableData.length === 0" description="暂无不良记录">
        <template #description>
          <p class="empty-desc">当前没有符合条件的不良记录</p>
          <p class="empty-hint">可在报工时联动登记，或直接点击上方按钮手动登记</p>
        </template>
        <el-button type="primary" icon="Plus" @click="showCreate = true">登记不良</el-button>
      </el-empty>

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

    <!-- 登记不良对话框 -->
    <CreateDefectDialog
      v-model:visible="showCreate"
      :prefill-work-order-id="prefillWorkOrderId"
      :prefill-defect-qty="prefillDefectQty"
      :prefill-defect-id="prefillDefectId"
      @success="handleSuccess"
    />

    <!-- V3.3 返工复检对话框 -->
    <el-dialog v-model="reworkDialogVisible" title="不良复检" width="520px" :close-on-click-modal="false" destroy-on-close>
      <el-alert
        :title="reworkForm.reworkStatus === 'in_progress' ? '开始复检后需在完成后填写复检结论' : '请填写复检结论（必填）'"
        :type="reworkForm.reworkStatus === 'in_progress' ? 'info' : 'warning'"
        show-icon :closable="false" class="guide-banner" />
      <el-form :model="reworkForm" label-width="100px" class="mt-16">
        <el-form-item label="复检状态">
          <el-radio-group v-model="reworkForm.reworkStatus">
            <el-radio value="in_progress">复检中</el-radio>
            <el-radio value="completed">已完成</el-radio>
            <el-radio value="failed">复检失败</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="复检结论" :required="reworkForm.reworkStatus === 'completed'">
          <el-input v-model="reworkForm.reworkResult" type="textarea" :rows="3"
            :placeholder="reworkForm.reworkStatus === 'completed' ? '请填写具体的复检措施、返工步骤、品检结果' : '可暂留空'" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reworkDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="reworkSubmitting" @click="submitRework">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { WarningFilled, Close, Refresh, Delete } from '@element-plus/icons-vue'
import { defectApi, masterDataApi, workOrderApi } from '@/api'
import { useTablePrefs } from '@/utils/table-prefs'
import { useViewScope } from '@/composables/useViewScope'
import ScopeBar from '@/components/ScopeBar.vue'
import CreateDefectDialog from './CreateDefectDialog.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const showCreate = ref(false)
const defectCodes = ref<any[]>([])

// 报工联动预填
const prefillWorkOrderId = ref<number | undefined>(undefined)
const prefillDefectQty = ref<number | undefined>(undefined)

const defectCodeMap = computed(() => {
  const map: Record<number, string> = {}
  defectCodes.value.forEach((d: any) => { map[d.id] = `[${d.code}] ${d.name}` })
  return map
})

// 工单号映射（后端VO未包含工单号，前端从工单元数据构建）
const workOrderMap = ref<Record<number, string>>({})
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

const stats = reactive({
  totalCount: 0,
  totalDefectQty: 0,
  reworkCount: 0,
  scrapCount: 0
})

const query = reactive({
  pageNo: 1,
  pageSize: 20,
  keyword: '',
  responsibilityType: '',
  disposition: '',
  dateRange: null as [string, string] | null,
  sortProp: '',
  sortOrder: ''
})
const tablePrefs = useTablePrefs('defect-list')
const onSortChange = (s: any) => {
  query.sortProp = s.prop || ''
  query.sortOrder = s.order || ''
  tablePrefs.saveSort({ prop: s.prop, order: s.order } as any)
  fetchData()
}

const respLabel = (v: string) => ({ material: '物料', process: '制程', design: '设计', other: '其他' })[v] || v
const respTag = (v: string) => ({ material: 'danger', process: 'warning', design: 'info', other: 'info' })[v] || 'info'
const dispLabel = (v: string) => ({ rework: '返工', scrap: '报废', concession: '让步接收', pending: '待定' })[v] || v
const dispTag = (v: string) => ({ rework: 'warning', scrap: 'danger', concession: 'success', pending: 'info' })[v] || 'info'
const severityLabel = (v: string) => ({ critical: '致命', major: '严重', minor: '一般' })[v || 'minor'] || (v || '-')
const severityTag = (v: string) => ({ critical: 'danger', major: 'warning', minor: 'info' })[v || 'minor'] || 'info'
const reworkStatusLabel = (v: string) => ({ none: '-', in_progress: '复检中', completed: '已复检', failed: '复检失败' })[v || 'none'] || '-'
const reworkStatusTag = (v: string) => ({ none: 'info', in_progress: 'warning', completed: 'success', failed: 'danger' })[v || 'none'] || 'info'
const hasRework = computed(() => tableData.value.some((r: any) => r.disposition === 'rework'))

// ========== V3.3 返工闭环：复检 ==========
const reworkDialogVisible = ref(false)
const reworkForm = reactive<{
  defectId: number | null; reworkStatus: string; reworkResult: string
}>({ defectId: null, reworkStatus: 'in_progress', reworkResult: '' })
const reworkSubmitting = ref(false)
const openRework = (row: any) => {
  reworkForm.defectId = row.id
  // 已 in_progress 的，下一步是 completed / failed；否则是 in_progress
  reworkForm.reworkStatus = row.reworkStatus === 'in_progress' ? 'completed' : 'in_progress'
  reworkForm.reworkResult = row.reworkResult || ''
  reworkDialogVisible.value = true
}
const submitRework = async () => {
  if (!reworkForm.defectId) return
  if (reworkForm.reworkStatus === 'completed' && !reworkForm.reworkResult.trim()) {
    ElMessage.warning('完成复检时必须填写复检结论')
    return
  }
  reworkSubmitting.value = true
  try {
    await defectApi.closeRework(reworkForm.defectId, reworkForm.reworkStatus, reworkForm.reworkResult)
    ElMessage.success('复检记录已保存')
    reworkDialogVisible.value = false
    fetchData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    reworkSubmitting.value = false
  }
}

// ========== V3.3 报工自动生成不良：补充登记 ==========
const supplementDefect = (row: any) => {
  prefillWorkOrderId.value = row.workOrderId
  prefillDefectQty.value = row.defectQty
  prefillDefectId.value = row.id
  showCreate.value = true
}
const prefillDefectId = ref<number | undefined>(undefined)

const fetchData = async () => {
  loading.value = true
  try {
    const params: any = { pageNo: query.pageNo, pageSize: query.pageSize }
    if (query.keyword) params.keyword = query.keyword
    if (query.responsibilityType) params.responsibilityType = query.responsibilityType
    if (query.disposition) params.disposition = query.disposition
    if (query.dateRange) {
      params.startDate = query.dateRange[0]
      params.endDate = query.dateRange[1]
    }
    // 视图范围：self → employeeId；team → teamId/lineId
    Object.assign(params, apiParams.value)
    const res = await defectApi.page(params)
    const records = res.data.data.records || []
    tableData.value = records
    total.value = res.data.data.total

    // KPI 卡片使用全量聚合接口，避免只统计当前页
    try {
      const statsRes = await defectApi.stats({
        keyword: query.keyword || undefined,
        responsibilityType: query.responsibilityType || undefined,
        disposition: query.disposition || undefined,
        startDate: query.dateRange?.[0],
        endDate: query.dateRange?.[1],
        ...apiParams.value
      })
      const s = statsRes.data.data || {}
      stats.totalCount     = Number(s.totalCount || 0)
      stats.totalDefectQty = Number(s.totalDefectQty || 0)
      stats.reworkCount    = Number(s.reworkCount || 0)
      stats.scrapCount     = Number(s.scrapCount || 0)
    } catch {
      // 兜底：stats 失败时回退到当前页聚合 + 列表 total
      stats.totalCount     = total.value
      stats.totalDefectQty = records.reduce((sum: number, r: any) => sum + (r.defectQty || 0), 0)
      stats.reworkCount    = records.filter((r: any) => r.disposition === 'rework').length
      stats.scrapCount     = records.filter((r: any) => r.disposition === 'scrap').length
    }
  } catch (e: any) {
    tableData.value = []
    total.value = 0
    const msg = e?.response?.data?.message || e?.message || '查询不良品记录失败'
    ElMessage.error(msg)
  } finally {
    loading.value = false
  }
}

const loadDefectCodes = async () => {
  try {
    const res = await masterDataApi.defectCodes()
    defectCodes.value = res.data.data
  } catch { /* ignore */ }
}

const handleSearch = () => {
  query.pageNo = 1
  fetchData()
}

const handleReset = () => {
  query.keyword = ''
  query.responsibilityType = ''
  query.disposition = ''
  query.dateRange = null
  query.pageNo = 1
  fetchData()
}

const handleSuccess = () => {
  showCreate.value = false
  fetchData()
}

onMounted(() => {
  fetchData()
  loadDefectCodes()
  loadWorkOrderMap()
  // 报工联动：自动打开登记弹窗
  if (route.query.autoOpen === '1') {
    prefillWorkOrderId.value = route.query.workOrderId ? Number(route.query.workOrderId) : undefined
    prefillDefectQty.value = route.query.defectQty ? Number(route.query.defectQty) : undefined
    showCreate.value = true
    ElMessage.info(`来自报工联动：需要登记 ${prefillDefectQty.value || ''} 件不良`)
  }
  window.addEventListener('mes:scope-change', onScopeChange)
})

onUnmounted(() => {
  window.removeEventListener('mes:scope-change', onScopeChange)
})

// 视图范围
const { apiParams } = useViewScope()
const onScopeChange = () => { query.pageNo = 1; fetchData() }
</script>

<style scoped>
/* Page-specific overrides only */
.defect-page {
  padding: 0;
}
</style>