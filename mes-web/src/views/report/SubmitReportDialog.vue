<template>
  <el-dialog v-model="visible" title="提交生产报工" width="620px" :close-on-click-modal="false" destroy-on-close>
    <!-- 操作指引 -->
    <el-alert
      title="报工流程：选择生产工单 → 确认操作人员 → 填写合格/不良数量 → 提交。如有不良品，系统将提示登记不良记录。"
      type="info"
      show-icon
      :closable="false"
      class="guide-banner"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" style="margin-top: 16px;">
      <!-- 工单选择 -->
      <el-form-item label="生产工单" prop="workOrderId">
        <el-select
          v-model="form.workOrderId"
          filterable
          placeholder="选择/扫码：生产工单（支持扫码枪）"
          style="width: 100%"
          @change="handleWorkOrderChange"
        >
          <el-option
            v-for="wo in workOrders"
            :key="wo.id"
            :label="`${wo.workOrderNo} - ${wo.productName}`"
            :value="wo.id"
          >
            <div class="wo-option">
              <div class="wo-option-main">
                <span class="wo-no">{{ wo.workOrderNo }}</span>
                <span class="wo-product">{{ wo.productName }}</span>
                <el-tag :type="wo.priority === 'urgent' ? 'danger' : wo.priority === 'high' ? 'warning' : 'info'" size="small">
                  {{ wo.priority === 'urgent' ? '紧急' : wo.priority === 'high' ? '优先' : '普通' }}
                </el-tag>
              </div>
              <div class="wo-option-meta">
                <span>计划: {{ wo.planQty }}</span>
                <span>已报工: {{ wo.reportedQty || 0 }}</span>
                <span>余量: {{ (wo.planQty - (wo.reportedQty || 0)) }}</span>
              </div>
            </div>
          </el-option>
        </el-select>
      </el-form-item>

      <!-- 选中工单信息展示 -->
      <el-card v-if="selectedWorkOrder" shadow="never" class="wo-info-card" size="small">
        <div class="wo-info-grid">
          <div class="wo-info-item">
            <span class="label">产品编码</span>
            <span class="value">{{ selectedWorkOrder.productCode }}</span>
          </div>
          <div class="wo-info-item">
            <span class="label">产品名称</span>
            <span class="value">{{ selectedWorkOrder.productName }}</span>
          </div>
          <div class="wo-info-item">
            <span class="label">计划数量</span>
            <span class="value">{{ selectedWorkOrder.planQty }}</span>
          </div>
          <div class="wo-info-item">
            <span class="label">已报工</span>
            <span class="value">{{ selectedWorkOrder.reportedQty || 0 }}</span>
          </div>
          <div class="wo-info-item">
            <span class="label">剩余可报</span>
            <span class="value highlight">{{ remainingQty }}</span>
          </div>
          <div class="wo-info-item">
            <span class="label">产线</span>
            <span class="value">{{ selectedWorkOrder.lineName }}</span>
          </div>
        </div>
        <el-progress
          :percentage="progressPercent"
          :status="progressPercent >= 100 ? 'success' : undefined"
          :stroke-width="6"
          style="margin-top: 8px;"
        />
      </el-card>

      <!-- 操作人员 -->
      <el-form-item label="操作人员" prop="employeeId" style="margin-top: 12px;">
        <el-select v-model="form.employeeId" placeholder="选择操作人员" style="width: 100%">
          <el-option v-for="e in employees" :key="e.id" :label="e.name" :value="e.id" />
        </el-select>
      </el-form-item>

      <!-- 数量填报区域 -->
      <el-divider content-position="left">数量填报</el-divider>

      <!-- 报工上限信息条（设计文档 §5.2.1 防超报） -->
      <el-alert
        v-if="selectedWorkOrder"
        :type="overLimit ? 'error' : (nearLimit ? 'warning' : 'info')"
        show-icon
        :closable="false"
        style="margin-bottom: 12px;"
      >
        <template #title>
          <div style="display: flex; flex-wrap: wrap; gap: 24px; font-size: 13px;">
            <span>计划数量：<strong>{{ selectedWorkOrder.planQty }}</strong> 件</span>
            <span>已报工：<strong style="color: #909399;">{{ selectedWorkOrder.reportedQty || 0 }}</strong> 件</span>
            <span>剩余可报：<strong :style="{ color: remainingQty > 0 ? '#67c23a' : '#f56c6c' }">{{ remainingQty }}</strong> 件</span>
            <span>超报上限（{{ Math.round(overreportRatio * 100) }}%）：<strong :style="{ color: overLimit ? '#f56c6c' : '#409eff' }">{{ overreportLimit }}</strong> 件</span>
          </div>
        </template>
      </el-alert>

      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="报工总数" prop="reportQty">
            <el-input-number
              v-model="form.reportQty"
              :min="1"
              :max="overreportLimit"
              style="width: 100%"
              :disabled="!selectedWorkOrder"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="合格品" prop="goodQty">
            <el-input-number
              v-model="form.goodQty"
              :min="0"
              :max="form.reportQty"
              style="width: 100%"
              :disabled="!selectedWorkOrder"
            >
              <template #prefix>
                <el-icon style="color: #67c23a;"><Check /></el-icon>
              </template>
            </el-input-number>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="不良品" prop="defectQty">
            <el-input-number
              v-model="form.defectQty"
              :min="0"
              :max="form.reportQty"
              style="width: 100%"
              :disabled="!selectedWorkOrder"
            >
              <template #prefix>
                <el-icon style="color: #f56c6c;"><Close /></el-icon>
              </template>
            </el-input-number>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 数量校验提示 -->
      <el-alert
        v-if="showQtyWarning"
        :title="qtyWarningMsg"
        type="warning"
        show-icon
        :closable="false"
        class="qty-warning"
      />

      <!-- 超量阻断提示 -->
      <el-alert
        v-if="overLimit"
        :title="`已超过超报上限 ${overreportLimit} 件（计划数 × ${Math.round(overreportRatio * 100)}%）`"
        type="error"
        show-icon
        :closable="false"
        class="qty-warning"
      />

      <!-- 不良登记快捷入口 -->
      <el-card v-if="form.defectQty > 0" shadow="never" class="defect-notice" size="small">
        <div class="defect-notice-content">
          <el-icon size="20" style="color: #e6a23c;"><WarningFilled /></el-icon>
          <span>本次报工有 <strong>{{ form.defectQty }}</strong> 件不良品，提交后可立即登记不良原因</span>
        </div>
      </el-card>

      <!-- 备注 -->
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可填写生产过程中的备注信息（选填）" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button
        type="primary"
        :loading="submitting"
        :disabled="!form.workOrderId || !form.employeeId || overLimit"
        v-offline="'网络恢复后才能提交报工'"
        @click="handleSubmit"
      >
        提交报工
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Check, Close, WarningFilled } from '@element-plus/icons-vue'
import { reportApi, workOrderApi, masterDataApi } from '@/api'

const props = defineProps<{ visible: boolean }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'success'): void; (e: 'defectLink', data: { workOrderId: number; defectQty: number }): void }>()

const visible = ref(false)
watch(() => props.visible, v => {
  visible.value = v
  if (v) {
    resetForm()
    loadOptions()
  }
})
watch(visible, v => emit('update:visible', v))

const formRef = ref<FormInstance>()
const submitting = ref(false)
const workOrders = ref<any[]>([])
const employees = ref<any[]>([])
const lines = ref<any[]>([])
const selectedWorkOrder = ref<any>(null)

const form = reactive({
  workOrderId: undefined as number | undefined,
  employeeId: undefined as number | undefined,
  lineId: undefined as number | undefined,
  reportQty: 1,
  goodQty: 1,
  defectQty: 0,
  remark: ''
})

const rules: FormRules = {
  workOrderId: [{ required: true, message: '请选择生产工单', trigger: 'change' }],
  employeeId: [{ required: true, message: '请选择操作人员', trigger: 'change' }],
  reportQty: [
    { required: true, message: '请输入报工总数', trigger: 'blur' },
    { type: 'number', min: 1, message: '报工总数必须大于0', trigger: 'blur' }
  ],
  goodQty: [
    { required: true, message: '请输入合格品数量', trigger: 'blur' },
    { type: 'number', min: 0, message: '合格品数量不能为负', trigger: 'blur' }
  ]
}

const remainingQty = computed(() => {
  if (!selectedWorkOrder.value) return 0
  return Math.max(0, selectedWorkOrder.value.planQty - (selectedWorkOrder.value.reportedQty || 0))
})

const progressPercent = computed(() => {
  if (!selectedWorkOrder.value) return 0
  const plan = selectedWorkOrder.value.planQty || 1
  const reported = selectedWorkOrder.value.reportedQty || 0
  return Math.min(100, Math.round((reported / plan) * 100))
})

// 防超报：超报系数（设计文档 §5.1.9 默认 1.0）
const overreportRatio = computed(() => Number(selectedWorkOrder.value?.overreportRatio ?? 1.0))
// 本工单可报上限 = 计划数 × 系数
const overreportLimit = computed(() => {
  if (!selectedWorkOrder.value) return 99999
  return Math.floor(Number(selectedWorkOrder.value.planQty || 0) * overreportRatio.value)
})
// 当前累计已报工 + 本次报工 是否超上限
const overLimit = computed(() => {
  if (!selectedWorkOrder.value) return false
  const already = Number(selectedWorkOrder.value.reportedQty || 0)
  return (already + Number(form.reportQty || 0)) > overreportLimit.value
})
// 即将触及上限（剩余 ≤ 5%）
const nearLimit = computed(() => {
  if (!selectedWorkOrder.value) return false
  const plan = Number(selectedWorkOrder.value.planQty || 0)
  if (plan <= 0) return false
  return (remainingQty.value / plan) <= 0.05 && !overLimit.value
})

const showQtyWarning = computed(() => {
  if (!form.reportQty || !form.goodQty) return false
  return form.goodQty + form.defectQty !== form.reportQty
})

const qtyWarningMsg = computed(() => {
  const diff = form.reportQty - form.goodQty - form.defectQty
  if (diff > 0) return `合格品(${form.goodQty}) + 不良品(${form.defectQty}) = ${form.goodQty + form.defectQty}，比报工总数(${form.reportQty})少 ${diff} 件`
  if (diff < 0) return `合格品(${form.goodQty}) + 不良品(${form.defectQty}) = ${form.goodQty + form.defectQty}，比报工总数(${form.reportQty})多 ${Math.abs(diff)} 件`
  return ''
})

const resetForm = () => {
  form.workOrderId = undefined
  form.employeeId = undefined
  form.lineId = undefined
  form.reportQty = 1
  form.goodQty = 1
  form.defectQty = 0
  form.remark = ''
  selectedWorkOrder.value = null
  formRef.value?.clearValidate()
}

const loadOptions = async () => {
  try {
    const [woRes, empRes, lineRes] = await Promise.all([
      workOrderApi.page({ pageNo: 1, pageSize: 200, status: 'in_process' }),
      masterDataApi.employees(),
      masterDataApi.lines()
    ])
    workOrders.value = woRes.data.data.records
    employees.value = empRes.data.data
    lines.value = lineRes.data.data

    // B1.1：自动填入当前登录用户作为默认操作员
    // 优先级 1: 用户 store 中的 employeeId（最准确，来自 LoginVO）
    // 优先级 2: 按工号/用户名匹配
    // 优先级 3: 保持空让用户手选
    const meInfo = (window as any).__USER_INFO__
    if (meInfo?.employeeId) {
      form.employeeId = meInfo.employeeId
    } else {
      const loginName = localStorage.getItem('username') || ''
      if (loginName) {
        const me = employees.value.find((e: any) => e.code === loginName || e.name === loginName)
        if (me) form.employeeId = me.id
      }
    }
  } catch {
    /* ignore */
  }
}

const handleWorkOrderChange = (val: number) => {
  selectedWorkOrder.value = workOrders.value.find(wo => wo.id === val) || null
  if (selectedWorkOrder.value) {
    form.lineId = selectedWorkOrder.value.lineId
    // 重置数量
    form.reportQty = 1
    form.goodQty = 1
    form.defectQty = 0
  }
}

// 自动联动：良品 + 不良 = 报工总数
watch([() => form.goodQty, () => form.defectQty], ([g, d]) => {
  if (g + d > 0 && !showQtyWarning.value) {
    form.reportQty = g + d
  }
})

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  if (form.goodQty + form.defectQty !== form.reportQty) {
    ElMessage.warning('合格品 + 不良品数量必须等于报工总数，请检查')
    return
  }

  if (overLimit.value) {
    ElMessage.error(`超过超报上限 ${overreportLimit.value} 件（计划数 × ${Math.round(overreportRatio.value * 100)}%），请调整报工数量`)
    return
  }

  submitting.value = true
  try {
    // V3.3 幂等键: 每次报工生成 UUID,后端 30 分钟内同 key 仅入库一次(断网重试防重复)
    const idempotencyKey = (typeof crypto !== 'undefined' && (crypto as any).randomUUID)
      ? (crypto as any).randomUUID()
      : 'idem-' + Date.now() + '-' + Math.random().toString(36).slice(2, 10)
    await reportApi.submit({
      workOrderId: form.workOrderId!,
      employeeId: form.employeeId,
      lineId: form.lineId || 1,
      reportQty: form.reportQty,
      goodQty: form.goodQty,
      defectQty: form.defectQty,
      remark: form.remark,
      idempotencyKey
    })
    ElMessage.success('报工提交成功！')
    visible.value = false
    emit('success')

    // 设计文档 §5.3.1：报工不良 > 0 时直接打开不良登记，强制联动
    if (form.defectQty > 0 && form.workOrderId) {
      setTimeout(() => {
        ElMessageBox.confirm(
          `本次报工包含 ${form.defectQty} 件不良品，请立即登记不良原因。`,
          '不良品强制登记',
          {
            confirmButtonText: '立即登记',
            cancelButtonText: '稍后处理',
            type: 'warning',
            showClose: false
          }
        ).then(() => {
          emit('defectLink', { workOrderId: form.workOrderId!, defectQty: form.defectQty })
        }).catch(() => { /* user skipped */ })
      }, 500)
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.guide-banner {
  margin-bottom: 4px;
}

.wo-option {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 2px 0;
}
.wo-option-main {
  display: flex;
  align-items: center;
  gap: 8px;
}
.wo-no {
  font-weight: 600;
  font-size: 13px;
}
.wo-product {
  color: #606266;
  font-size: 12px;
}
.wo-option-meta {
  display: flex;
  gap: 12px;
  font-size: 11px;
  color: #909399;
}

.wo-info-card {
  margin-bottom: 8px;
  background: #f5f7fa;
}
.wo-info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}
.wo-info-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.wo-info-item .label {
  font-size: 11px;
  color: #909399;
}
.wo-info-item .value {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.wo-info-item .value.highlight {
  color: #409eff;
  font-size: 16px;
}

.qty-warning {
  margin: 8px 16px;
}

.defect-notice {
  margin: 8px 16px;
  background: #fdf6ec;
  border-color: #faecd8;
}
.defect-notice-content {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #606266;
}
.defect-notice-content strong {
  color: #e6a23c;
}
</style>