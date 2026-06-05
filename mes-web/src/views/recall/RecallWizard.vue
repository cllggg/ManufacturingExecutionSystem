<!--
  RecallWizard - 批次召回向导（V3.4）
  5 步：①输入批次号 → ②追溯结果展示 → ③选择召回范围 → ④填写召回信息 → ⑤确认提交
-->
<template>
  <div class="recall-wizard">
    <!-- 页头 -->
    <div class="page-header">
      <div class="bilingual-title">
        <span class="divider" />
        <span class="zh">批次召回向导</span>
        <span class="en">Recall Wizard</span>
      </div>
      <p class="page-desc">按批次号反查所有受影响的工单/报工/不良/异常，圈定召回范围并提交召回单。</p>
    </div>

    <!-- 步骤条 -->
    <el-steps :active="currentStep" align-center finish-status="success" class="wizard-steps">
      <el-step title="输入批次号" icon="Promotion" />
      <el-step title="追溯结果" icon="Search" />
      <el-step title="选择范围" icon="Select" />
      <el-step title="召回信息" icon="EditPen" />
      <el-step title="确认提交" icon="Check" />
    </el-steps>

    <!-- 步骤内容区 -->
    <el-card shadow="never" class="step-card" v-loading="loading">
      <!-- ========== Step 1: 输入批次号 ========== -->
      <div v-show="currentStep === 0">
        <el-alert
          title="请输入待召回的批次号（lot_no）。系统将按批次号反查所有关联的工单/报工/不良/异常记录。"
          type="info" show-icon :closable="false" class="guide-banner" />
        <el-form :model="step1" label-width="100px" style="margin-top: 16px;">
          <el-form-item label="批次号" required>
            <el-input
              v-model="step1.lotNo"
              placeholder="输入批次号,例如 LOT-20260605-001 或扫码"
              size="large"
              clearable
              @keyup.enter="handleTrace" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="large" :icon="Search" :loading="tracing" @click="handleTrace">
              追溯批次
            </el-button>
            <el-button @click="resetAll">重置</el-button>
          </el-form-item>
        </el-form>
        <!-- 提示：批次号为空时的历史召回记录 -->
        <el-divider content-position="left">最近召回</el-divider>
        <el-empty v-if="!recentRecalls.length" description="暂无历史召回记录" :image-size="80" />
        <el-table v-else :data="recentRecalls" stripe size="small" @row-click="(row: any) => useRecent(row)">
          <el-table-column prop="recallNo" label="召回单号" width="170" />
          <el-table-column prop="lotNo" label="批次号" width="160" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="level" label="级别" width="80">
            <template #default="{ row }">
              <el-tag :type="levelTag(row.level)" size="small">{{ levelLabel(row.level) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="reason" label="原因" show-overflow-tooltip />
          <el-table-column prop="createdTime" label="创建时间" width="170" />
        </el-table>
      </div>

      <!-- ========== Step 2: 追溯结果 ========== -->
      <div v-show="currentStep === 1">
        <template v-if="traceData">
          <el-alert
            :title="`批次 ${traceData.lotNo} 追溯结果：${traceData.summary.workOrderCount} 工单 / ${traceData.summary.reportCount} 报工 / ${traceData.summary.defectCount} 不良 / ${traceData.summary.exceptionCount} 异常`"
            :type="hasImpact ? 'warning' : 'success'" show-icon :closable="false" class="guide-banner" />
          <el-row :gutter="16" class="summary-row">
            <el-col :span="6">
              <el-card shadow="never" class="summary-card">
                <div class="summary-label">影响工单</div>
                <div class="summary-value">{{ traceData.summary.workOrderCount }}</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="never" class="summary-card">
                <div class="summary-label">报工总数(件)</div>
                <div class="summary-value">{{ traceData.summary.totalReportedQty }}</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="never" class="summary-card danger">
                <div class="summary-label">不良件数</div>
                <div class="summary-value">{{ traceData.summary.totalDefectQty }}</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="never" class="summary-card warning">
                <div class="summary-label">异常数</div>
                <div class="summary-value">{{ traceData.summary.exceptionCount }}</div>
              </el-card>
            </el-col>
          </el-row>

          <el-tabs v-model="activeTab" class="trace-tabs">
            <el-tab-pane :label="`工单 (${traceData.workOrders.length})`" name="wo">
              <el-table :data="traceData.workOrders" stripe size="small" max-height="320">
                <el-table-column prop="workOrderNo" label="工单号" width="160" />
                <el-table-column prop="productCode" label="产品编码" width="120" />
                <el-table-column prop="productName" label="产品名称" min-width="160" show-overflow-tooltip />
                <el-table-column prop="lineName" label="产线" width="100" />
                <el-table-column prop="planQty" label="计划" width="80" align="right" />
                <el-table-column prop="reportedQty" label="已报工" width="80" align="right" />
                <el-table-column label="状态" width="100">
                  <template #default="{ row }">
                    <el-tag :type="woStatusTag(row.status)" size="small">{{ row.status }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="priority" label="优先级" width="80" />
              </el-table>
            </el-tab-pane>
            <el-tab-pane :label="`报工 (${traceData.reports.length})`" name="rp">
              <el-table :data="traceData.reports" stripe size="small" max-height="320">
                <el-table-column prop="reportNo" label="报工单号" width="160" />
                <el-table-column prop="reportTime" label="报工时间" width="170" />
                <el-table-column prop="employeeName" label="操作员" width="100" />
                <el-table-column prop="reportQty" label="总数" width="80" align="right" />
                <el-table-column prop="goodQty" label="合格" width="80" align="right" />
                <el-table-column prop="defectQty" label="不良" width="80" align="right" />
              </el-table>
            </el-tab-pane>
            <el-tab-pane :label="`不良 (${traceData.defects.length})`" name="df">
              <el-table :data="traceData.defects" stripe size="small" max-height="320">
                <el-table-column prop="defectRecordNo" label="不良单号" width="160" />
                <el-table-column prop="defectCode" label="不良代码" width="100" />
                <el-table-column prop="defectQty" label="数量" width="80" align="right" />
                <el-table-column label="严重度" width="80">
                  <template #default="{ row }">
                    <el-tag :type="severityTag(row.severity)" size="small">{{ severityLabel(row.severity) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="处置" width="100">
                  <template #default="{ row }">
                    <el-tag :type="dispTag(row.disposition)" size="small">{{ dispLabel(row.disposition) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="createdTime" label="登记时间" width="170" />
              </el-table>
            </el-tab-pane>
            <el-tab-pane :label="`异常 (${traceData.exceptions.length})`" name="ex">
              <el-table :data="traceData.exceptions" stripe size="small" max-height="320">
                <el-table-column prop="exceptionNo" label="异常单号" width="160" />
                <el-table-column prop="exceptionType" label="类型" width="120" />
                <el-table-column label="等级" width="80">
                  <template #default="{ row }">
                    <el-tag :type="levelTag(row.currentLevel || row.exceptionLevel)" size="small">{{ row.currentLevel || row.exceptionLevel }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="状态" width="100">
                  <template #default="{ row }">
                    <el-tag :type="exStatusTag(row.status)" size="small">{{ row.status }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="rootCause" label="根因" width="100" />
                <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </template>
        <el-empty v-else description="未追溯,请先在第 1 步输入批次号" :image-size="100" />
      </div>

      <!-- ========== Step 3: 选择召回范围 ========== -->
      <div v-show="currentStep === 2">
        <el-alert
          title="勾选要纳入本次召回的明细项（默认全选）。取消勾选的项不会进入召回清单。"
          type="info" show-icon :closable="false" class="guide-banner" />
        <div class="select-actions">
          <el-button text type="primary" @click="selectAll(true)">全选</el-button>
          <el-button text type="primary" @click="selectAll(false)">全不选</el-button>
          <span class="select-stat">已选 {{ selectedCount }} / {{ totalItems }} 项</span>
        </div>
        <el-collapse v-model="activePanels" multiple class="select-collapse">
          <el-collapse-item :title="`工单 (${traceData?.workOrders.length || 0})`" name="wo">
            <el-checkbox-group v-model="selected.wo">
              <div v-for="wo in traceData?.workOrders" :key="`wo-${wo.id}`" class="check-row">
                <el-checkbox :value="wo.id" :label="wo.id">
                  <span class="check-label">
                    <strong>{{ wo.workOrderNo }}</strong>
                    <span class="check-meta">{{ wo.productName }} · 计划 {{ wo.planQty }} · 已报 {{ wo.reportedQty }}</span>
                  </span>
                </el-checkbox>
              </div>
              <el-empty v-if="!traceData?.workOrders.length" description="无工单数据" :image-size="60" />
            </el-checkbox-group>
          </el-collapse-item>
          <el-collapse-item :title="`报工 (${traceData?.reports.length || 0})`" name="rp">
            <el-checkbox-group v-model="selected.rp">
              <div v-for="r in traceData?.reports" :key="`rp-${r.id}`" class="check-row">
                <el-checkbox :value="r.id" :label="r.id">
                  <span class="check-label">
                    <strong>{{ r.reportNo }}</strong>
                    <span class="check-meta">{{ r.reportTime }} · {{ r.employeeName }} · 报工 {{ r.reportQty }}</span>
                  </span>
                </el-checkbox>
              </div>
              <el-empty v-if="!traceData?.reports.length" description="无报工数据" :image-size="60" />
            </el-checkbox-group>
          </el-collapse-item>
          <el-collapse-item :title="`不良 (${traceData?.defects.length || 0})`" name="df">
            <el-checkbox-group v-model="selected.df">
              <div v-for="d in traceData?.defects" :key="`df-${d.id}`" class="check-row">
                <el-checkbox :value="d.id" :label="d.id">
                  <span class="check-label">
                    <strong>{{ d.defectRecordNo }}</strong>
                    <span class="check-meta">{{ d.defectCode }} · {{ d.defectQty }} 件 · {{ d.severity }}</span>
                  </span>
                </el-checkbox>
              </div>
              <el-empty v-if="!traceData?.defects.length" description="无不良数据" :image-size="60" />
            </el-checkbox-group>
          </el-collapse-item>
          <el-collapse-item :title="`异常 (${traceData?.exceptions.length || 0})`" name="ex">
            <el-checkbox-group v-model="selected.ex">
              <div v-for="e in traceData?.exceptions" :key="`ex-${e.id}`" class="check-row">
                <el-checkbox :value="e.id" :label="e.id">
                  <span class="check-label">
                    <strong>{{ e.exceptionNo }}</strong>
                    <span class="check-meta">{{ e.exceptionType }} · 等级 {{ e.currentLevel || e.exceptionLevel }} · {{ e.rootCause }}</span>
                  </span>
                </el-checkbox>
              </div>
              <el-empty v-if="!traceData?.exceptions.length" description="无异常数据" :image-size="60" />
            </el-checkbox-group>
          </el-collapse-item>
        </el-collapse>
      </div>

      <!-- ========== Step 4: 召回信息 ========== -->
      <div v-show="currentStep === 3">
        <el-alert
          title="请填写召回单的关键信息：级别、原因、负责人、计划完成时间、通知范围。"
          type="info" show-icon :closable="false" class="guide-banner" />
        <el-form ref="recallFormRef" :model="recallForm" :rules="recallRules" label-width="120px" style="margin-top: 16px;">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="召回级别" prop="level">
                <el-radio-group v-model="recallForm.level">
                  <el-radio-button value="urgent">紧急</el-radio-button>
                  <el-radio-button value="high">高</el-radio-button>
                  <el-radio-button value="normal">普通</el-radio-button>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="原因类型">
                <el-select v-model="recallForm.reasonType" placeholder="选择原因类型" clearable style="width: 100%">
                  <el-option label="客户投诉" value="customer_complaint" />
                  <el-option label="质量风险" value="quality_risk" />
                  <el-option label="法规要求" value="regulatory" />
                  <el-option label="供应商问题" value="supplier" />
                  <el-option label="其他" value="other" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="召回原因" prop="reason">
            <el-input v-model="recallForm.reason" type="textarea" :rows="3"
              placeholder="详细描述召回原因,例如:客户投诉批次产品在 X 场景下出现 Y 问题..." />
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="处理负责人">
                <el-input v-model="recallForm.ownerName" placeholder="负责人姓名" clearable />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="计划完成时间">
                <el-date-picker v-model="recallForm.planCompleteTime" type="datetime"
                  placeholder="选择日期时间" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="通知范围">
            <el-input v-model="recallForm.notifyScope"
              placeholder="可选,例如:质量部,生产部,销售部,客户经理张三(逗号分隔)" />
          </el-form-item>
        </el-form>
      </div>

      <!-- ========== Step 5: 确认提交 ========== -->
      <div v-show="currentStep === 4">
        <el-alert
          title="请核对召回单信息,确认无误后点击「提交召回」按钮。提交后系统将自动生成召回单号并进入处理流程。"
          type="success" show-icon :closable="false" class="guide-banner" />
        <el-descriptions :column="2" border style="margin-top: 16px;">
          <el-descriptions-item label="批次号">{{ recallForm.lotNo }}</el-descriptions-item>
          <el-descriptions-item label="召回级别">
            <el-tag :type="levelTag(recallForm.level)" size="small">{{ levelLabel(recallForm.level) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="原因类型">{{ reasonTypeLabel(recallForm.reasonType) }}</el-descriptions-item>
          <el-descriptions-item label="处理负责人">{{ recallForm.ownerName || '未指定' }}</el-descriptions-item>
          <el-descriptions-item label="计划完成">{{ formatTime(recallForm.planCompleteTime) || '未指定' }}</el-descriptions-item>
          <el-descriptions-item label="通知范围">{{ recallForm.notifyScope || '默认通知相关人员' }}</el-descriptions-item>
          <el-descriptions-item label="召回原因" :span="2">{{ recallForm.reason }}</el-descriptions-item>
          <el-descriptions-item label="召回范围" :span="2">
            <span class="range-stat">
              工单 {{ selected.wo.length }} · 报工 {{ selected.rp.length }} ·
              不良 {{ selected.df.length }} · 异常 {{ selected.ex.length }}
              <span class="range-total">合计 {{ selectedCount }} 项</span>
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="影响数量" :span="2">
            <span class="impact-qty">{{ traceData?.summary.totalImpactQty || 0 }} 件</span>
            （已报工总数,含合格与不良）
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-card>

    <!-- 步骤控制按钮 -->
    <div class="wizard-actions">
      <el-button :disabled="currentStep === 0" @click="prevStep">上一步</el-button>
      <el-button v-if="currentStep < 4" type="primary" @click="nextStep" :disabled="!canGoNext">
        下一步
      </el-button>
      <el-button v-else type="success" :icon="Check" :loading="submitting" @click="handleSubmit">
        提交召回
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Search, Check } from '@element-plus/icons-vue'
import { recallApi, type LotTraceVO } from '@/api'

const router = useRouter()

// ========== 状态 ==========
const currentStep = ref(0)
const loading = ref(false)
const tracing = ref(false)
const submitting = ref(false)

const step1 = reactive({ lotNo: '' })
const traceData = ref<LotTraceVO | null>(null)
const activeTab = ref('wo')

const selected = reactive({
  wo: [] as number[],
  rp: [] as number[],
  df: [] as number[],
  ex: [] as number[]
})
const activePanels = ref(['wo', 'rp', 'df', 'ex'])
const recentRecalls = ref<any[]>([])

const recallFormRef = ref<FormInstance>()
const recallForm = reactive({
  lotNo: '',
  level: 'normal' as 'urgent' | 'high' | 'normal',
  reasonType: '' as string,
  reason: '',
  ownerName: '',
  planCompleteTime: undefined as Date | undefined,
  notifyScope: ''
})

const recallRules: FormRules = {
  level: [{ required: true, message: '请选择召回级别', trigger: 'change' }],
  reason: [{ required: true, message: '请填写召回原因', trigger: 'blur' }]
}

// ========== 计算属性 ==========
const totalItems = computed(() =>
  (traceData.value?.workOrders.length || 0) +
  (traceData.value?.reports.length || 0) +
  (traceData.value?.defects.length || 0) +
  (traceData.value?.exceptions.length || 0)
)
const selectedCount = computed(() => selected.wo.length + selected.rp.length + selected.df.length + selected.ex.length)
const hasImpact = computed(() => totalItems.value > 0)
const canGoNext = computed(() => {
  if (currentStep.value === 0) return !!step1.lotNo.trim()
  if (currentStep.value === 1) return !!traceData.value
  if (currentStep.value === 2) return selectedCount.value > 0
  if (currentStep.value === 3) return !!recallForm.level && !!recallForm.reason.trim()
  return true
})

// ========== 方法 ==========
const resetAll = () => {
  step1.lotNo = ''
  traceData.value = null
  selected.wo = []; selected.rp = []; selected.df = []; selected.ex = []
  recallForm.lotNo = ''
  recallForm.level = 'normal'
  recallForm.reason = ''
  recallForm.reasonType = ''
  recallForm.ownerName = ''
  recallForm.planCompleteTime = undefined
  recallForm.notifyScope = ''
  currentStep.value = 0
}

const handleTrace = async () => {
  const lot = step1.lotNo.trim()
  if (!lot) {
    ElMessage.warning('请输入批次号')
    return
  }
  tracing.value = true
  try {
    const res = await recallApi.trace(lot)
    traceData.value = res.data.data
    recallForm.lotNo = lot
    // 默认全选
    selected.wo = (traceData.value.workOrders || []).map((x: any) => x.id)
    selected.rp = (traceData.value.reports || []).map((x: any) => x.id)
    selected.df = (traceData.value.defects || []).map((x: any) => x.id)
    selected.ex = (traceData.value.exceptions || []).map((x: any) => x.id)
    ElMessage.success(`追溯完成,共 ${totalItems.value} 项`)
    currentStep.value = 1
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '追溯失败')
  } finally {
    tracing.value = false
  }
}

const useRecent = (row: any) => {
  step1.lotNo = row.lotNo
  handleTrace()
}

const selectAll = (sel: boolean) => {
  if (sel) {
    selected.wo = (traceData.value?.workOrders || []).map((x: any) => x.id)
    selected.rp = (traceData.value?.reports || []).map((x: any) => x.id)
    selected.df = (traceData.value?.defects || []).map((x: any) => x.id)
    selected.ex = (traceData.value?.exceptions || []).map((x: any) => x.id)
  } else {
    selected.wo = []; selected.rp = []; selected.df = []; selected.ex = []
  }
}

const prevStep = () => { if (currentStep.value > 0) currentStep.value-- }
const nextStep = () => {
  if (!canGoNext.value) {
    ElMessage.warning('请完成当前步骤必填项')
    return
  }
  if (currentStep.value < 4) currentStep.value++
}

const handleSubmit = async () => {
  const valid = await recallFormRef.value?.validate().catch(() => false)
  if (!valid) {
    ElMessage.warning('请完善召回信息')
    currentStep.value = 3
    return
  }
  submitting.value = true
  try {
    const items: any[] = []
    selected.wo.forEach(id => items.push({ itemType: 'work_order', itemId: id, included: true }))
    selected.rp.forEach(id => items.push({ itemType: 'report', itemId: id, included: true }))
    selected.df.forEach(id => items.push({ itemType: 'defect', itemId: id, included: true }))
    selected.ex.forEach(id => items.push({ itemType: 'exception', itemId: id, included: true }))

    const res = await recallApi.create({
      lotNo: recallForm.lotNo,
      level: recallForm.level,
      reason: recallForm.reason,
      reasonType: recallForm.reasonType || undefined,
      ownerName: recallForm.ownerName || undefined,
      notifyScope: recallForm.notifyScope || undefined,
      planCompleteTime: recallForm.planCompleteTime ? new Date(recallForm.planCompleteTime).toISOString() : undefined,
      items
    })
    ElMessage.success(`召回单创建成功：${res.data.data.recallNo}`)
    router.push({ name: 'RecallList' })
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '提交失败')
  } finally {
    submitting.value = false
  }
}

// ========== 辅助函数 ==========
const statusLabel = (s: string) => ({ draft: '草稿', in_progress: '处理中', completed: '已完成', closed: '已关闭', cancelled: '已取消' })[s] || s
const statusTag = (s: string) => ({ draft: 'info', in_progress: 'warning', completed: 'success', closed: '', cancelled: 'danger' })[s] || ''
const levelLabel = (l: string) => ({ urgent: '紧急', high: '高', normal: '普通' })[l] || l
const levelTag = (l: string) => ({ urgent: 'danger', high: 'warning', normal: 'info' })[l] || 'info'
const reasonTypeLabel = (r: string) => ({ customer_complaint: '客户投诉', quality_risk: '质量风险', regulatory: '法规要求', supplier: '供应商问题', other: '其他' })[r] || r || '-'
const woStatusTag = (s: string) => ({ pending: 'info', in_process: 'warning', paused: 'warning', completed: 'success', closed: 'success', cancelled: 'danger' })[s] || ''
const exStatusTag = (s: string) => ({ pending: 'info', accepted: 'warning', processing: 'warning', closed: 'success', cancelled: 'danger' })[s] || ''
const dispLabel = (d: string) => ({ rework: '返工', scrap: '报废', concession: '让步接收', pending: '待定' })[d] || d
const dispTag = (d: string) => ({ rework: 'warning', scrap: 'danger', concession: 'info', pending: '' })[d] || ''
const severityLabel = (s: string) => ({ critical: '致命', major: '严重', minor: '一般' })[s] || s
const severityTag = (s: string) => ({ critical: 'danger', major: 'warning', minor: 'info' })[s] || ''
const formatTime = (t: any) => {
  if (!t) return ''
  if (typeof t === 'string') return t
  return new Date(t).toLocaleString('zh-CN')
}

// ========== 初始化 ==========
onMounted(async () => {
  try {
    const res = await recallApi.page({ pageNo: 1, pageSize: 5 })
    recentRecalls.value = res.data.data.records || []
  } catch { /* ignore */ }
})
</script>

<style scoped>
.recall-wizard { padding: 16px; }
.page-header { margin-bottom: 16px; }
.bilingual-title { display: flex; align-items: center; gap: 8px; font-size: 18px; font-weight: 600; }
.bilingual-title .divider { width: 4px; height: 18px; background: #409eff; border-radius: 2px; }
.bilingual-title .en { font-size: 12px; color: #909399; font-weight: 400; }
.page-desc { color: #909399; font-size: 13px; margin-top: 4px; }

.wizard-steps { margin: 16px 0 24px; }
.step-card { min-height: 360px; }
.guide-banner { margin-bottom: 12px; }
.summary-row { margin: 16px 0; }
.summary-card { background: #f7f9fc; }
.summary-card.danger { background: #fef0f0; }
.summary-card.warning { background: #fdf6ec; }
.summary-label { color: #909399; font-size: 12px; }
.summary-value { font-size: 22px; font-weight: 600; color: #303133; margin-top: 4px; }
.summary-card.danger .summary-value { color: #f56c6c; }
.summary-card.warning .summary-value { color: #e6a23c; }

.trace-tabs { margin-top: 8px; }

.select-actions { display: flex; align-items: center; gap: 8px; margin: 12px 0; }
.select-stat { margin-left: auto; color: #409eff; font-size: 13px; }
.select-collapse { margin-top: 8px; }
.check-row { padding: 4px 0; }
.check-label { display: inline-flex; align-items: center; gap: 8px; }
.check-meta { color: #909399; font-size: 12px; }

.wizard-actions { display: flex; justify-content: center; gap: 16px; margin-top: 24px; padding: 16px 0; }

.range-stat { color: #303133; }
.range-total { margin-left: 8px; color: #409eff; font-weight: 600; }
.impact-qty { color: #f56c6c; font-weight: 600; font-size: 16px; }
</style>
