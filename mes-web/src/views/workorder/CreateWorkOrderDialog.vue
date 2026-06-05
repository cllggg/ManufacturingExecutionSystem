<template>
  <el-dialog v-model="visible" title="新建工单" width="640px" :close-on-click-modal="false" destroy-on-close>
    <!-- 操作指引 -->
    <el-alert
      title='创建工单流程：选择产品 → 填写计划数量 → 分配产线 → 设置计划时间 → 提交。工单创建后将进入"草稿"状态，审核下发后开始生产。'
      type="info"
      show-icon
      :closable="false"
      class="guide-banner"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" style="margin-top: 16px;">
      <el-form-item label="产品" prop="productId">
        <el-select v-model="form.productId" filterable remote :remote-method="searchProduct" placeholder="搜索产品" style="width: 100%">
          <el-option v-for="p in products" :key="p.id" :label="`[${p.code}] ${p.name}`" :value="p.id"
            @click="form.productCode = p.code; form.productName = p.name" />
        </el-select>
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="产品编码" prop="productCode">
            <el-input v-model="form.productCode" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="产品名称" prop="productName">
            <el-input v-model="form.productName" disabled />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="计划数量" prop="planQty">
        <el-input-number v-model="form.planQty" :min="1" :precision="0" style="width: 100%" />
      </el-form-item>
      <el-form-item label="超报比例">
        <el-input-number v-model="form.overreportRatio" :min="0" :max="1" :step="0.05" :precision="2" style="width: 100%">
          <template #suffix>%</template>
        </el-input-number>
        <span style="font-size: 12px; color: #999; margin-left: 8px;">默认 0.10 (10%)</span>
      </el-form-item>
      <el-form-item label="批次号">
        <el-input v-model="form.lotNo" placeholder="留空将自动使用 LOT-{工单号}" clearable maxlength="50" />
        <span style="font-size: 12px; color: #999; margin-left: 8px;">批次号用于批次级追溯与召回</span>
      </el-form-item>
      <el-form-item label="产线" prop="lineId">
        <el-select v-model="form.lineId" placeholder="选择产线" style="width: 100%">
          <el-option v-for="l in lines" :key="l.id" :label="l.name" :value="l.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="优先级">
        <el-select v-model="form.priority" style="width: 100%">
          <el-option label="普通" value="normal" />
          <el-option label="高" value="high" />
          <el-option label="紧急" value="urgent" />
          <el-option label="低" value="low" />
        </el-select>
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="计划开始" prop="planStartTime">
            <el-date-picker v-model="form.planStartTime" type="datetime" placeholder="选择开始时间" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="计划结束" prop="planEndTime">
            <el-date-picker v-model="form.planEndTime" type="datetime" placeholder="选择结束时间" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" element-loading-text="正在创建工单..." @click="handleSubmit">创建工单</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { workOrderApi, masterDataApi } from '@/api'
import type { ProductVO, LineVO } from '@/api'

const props = defineProps<{ visible: boolean }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'success'): void }>()

const visible = ref(false)
watch(() => props.visible, v => { visible.value = v; if (v) loadOptions() })
watch(visible, v => emit('update:visible', v))

const formRef = ref<FormInstance>()
const submitting = ref(false)
const products = ref<ProductVO[]>([])
const lines = ref<LineVO[]>([])

const form = reactive({
  productId: 0, productCode: '', productName: '', planQty: 100,
  overreportRatio: undefined as number | undefined,
  lineId: 0, priority: 'normal', planStartTime: '', planEndTime: '', remark: ''
})

const rules: FormRules = {
  productId: [{ required: true, message: '请选择产品', trigger: 'change' }],
  productCode: [{ required: true, message: '请选择产品', trigger: 'blur' }],
  planQty: [{ required: true, message: '请输入计划数量', trigger: 'blur' }],
  lineId: [{ required: true, message: '请选择产线', trigger: 'change' }],
  planStartTime: [{ required: true, message: '请选择计划开始时间', trigger: 'blur' }],
  planEndTime: [{ required: true, message: '请选择计划结束时间', trigger: 'blur' }]
}

const loadOptions = async () => {
  try {
    const [prodRes, lineRes] = await Promise.all([masterDataApi.products({ pageSize: 100 }), masterDataApi.lines()])
    products.value = prodRes.data.data.records
    lines.value = lineRes.data.data
  } catch { /* ignore */ }
}

const searchProduct = async (keyword: string) => {
  const res = await masterDataApi.products({ keyword, pageSize: 20 })
  products.value = res.data.data.records
}

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  if (form.productId === 0 || !form.productCode) {
    ElMessage.warning('请先选择产品')
    return
  }
  submitting.value = true
  try {
    await workOrderApi.create({
      productId: form.productId,
      productCode: form.productCode,
      productName: form.productName,
      planQty: form.planQty,
      overreportRatio: form.overreportRatio,
      lotNo: form.lotNo || undefined,
      lineId: form.lineId,
      priority: form.priority,
      planStartTime: form.planStartTime,
      planEndTime: form.planEndTime,
      remark: form.remark
    })
    ElMessage.success('工单创建成功')
    visible.value = false
    emit('success')
  } finally {
    submitting.value = false
  }
}
</script>