<template>
  <el-dialog v-model="visible" title="上报生产异常" width="580px" :close-on-click-modal="false" destroy-on-close @keyup.enter="handleSubmit">
    <!-- 操作指引 -->
    <el-alert
      title="及时上报生产异常，选择异常类型和等级，可关联暂停相关工单。异常处理流程：上报 → 受理 → 处理 → 关闭。"
      type="warning"
      show-icon
      :closable="false"
      class="guide-banner"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="mt-16">
      <!-- 异常类型 -->
      <el-form-item label="异常类型" prop="exceptionTypeId">
        <el-select v-model="form.exceptionTypeId" placeholder="选择异常类型（可搜索）" style="width: 100%" filterable>
          <el-option
            v-for="t in types"
            :key="t.id"
            :label="`[${t.level}] ${t.name}`"
            :value="t.id"
          >
            <div class="type-option">
              <el-tag :type="levelTag(t.level)" size="small" effect="dark" class="type-level">{{ t.level }}</el-tag>
              <span class="type-name">{{ t.name }}</span>
              <span v-if="t.timeoutMinutes" class="type-timeout">超时: {{ t.timeoutMinutes }}min</span>
            </div>
          </el-option>
        </el-select>
      </el-form-item>

      <!-- 关联工单 -->
      <el-form-item label="关联工单">
        <el-select
          v-model="form.workOrderId"
          filterable
          placeholder="可选，选择关联的工单"
          style="width: 100%"
          clearable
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
            </div>
          </el-option>
        </el-select>
      </el-form-item>

      <!-- 异常描述 -->
      <el-form-item label="异常描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="4"
          placeholder="请详细描述异常情况，包括：发生时间、地点、现象、影响范围等"
        />
      </el-form-item>

      <!-- 暂停工单 -->
      <el-form-item label="暂停工单">
        <div class="pause-switch">
          <el-switch v-model="form.isPausedWorkOrder" />
          <span class="pause-hint">
            {{ form.isPausedWorkOrder ? '勾选后，关联工单将自动暂停生产' : '如异常影响生产，建议暂停关联工单' }}
          </span>
        </div>
      </el-form-item>

      <!-- V3.3 影响评估：根因 + 停机 + 影响数量 -->
      <el-form-item label="根因分类">
        <el-select v-model="form.rootCause" placeholder="选择根因（便于追因）" clearable style="width: 100%">
          <el-option label="设备" value="equipment" />
          <el-option label="物料" value="material" />
          <el-option label="工艺" value="process" />
          <el-option label="质量" value="quality" />
          <el-option label="人员" value="human" />
          <el-option label="其他" value="other" />
        </el-select>
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="影响停机(分)">
            <el-input-number v-model="form.impactDowntimeMinutes" :min="0" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="影响数量(件)">
            <el-input-number v-model="form.impactQty" :min="0" :precision="0" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="danger" :loading="submitting" v-offline="'网络恢复后才能上报异常'" @click="handleSubmit">
        <el-icon style="margin-right: 4px;"><AlarmClock /></el-icon>
        上报异常
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { AlarmClock } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { exceptionApi, masterDataApi, workOrderApi } from '@/api'

const props = defineProps<{ visible: boolean }>()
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
const types = ref<any[]>([])
const workOrders = ref<any[]>([])

const form = reactive({
  exceptionTypeId: undefined as number | undefined,
  workOrderId: undefined as number | undefined,
  description: '',
  isPausedWorkOrder: false,
  // V3.3 影响评估
  rootCause: undefined as string | undefined,
  impactDowntimeMinutes: undefined as number | undefined,
  impactQty: undefined as number | undefined
})

const rules: FormRules = {
  exceptionTypeId: [{ required: true, message: '请选择异常类型', trigger: 'change' }],
  description: [{ required: true, message: '请输入异常描述', trigger: 'blur' }]
}

const levelTag = (l: string) => {
  const map: any = { L1: 'info', L2: 'warning', L3: 'danger', L4: '' }
  return map[l] || 'info'
}

const resetForm = () => {
  form.exceptionTypeId = undefined
  form.workOrderId = undefined
  form.description = ''
  form.isPausedWorkOrder = false
  form.rootCause = undefined
  form.impactDowntimeMinutes = undefined
  form.impactQty = undefined
  formRef.value?.clearValidate()
}

const loadOptions = async () => {
  try {
    const [typeRes, woRes] = await Promise.all([
      masterDataApi.exceptionTypes(),
      workOrderApi.page({ pageNo: 1, pageSize: 200 })
    ])
    types.value = typeRes.data.data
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
    await exceptionApi.create({
      exceptionTypeId: form.exceptionTypeId!,
      workOrderId: form.workOrderId || undefined,
      description: form.description,
      isPausedWorkOrder: form.isPausedWorkOrder,
      rootCause: form.rootCause,
      impactDowntimeMinutes: form.impactDowntimeMinutes,
      impactQty: form.impactQty
    })
    ElMessage.success('异常已上报')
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

.type-option {
  display: flex;
  align-items: center;
  gap: 8px;
}
.type-level {
  min-width: 36px;
  text-align: center;
}
.type-name {
  color: #303133;
}
.type-timeout {
  font-size: 11px;
  color: #909399;
  margin-left: auto;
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

.pause-switch {
  display: flex;
  align-items: center;
  gap: 12px;
}
.pause-hint {
  font-size: 12px;
  color: #909399;
}
</style>