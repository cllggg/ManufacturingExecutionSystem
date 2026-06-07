<template>
  <el-dialog v-model="visible" title="新建工单" width="640px" :close-on-click-modal="false" destroy-on-close @keyup.enter="handleSubmit">
    <!-- 操作指引 -->
    <el-alert
      title='创建工单流程：选择产品 → 填写计划数量 → 分配产线 → 设置计划时间 → 提交。工单创建后将进入"草稿"状态，审核下发后开始生产。'
      type="info"
      show-icon
      :closable="false"
      class="guide-banner"
    />

    <!-- V3.5 缺数据引导 -->
    <el-alert
      v-if="products.length === 0 || lines.length === 0"
      :title="dataGuide.title"
      :type="dataGuide.type"
      show-icon
      :closable="false"
      class="data-guide-alert"
    >
      <template #default>
        <div>
          <p style="margin: 4px 0 8px 0;">{{ dataGuide.desc }}</p>
          <el-button v-if="products.length === 0" type="primary" size="small" @click="goMasterData">
            <el-icon><Setting /></el-icon>前往基础资料管理
          </el-button>
          <el-button v-else-if="lines.length === 0" type="primary" size="small" @click="goMasterData">
            <el-icon><Setting /></el-icon>前往基础资料管理
          </el-button>
        </div>
      </template>
    </el-alert>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="mt-16">
      <el-form-item label="产品" prop="productId">
        <el-select v-model="form.productId" filterable remote :remote-method="searchProduct"
          :no-data-text="products.length === 0 ? '暂无产品,请前往基础资料添加' : '无匹配产品'" placeholder="搜索产品" style="width: 100%">
          <el-option v-for="p in products" :key="p.id" :label="`[${p.code}] ${p.name}`" :value="p.id"
            @click="form.productCode = p.code; form.productName = p.name; autoFillRouting(p)" />
        </el-select>
        <div v-if="routingHint" class="routing-hint">
          <el-icon><Connection /></el-icon> 已关联工艺路线「{{ routingHint }}」,共 {{ routingStepCount }} 道工序
        </div>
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
        <el-select v-model="form.lineId" placeholder="选择产线" style="width: 100%"
          :no-data-text="lines.length === 0 ? '暂无产线,请前往基础资料添加' : '无匹配产线'">
          <el-option v-for="l in lines" :key="l.id" :label="`${l.code} - ${l.name}`" :value="l.id" />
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
import { ref, reactive, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { workOrderApi, masterDataApi } from '@/api'
import type { ProductVO, LineVO } from '@/api'
import { Setting, Connection } from '@element-plus/icons-vue'

const props = defineProps<{ visible: boolean }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'success'): void }>()
const router = useRouter()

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

// V3.5 缺数据引导
const dataGuide = computed(() => {
  if (products.length === 0 && lines.length === 0) {
    return {
      type: 'error' as const,
      title: '缺少基础数据：产品和产线均未配置',
      desc: '工单创建需要先在「基础资料」中维护产品和产线。点击下方按钮前往配置,完成后可手动刷新本对话框。'
    }
  }
  if (products.length === 0) {
    return {
      type: 'warning' as const,
      title: '暂无可用产品',
      desc: '请先在「基础资料」中添加产品,每个产品需维护编码、名称、规格、单位,并建议挂接工艺路线。'
    }
  }
  if (lines.length === 0) {
    return {
      type: 'warning' as const,
      title: '暂无可用产线',
      desc: '请先在「基础资料」中添加产线(总装/机加/包装 等),工单创建时需分配产线用于产能匹配与排产。'
    }
  }
  return { type: 'success' as const, title: '', desc: '' }
})

const goMasterData = () => {
  visible.value = false
  router.push({ name: 'MasterData' })
}

// V3.5 工艺路线自动带入
const routingHint = ref('')
const routingStepCount = ref(0)
const autoFillRouting = async (p: ProductVO) => {
  routingHint.value = ''
  routingStepCount.value = 0
  // V3.10 - 优先用产品自带的 routingId;若为空则按 productId 反查路线
  let routingId = (p as any).routingId as number | undefined
  if (!routingId) {
    try {
      const rRes = await masterDataApi.routings({ pageSize: 200 })
      const match = (rRes.data.data.records || []).find((r: any) => r.productId === p.id && r.status === 'active')
      routingId = match?.id
    } catch { /* ignore */ }
  }
  if (!routingId) {
    routingHint.value = '该产品尚未配置工艺路线,可在「基础资料 → 工艺路线」中补录'
    return
  }
  try {
    const res = await masterDataApi.listRoutingItems(routingId)
    const items = res.data.data || []
    if (items.length) {
      routingHint.value = (p as any).routingName || '已自动匹配标准工艺'
      routingStepCount.value = items.length
    }
  } catch { /* ignore */ }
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

<style scoped>
.data-guide-alert { margin-bottom: 12px; }
.data-guide-alert :deep(.el-alert__content) { padding: 4px 0; }
.routing-hint {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  padding: 4px 10px;
  background: #f0f9eb;
  color: #67c23a;
  border-radius: 4px;
  font-size: 12px;
}
</style>