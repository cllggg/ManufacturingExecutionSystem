<!--
  RecallList - 批次召回管理列表（V3.4）
  - 顶部 KPI 卡片
  - 搜索 + 状态/级别/批次号过滤
  - 表格 + 详情弹窗（含明细+进度+状态推进）
-->
<template>
  <div class="recall-list">
    <div class="page-header">
      <div class="bilingual-title">
        <span class="divider" />
        <span class="zh">批次召回</span>
        <span class="en">Lot Recall Management</span>
      </div>
      <p class="page-desc">管理批次级召回单：追溯影响范围、选择召回明细、跟踪处理进度、汇总召回结果。</p>
    </div>

    <ScopeBar />

    <!-- KPI -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :span="6">
        <el-card shadow="never" class="kpi-card total">
          <div class="kpi-inner">
            <div class="kpi-info">
              <span class="kpi-label">召回单总数</span>
              <span class="kpi-value">{{ stats?.total ?? 0 }}</span>
            </div>
            <el-icon class="kpi-icon"><CircleClose /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="kpi-card warning">
          <div class="kpi-inner">
            <div class="kpi-info">
              <span class="kpi-label">处理中</span>
              <span class="kpi-value">{{ stats?.inProgress ?? 0 }}</span>
            </div>
            <el-icon class="kpi-icon"><Loading /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="kpi-card danger">
          <div class="kpi-inner">
            <div class="kpi-info">
              <span class="kpi-label">紧急级别</span>
              <span class="kpi-value">{{ stats?.urgent ?? 0 }}</span>
            </div>
            <el-icon class="kpi-icon"><WarningFilled /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="kpi-card info">
          <div class="kpi-inner">
            <div class="kpi-info">
              <span class="kpi-label">已关闭</span>
              <span class="kpi-value">{{ stats?.closed ?? 0 }}</span>
            </div>
            <el-icon class="kpi-icon"><CircleCheck /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 操作栏 -->
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="query.lotNo" placeholder="按批次号搜索" style="width: 180px;" clearable
            @keyup.enter="handleSearch" />
          <el-select v-model="query.status" placeholder="状态" style="width: 130px;" clearable>
            <el-option label="处理中" value="in_progress" />
            <el-option label="已完成" value="completed" />
            <el-option label="已关闭" value="closed" />
            <el-option label="已取消" value="cancelled" />
          </el-select>
          <el-select v-model="query.level" placeholder="级别" style="width: 110px;" clearable>
            <el-option label="紧急" value="urgent" />
            <el-option label="高" value="high" />
            <el-option label="普通" value="normal" />
          </el-select>
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <div class="toolbar-right">
          <el-button type="primary" :icon="Promotion" @click="goWizard">发起召回</el-button>
        </div>
      </div>
    </el-card>

    <!-- 表格 -->
    <el-card shadow="never" class="table-card">
      <el-table :data="tableData" v-loading="loading" stripe size="default" @row-click="(row: any) => openDetail(row)">
        <el-table-column prop="recallNo" label="召回单号" width="170" />
        <el-table-column prop="lotNo" label="批次号" width="160" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="级别" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="levelTag(row.level)" size="small">{{ levelLabel(row.level) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="200" show-overflow-tooltip />
        <el-table-column prop="ownerName" label="负责人" width="100" />
        <el-table-column label="影响范围" width="170" align="center">
          <template #default="{ row }">
            <span class="impact-stat">
              <span>工单 {{ row.totalWorkOrders }}</span>·
              <span>报工 {{ row.totalReports }}</span>·
              <span>不良 {{ row.totalDefects }}</span>·
              <span>异常 {{ row.totalExceptions }}</span>
            </span>
          </template>
        </el-table-column>
        <el-table-column label="影响数量" width="100" align="right">
          <template #default="{ row }">
            <span class="qty-num">{{ row.totalImpactQty || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click.stop="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === 'in_progress'" text type="success"
              @click.stop="advanceStatus(row, 'completed')">标记完成</el-button>
            <el-button v-if="['in_progress', 'completed'].includes(row.status)" text type="danger"
              @click.stop="advanceStatus(row, 'cancelled')">取消</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="query.pageNo"
        v-model:page-size="query.pageSize"
        :page-sizes="[10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        class="pagination-mt"
        @size-change="handleSearch"
        @current-change="handleSearch" />
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="`召回单详情：${detail?.record.recallNo || ''}`"
      width="960px" destroy-on-close :close-on-click-modal="false">
      <template v-if="detail">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="批次号">{{ detail.record.lotNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusTag(detail.record.status)" size="small">{{ statusLabel(detail.record.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="级别">
            <el-tag :type="levelTag(detail.record.level)" size="small">{{ levelLabel(detail.record.level) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="原因类型">{{ reasonTypeLabel(detail.record.reasonType) }}</el-descriptions-item>
          <el-descriptions-item label="负责人">{{ detail.record.ownerName || '未指定' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detail.record.createdTime }}</el-descriptions-item>
          <el-descriptions-item label="计划完成">{{ detail.record.planCompleteTime || '未指定' }}</el-descriptions-item>
          <el-descriptions-item label="实际完成">{{ detail.record.actualCompleteTime || '未完成' }}</el-descriptions-item>
          <el-descriptions-item label="通知范围" :span="1">{{ detail.record.notifyScope || '默认' }}</el-descriptions-item>
          <el-descriptions-item label="召回原因" :span="3">{{ detail.record.reason }}</el-descriptions-item>
          <el-descriptions-item label="处理结果" :span="3">{{ detail.record.resultNote || '暂无' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 进度 -->
        <div class="progress-section">
          <h4 class="section-title">处理进度</h4>
          <el-progress :percentage="detail.progress.completionRate" :status="progressStatus(detail.progress.completionRate)" />
          <div class="progress-stats">
            <span>共 {{ detail.progress.total }} 项</span>
            <span class="stat-pending">待处理 {{ detail.progress.pending }}</span>
            <span class="stat-progress">进行中 {{ detail.progress.inProgress }}</span>
            <span class="stat-handled">已处理 {{ detail.progress.handled }}</span>
            <span class="stat-skipped">已跳过 {{ detail.progress.skipped }}</span>
          </div>
        </div>

        <!-- 明细 -->
        <h4 class="section-title">召回明细</h4>
        <el-tabs v-model="detailTab">
          <el-tab-pane v-for="t in ['work_order', 'report', 'defect', 'exception']" :key="t" :name="t">
            <template #label>
              <span>{{ itemTypeLabel(t) }} ({{ itemsByType(t).length }})</span>
            </template>
            <el-table :data="itemsByType(t)" size="small" max-height="280">
              <el-table-column prop="refNo" label="单据号" width="170" />
              <el-table-column label="类型" width="100">
                <template #default="{ row }">{{ itemTypeLabel(row.itemType) }}</template>
              </el-table-column>
              <el-table-column prop="snapshotQty" label="快照数量" width="100" align="right" />
              <el-table-column prop="snapshotStatus" label="快照状态" width="100" />
              <el-table-column label="处理状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="handleStatusTag(row.handleStatus)" size="small">{{ handleStatusLabel(row.handleStatus) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="handleNote" label="处理说明" min-width="200" show-overflow-tooltip />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </template>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button v-if="detail?.record.status === 'in_progress'" type="primary"
          @click="showCompleteDialog">标记完成</el-button>
        <el-button v-if="detail?.record.status === 'completed'" type="success"
          @click="closeRecall">关闭归档</el-button>
      </template>
    </el-dialog>

    <!-- 完成/关闭原因 -->
    <el-dialog v-model="reasonDialog.visible" :title="reasonDialog.title" width="480px" :close-on-click-modal="false" @keyup.enter="confirmReason">
      <el-form label-width="80px">
        <el-form-item label="处理结果" required>
          <el-input v-model="reasonDialog.resultNote" type="textarea" :rows="4"
            placeholder="请填写召回处理结果/总结,例如:已联系客户 X 退货 Y 件,封存 Z 件" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reasonDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="reasonDialog.loading" @click="confirmReason">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Promotion, CircleClose, Loading, WarningFilled, CircleCheck } from '@element-plus/icons-vue'
import { recallApi, type RecallDetailVO } from '@/api'

const router = useRouter()

// ========== 状态 ==========
const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const query = reactive({ pageNo: 1, pageSize: 20, status: '', level: '', lotNo: '' })
const stats = reactive({ total: 0, inProgress: 0, urgent: 0, closed: 0 })

const detailVisible = ref(false)
const detail = ref<RecallDetailVO | null>(null)
const detailTab = ref('work_order')

const reasonDialog = reactive({
  visible: false,
  title: '',
  loading: false,
  targetStatus: '',
  resultNote: '',
  targetId: 0
})

// ========== 方法 ==========
const fetchData = async () => {
  loading.value = true
  try {
    const res = await recallApi.page({
      pageNo: query.pageNo,
      pageSize: query.pageSize,
      status: query.status || undefined,
      level: query.level || undefined,
      lotNo: query.lotNo || undefined
    })
    tableData.value = res.data.data.records || []
    total.value = res.data.data.total
    // 简单统计
    stats.total = total.value
    stats.inProgress = tableData.value.filter((r: any) => r.status === 'in_progress').length
    stats.urgent = tableData.value.filter((r: any) => r.level === 'urgent').length
    stats.closed = tableData.value.filter((r: any) => ['closed', 'completed'].includes(r.status)).length
  } catch { /* ignore */ } finally { loading.value = false }
}

const handleSearch = () => { query.pageNo = 1; fetchData() }
const handleReset = () => {
  query.lotNo = ''; query.status = ''; query.level = ''; query.pageNo = 1
  fetchData()
}

const goWizard = () => router.push({ name: 'RecallWizard' })

const openDetail = async (row: any) => {
  try {
    const res = await recallApi.detail(row.id)
    detail.value = res.data.data
    detailVisible.value = true
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载详情失败')
  }
}

const itemsByType = (t: string) => (detail.value?.items || []).filter((x: any) => x.itemType === t)

const advanceStatus = async (row: any, status: string) => {
  if (status === 'completed') {
    reasonDialog.title = `完成召回单 ${row.recallNo}`
    reasonDialog.targetStatus = 'completed'
    reasonDialog.targetId = row.id
    reasonDialog.resultNote = ''
    reasonDialog.visible = true
    return
  }
  // cancelled 不需要原因
  try {
    await ElMessageBox.confirm(`确定取消召回单 ${row.recallNo}?`, '取消确认', { type: 'warning' })
    await recallApi.updateStatus(row.id, 'cancelled', '手动取消')
    ElMessage.success('已取消')
    fetchData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    }
  }
}

const showCompleteDialog = () => {
  if (!detail.value) return
  reasonDialog.title = `完成召回单 ${detail.value.record.recallNo}`
  reasonDialog.targetStatus = 'completed'
  reasonDialog.targetId = detail.value.record.id
  reasonDialog.resultNote = ''
  reasonDialog.visible = true
}

const closeRecall = async () => {
  if (!detail.value) return
  try {
    await recallApi.updateStatus(detail.value.record.id, 'closed', detail.value.record.resultNote || '归档关闭')
    ElMessage.success('召回单已关闭归档')
    detailVisible.value = false
    fetchData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '关闭失败')
  }
}

const confirmReason = async () => {
  if (!reasonDialog.resultNote.trim()) {
    ElMessage.warning('请填写处理结果')
    return
  }
  reasonDialog.loading = true
  try {
    await recallApi.updateStatus(reasonDialog.targetId, reasonDialog.targetStatus, reasonDialog.resultNote)
    ElMessage.success('已保存')
    reasonDialog.visible = false
    if (reasonDialog.targetStatus === 'completed' && detail.value) {
      // 刷新详情
      const res = await recallApi.detail(reasonDialog.targetId)
      detail.value = res.data.data
    }
    fetchData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    reasonDialog.loading = false
  }
}

// ========== 辅助 ==========
const statusLabel = (s: string) => ({ draft: '草稿', in_progress: '处理中', completed: '已完成', closed: '已关闭', cancelled: '已取消' })[s] || s
const statusTag = (s: string) => ({ draft: 'info', in_progress: 'warning', completed: 'success', closed: '', cancelled: 'danger' })[s] || ''
const levelLabel = (l: string) => ({ urgent: '紧急', high: '高', normal: '普通' })[l] || l
const levelTag = (l: string) => ({ urgent: 'danger', high: 'warning', normal: 'info' })[l] || 'info'
const reasonTypeLabel = (r: string) => ({ customer_complaint: '客户投诉', quality_risk: '质量风险', regulatory: '法规要求', supplier: '供应商问题', other: '其他' })[r] || r || '-'
const itemTypeLabel = (t: string) => ({ work_order: '工单', report: '报工', defect: '不良', exception: '异常' })[t] || t
const handleStatusLabel = (s: string) => ({ pending: '待处理', in_progress: '进行中', handled: '已处理', skipped: '已跳过' })[s] || s
const handleStatusTag = (s: string) => ({ pending: 'info', in_progress: 'warning', handled: 'success', skipped: '' })[s] || ''
const progressStatus = (rate: number) => rate >= 100 ? 'success' : rate >= 50 ? '' : 'warning'

onMounted(() => fetchData())
</script>

<style scoped>
.recall-list { padding: 16px; }
.page-header { margin-bottom: 16px; }
.bilingual-title { display: flex; align-items: center; gap: 8px; font-size: 18px; font-weight: 600; }
.bilingual-title .divider { width: 4px; height: 18px; background: #409eff; border-radius: 2px; }
.bilingual-title .en { font-size: 12px; color: #909399; font-weight: 400; }
.page-desc { color: #909399; font-size: 13px; margin-top: 4px; }

.kpi-row { margin-bottom: 16px; }
.kpi-card { background: #f7f9fc; }
.kpi-card.warning { background: #fdf6ec; }
.kpi-card.danger { background: #fef0f0; }
.kpi-card.info { background: #f0f9eb; }
.kpi-inner { display: flex; justify-content: space-between; align-items: center; }
.kpi-info { display: flex; flex-direction: column; }
.kpi-label { color: #909399; font-size: 12px; }
.kpi-value { font-size: 24px; font-weight: 600; color: #303133; margin-top: 4px; }
.kpi-icon { font-size: 32px; color: #c0c4cc; }
.kpi-card.warning .kpi-icon { color: #e6a23c; }
.kpi-card.danger .kpi-icon { color: #f56c6c; }
.kpi-card.info .kpi-icon { color: #67c23a; }

.toolbar-card, .table-card { margin-bottom: 16px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; }
.toolbar-left { display: flex; gap: 8px; align-items: center; }

.impact-stat { font-size: 12px; color: #606266; }
.impact-stat span { margin: 0 2px; }
.qty-num { color: #f56c6c; font-weight: 600; }

.progress-section { margin: 20px 0; }
.section-title { font-size: 14px; font-weight: 600; margin: 16px 0 12px; color: #303133; }
.progress-stats { display: flex; gap: 16px; margin-top: 8px; font-size: 12px; color: #909399; }
.stat-pending { color: #909399; }
.stat-progress { color: #e6a23c; }
.stat-handled { color: #67c23a; }
.stat-skipped { color: #c0c4cc; }
</style>
