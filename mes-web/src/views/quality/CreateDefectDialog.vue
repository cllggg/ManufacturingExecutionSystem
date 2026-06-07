<template>
  <el-dialog v-model="visible" title="登记不良" width="560px" :close-on-click-modal="false" destroy-on-close @keyup.enter="handleSubmit">
    <!-- 操作指引 -->
    <el-alert
      title="登记不良品信息，选择不良代码并明确责任分类（物料/制程/设计）和处理方式（返工/报废等）。"
      type="info"
      show-icon
      :closable="false"
      class="guide-banner"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="mt-16">
      <!-- 关联工单 -->
      <el-form-item label="关联工单" prop="workOrderId">
        <el-select
          v-model="form.workOrderId"
          filterable
          placeholder="选择工单（支持搜索）"
          style="width: 100%"
        >
          <el-option
            v-for="wo in workOrders"
            :key="wo.id"
            :label="`${wo.workOrderNo} - ${wo.productName}`"
            :value="wo.id"
          >
            <div class="wo-option">
              <span class="wo-no">{{ wo.workOrderNo }}</span>
              <span class="wo-product">{{ wo.productName }}</span>
              <el-tag size="small" type="info">{{ wo.status === 'in_process' ? '生产中' : wo.status }}</el-tag>
            </div>
          </el-option>
        </el-select>
        <!-- V3.10 - 工单选定后展示批次/产线回填,提升可追溯性 -->
        <div v-if="currentWorkOrder" class="wo-context">
          <el-tag size="small" type="success" effect="plain">批次 {{ form.lotNo || '—' }}</el-tag>
          <el-tag size="small" type="warning" effect="plain">产线 {{ currentWorkOrder.lineName || (form.lineId ? '#' + form.lineId : '—') }}</el-tag>
          <span class="wo-hint">批次/产线将自动关联,便于后续召回反查</span>
        </div>
      </el-form-item>

      <!-- 不良代码 -->
      <el-form-item label="不良代码" prop="defectCodeId">
        <el-select
          v-model="form.defectCodeId"
          placeholder="选择不良类型"
          style="width: 100%"
          filterable
        >
          <el-option
            v-for="d in defectCodes"
            :key="d.id"
            :label="`[${d.code}] ${d.name}`"
            :value="d.id"
          >
            <div class="dc-option">
              <span class="dc-code">{{ d.code }}</span>
              <span class="dc-name">{{ d.name }}</span>
              <el-tag v-if="d.category" size="small" type="info" effect="plain">{{ d.category }}</el-tag>
            </div>
          </el-option>
        </el-select>
      </el-form-item>

      <!-- 不良数量 -->
      <el-form-item label="不良数量" prop="defectQty">
        <el-input-number v-model="form.defectQty" :min="1" :max="99999" style="width: 200px;" />
      </el-form-item>

      <!-- 不良详情 -->
      <el-divider content-position="left">不良详情</el-divider>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="责任分类" prop="responsibilityType">
            <el-select v-model="form.responsibilityType" style="width: 100%">
              <el-option label="物料" value="material">
                <el-icon style="color: #f56c6c; margin-right: 6px;"><CircleClose /></el-icon>
                <span>物料不良</span>
              </el-option>
              <el-option label="制程" value="process">
                <el-icon style="color: #e6a23c; margin-right: 6px;"><Warning /></el-icon>
                <span>制程不良</span>
              </el-option>
              <el-option label="设计" value="design">
                <el-icon style="color: #409eff; margin-right: 6px;"><Edit /></el-icon>
                <span>设计不良</span>
              </el-option>
              <el-option label="其他" value="other">
                <el-icon style="color: #909399; margin-right: 6px;"><QuestionFilled /></el-icon>
                <span>其他</span>
              </el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="处理方式" prop="disposition">
            <el-select v-model="form.disposition" style="width: 100%">
              <el-option label="返工" value="rework">
                <el-icon style="color: #e6a23c; margin-right: 6px;"><Refresh /></el-icon>
                <span>返工修复</span>
              </el-option>
              <el-option label="报废" value="scrap">
                <el-icon style="color: #f56c6c; margin-right: 6px;"><Delete /></el-icon>
                <span>报废处理</span>
              </el-option>
              <el-option label="让步接收" value="concession">
                <el-icon style="color: #67c23a; margin-right: 6px;"><Check /></el-icon>
                <span>让步接收</span>
              </el-option>
              <el-option label="待定" value="pending">
                <el-icon style="color: #909399; margin-right: 6px;"><Clock /></el-icon>
                <span>待定处理</span>
              </el-option>
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="原因说明">
        <el-input
          v-model="form.reasonDesc"
          type="textarea"
          :rows="3"
          placeholder="请描述不良产生的原因（选填，如：来料划伤、操作失误等）"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">提交登记</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { CircleClose, Warning, Edit, QuestionFilled, Refresh, Delete, Check, Clock } from '@element-plus/icons-vue'
import { defectApi, masterDataApi, workOrderApi } from '@/api'

const props = defineProps<{
  visible: boolean
  prefillWorkOrderId?: number
  prefillDefectQty?: number
}>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'success'): void }>()

const visible = ref(false)
watch(() => props.visible, v => {
  visible.value = v
  if (v) {
    loadOptions()
    resetForm()
  }
})
watch(visible, v => emit('update:visible', v))

const formRef = ref<FormInstance>()
const submitting = ref(false)
const defectCodes = ref<any[]>([])
const workOrders = ref<any[]>([])

const form = reactive({
  workOrderId: undefined as number | undefined,
  defectCodeId: undefined as number | undefined,
  defectQty: 1,
  responsibilityType: 'process',
  disposition: 'rework',
  reasonDesc: '',
  // V3.10 - 工单关联字段(选工单后自动回填,保证批次召回可定位)
  lotNo: '' as string,
  lineId: undefined as number | undefined
})

// V3.10 - 监听工单变化,自动回填 lotNo/lineId
const currentWorkOrder = computed(() => workOrders.value.find((w: any) => w.id === form.workOrderId))
watch(currentWorkOrder, (wo) => {
  if (wo) {
    form.lotNo = wo.lotNo || ''
    form.lineId = wo.lineId
  } else {
    form.lotNo = ''
    form.lineId = undefined
  }
})

const rules: FormRules = {
  workOrderId: [{ required: true, message: '请选择关联工单', trigger: 'change' }],
  defectCodeId: [{ required: true, message: '请选择不良代码', trigger: 'change' }],
  defectQty: [{ required: true, message: '请输入不良数量', trigger: 'blur' }],
  responsibilityType: [{ required: true, message: '请选择责任分类', trigger: 'change' }],
  disposition: [{ required: true, message: '请选择处理方式', trigger: 'change' }]
}

const resetForm = () => {
  form.workOrderId = props.prefillWorkOrderId
  form.defectCodeId = undefined
  form.defectQty = props.prefillDefectQty && props.prefillDefectQty > 0 ? props.prefillDefectQty : 1
  form.responsibilityType = 'process'
  form.disposition = 'rework'
  form.reasonDesc = ''
  formRef.value?.clearValidate()
}

const loadOptions = async () => {
  try {
    const [dcRes, woRes] = await Promise.all([
      masterDataApi.defectCodes(),
      workOrderApi.page({ pageNo: 1, pageSize: 200 })
    ])
    defectCodes.value = dcRes.data.data
    workOrders.value = woRes.data.data.records
  } catch {
    /* ignore */
  }
}

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await defectApi.create({
      workOrderId: form.workOrderId!,
      defectCodeId: form.defectCodeId!,
      defectQty: form.defectQty,
      responsibilityType: form.responsibilityType,
      disposition: form.disposition,
      reasonDesc: form.reasonDesc,
      // V3.10 - 携带批次/产线信息,保证召回能反查
      lotNo: form.lotNo,
      lineId: form.lineId
    })
    ElMessage.success('不良登记成功')
    visible.value = false
    emit('success')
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

/* V3.10 - 工单上下文(批次/产线)回填展示 */
.wo-context {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding: 6px 10px;
  background: #f5f7fa;
  border-radius: 4px;
}
.wo-hint {
  font-size: 12px;
  color: #909399;
}

.dc-option {
  display: flex;
  align-items: center;
  gap: 8px;
}
.dc-code {
  font-weight: 600;
  font-size: 13px;
  color: #f56c6c;
}
.dc-name {
  color: #606266;
}
</style>