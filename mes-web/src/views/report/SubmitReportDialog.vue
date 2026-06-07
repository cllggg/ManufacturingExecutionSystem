<template>
  <el-dialog v-model="visible" title="提交生产报工" width="720px" :close-on-click-modal="false" destroy-on-close @keyup.enter="handleSubmit">
    <!-- 操作指引 -->
    <el-alert
      title="报工流程：选择生产工单 → 确认操作人员 → 填写合格/不良数量 → 提交。如有不良品，系统将提示登记不良记录。"
      type="info"
      show-icon
      :closable="false"
      class="guide-banner"
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="mt-16">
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

        <!-- V3.6 工艺路线进度条(待选定产品关联路线后显示) -->
        <div v-if="routingProgress.hasRouting" class="routing-progress">
          <div class="rp-header">
            <span class="rp-title">
              <el-icon><Connection /></el-icon>
              工艺路线：{{ routingProgress.routingName }}
            </span>
            <span class="rp-stats">
              已完成 {{ routingProgress.items.filter((x: any) => x.status === 'completed').length }} /
              {{ routingProgress.items.length }} 道
            </span>
          </div>
          <div class="rp-track">
            <div
              v-for="(it, idx) in routingProgress.items"
              :key="it.id"
              class="rp-step"
              :class="['rp-' + it.status, { 'rp-current': it.isCurrent }]"
              :title="`${it.seqNo}. ${it.operationName} (${it.reportedQty}/${selectedWorkOrder.planQty})`"
              @click="form.operationId = it.operationId"
            >
              <div class="rp-seq">{{ it.seqNo }}</div>
              <div class="rp-name">{{ it.operationName || '未配置工序' }}</div>
              <div class="rp-qty">
                <el-icon v-if="it.status === 'completed'"><Check /></el-icon>
                <el-icon v-else-if="it.status === 'in_progress'"><Loading /></el-icon>
                <el-icon v-else><Clock /></el-icon>
                {{ it.reportedQty }}
              </div>
            </div>
          </div>
        </div>
      </el-card>

      <!-- V3.6 当前工序(自动选中,可手动改) -->
      <el-form-item label="当前工序" prop="operationId" v-if="routingProgress.hasRouting" style="margin-top: 12px;">
        <el-select v-model="form.operationId" placeholder="请选择本批次报工所属工序" style="width: 100%" clearable>
          <el-option
            v-for="it in routingProgress.items"
            :key="it.operationId"
            :value="it.operationId"
            :label="`${it.seqNo}. ${it.operationName}${it.isCurrent ? '（当前应进行）' : ''}`"
            :disabled="it.status === 'completed' && !it.isCurrent"
          >
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <span>
                <el-tag
                  :type="it.status === 'completed' ? 'success' : it.status === 'in_progress' ? 'warning' : 'info'"
                  size="small"
                  effect="light"
                  style="margin-right: 6px;"
                >{{ it.seqNo }}</el-tag>
                {{ it.operationName }}
              </span>
              <span style="color: #909399; font-size: 12px;">
                {{ it.reportedQty }} / {{ selectedWorkOrder?.planQty || 0 }}
                <el-icon v-if="it.isCurrent" style="color: #409eff; margin-left: 4px;"><Aim /></el-icon>
              </span>
            </div>
          </el-option>
        </el-select>
        <div style="font-size: 12px; color: #999; margin-top: 4px;">
          系统已自动选中下一道待报工序(蓝色指针)。可手动调整。
        </div>
      </el-form-item>

      <!-- 操作人员 -->
      <el-form-item label="操作人员" prop="employeeId" style="margin-top: 12px;">
        <el-select v-model="form.employeeId" placeholder="选择操作人员" style="width: 100%">
          <el-option v-for="e in employees" :key="e.id" :label="e.name" :value="e.id" />
        </el-select>
      </el-form-item>

      <!-- V3.8 设备(联动产线,可空) -->
      <el-form-item label="使用设备" style="margin-top: 4px;">
        <el-select
          v-model="form.equipmentId"
          placeholder="不填则不关联设备"
          style="width: 100%"
          clearable
          filterable
          @visible-change="onEquipmentDropdownToggle"
        >
          <el-option
            v-for="eq in equipmentOptions"
            :key="eq.id"
            :label="`${eq.code} ${eq.name}${eq.model ? ' / ' + eq.model : ''}`"
            :value="eq.id"
          >
            <div style="display:flex;justify-content:space-between;align-items:center;width:100%">
              <span><el-icon style="vertical-align:middle"><Cpu /></el-icon> {{ eq.code }} {{ eq.name }}</span>
              <span style="font-size:11px;color:#999">{{ eq.model || '' }}</span>
            </div>
          </el-option>
        </el-select>
        <div style="font-size:12px;color:#999;margin-top:4px;">
          关联设备可统计设备维度 OEE / 故障定位 / 节拍分析。不填不影响报工。
        </div>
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

      <!-- 数量填报：良/不良 + 总数三栏平铺，按钮紧凑 -->
      <div class="qty-row">
        <!-- 合格品 -->
        <el-form-item prop="goodQty" class="qty-form-item">
          <div class="qty-cell qty-good">
            <div class="qty-label">
              <el-icon size="14" style="color: #67c23a;"><Check /></el-icon>
              <span>合格品</span>
              <el-tag size="small" type="success" effect="plain">良</el-tag>
            </div>
            <el-input-number
              v-model="form.goodQty"
              :min="0"
              :max="form.reportQty"
              :step="1"
              :controls="false"
              size="large"
              class="qty-input"
              :disabled="!selectedWorkOrder"
              :input-style="{ textAlign: 'center', fontSize: '20px', fontWeight: 600 }"
            />
            <div class="qty-steppers">
              <button type="button" class="qty-step" :disabled="!canAdjustGood(-1)" @click="adjustGood(-1)">−1</button>
              <button type="button" class="qty-step" :disabled="!canAdjustGood(-10)" @click="adjustGood(-10)">−10</button>
              <button type="button" class="qty-step" :disabled="!canAdjustGood(1)" @click="adjustGood(1)">+1</button>
              <button type="button" class="qty-step" :disabled="!canAdjustGood(10)" @click="adjustGood(10)">+10</button>
            </div>
          </div>
        </el-form-item>

        <!-- 报工总数（联动计算） -->
        <el-form-item prop="reportQty" class="qty-form-item">
          <div class="qty-cell qty-total">
            <div class="qty-label">
              <el-icon size="14" style="color: #409eff;"><Document /></el-icon>
              <span>报工总数</span>
              <el-tag size="small" type="primary" effect="plain">合</el-tag>
            </div>
            <el-input-number
              v-model="form.reportQty"
              :min="1"
              :max="overreportLimit"
              :step="1"
              :controls="false"
              size="large"
              class="qty-input"
              :disabled="!selectedWorkOrder"
              :input-style="{ textAlign: 'center', fontSize: '20px', fontWeight: 600 }"
            />
            <div class="qty-hint">
              <span>合格 + 不良</span>
              <strong>{{ form.goodQty + form.defectQty }}</strong>
              <span v-if="form.goodQty + form.defectQty !== form.reportQty" class="qty-hint-warn">= {{ form.goodQty + form.defectQty }}，与总数 {{ form.reportQty }} 不一致</span>
            </div>
          </div>
        </el-form-item>

        <!-- 不良品 -->
        <el-form-item prop="defectQty" class="qty-form-item">
          <div class="qty-cell qty-bad">
            <div class="qty-label">
              <el-icon size="14" style="color: #f56c6c;"><Close /></el-icon>
              <span>不良品</span>
              <el-tag size="small" type="danger" effect="plain">不良</el-tag>
            </div>
            <el-input-number
              v-model="form.defectQty"
              :min="0"
              :max="form.reportQty"
              :step="1"
              :controls="false"
              size="large"
              class="qty-input"
              :disabled="!selectedWorkOrder"
              :input-style="{ textAlign: 'center', fontSize: '20px', fontWeight: 600 }"
            />
            <div class="qty-steppers">
              <button type="button" class="qty-step" :disabled="!canAdjustDefect(-1)" @click="adjustDefect(-1)">−1</button>
              <button type="button" class="qty-step" :disabled="!canAdjustDefect(-10)" @click="adjustDefect(-10)">−10</button>
              <button type="button" class="qty-step" :disabled="!canAdjustDefect(1)" @click="adjustDefect(1)">+1</button>
              <button type="button" class="qty-step" :disabled="!canAdjustDefect(10)" @click="adjustDefect(10)">+10</button>
            </div>
          </div>
        </el-form-item>
      </div>

      <!-- 数量快捷场景：常见报工场景一键填入 -->
      <div class="qty-presets">
        <span class="qty-presets-label">快捷：</span>
        <el-button size="small" plain :disabled="!selectedWorkOrder" @click="setAllGood">全填合格</el-button>
        <el-button size="small" plain :disabled="!selectedWorkOrder" @click="setRemainAsGood">剩余可报全部合格</el-button>
        <el-button size="small" plain type="warning" :disabled="!selectedWorkOrder" @click="setHalfHalf">良 / 不良 各 1</el-button>
        <el-button size="small" plain type="danger" :disabled="!selectedWorkOrder" @click="setAllDefect">全填不良</el-button>
      </div>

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

      <!-- V3.12 序列号贴号(可选) -->
      <el-card v-if="form.goodQty > 0 && selectedWorkOrder" shadow="never" class="sn-notice" size="small">
        <div class="sn-notice-content">
          <div class="sn-text">
            <el-icon size="18" style="color: #409eff;"><Postcard /></el-icon>
            <span>本次 <strong>{{ form.goodQty }}</strong> 件合格品,是否现在贴号?留空则只创建报工,序列号可在「序列号管理」页补录。</span>
          </div>
          <el-button type="primary" size="small" :loading="snSubmitting" @click="openSnDialog">录入序列号</el-button>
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

    <!-- V3.12 序列号录入对话框(在报工提交成功之后会再次提示/自动跳转) -->
    <el-dialog v-model="snDialogVisible" title="本次报工录入序列号" width="540px" append-to-body destroy-on-close>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="每行一个,系统会自动跳过已存在的序列号,只新增不重复的。"
        class="mb-12"
      />
      <el-form label-width="80px">
        <el-form-item label="产品">
          <div class="readonly">{{ selectedWorkOrder?.productName }} ({{ selectedWorkOrder?.productCode }})</div>
        </el-form-item>
        <el-form-item label="工单">
          <div class="readonly">{{ selectedWorkOrder?.workOrderNo }}</div>
        </el-form-item>
        <el-form-item label="批次">
          <div class="readonly">{{ selectedWorkOrder?.lotNo || '—' }}</div>
        </el-form-item>
        <el-form-item label="序列号">
          <el-input v-model="snText" type="textarea" :rows="6"
            :placeholder="`每行一个,共 ${form.goodQty} 件`" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="snDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="snSubmitting" @click="submitSn">提交</el-button>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Check, Close, WarningFilled, Connection, Loading, Clock, Aim, Postcard, Cpu, Document } from '@element-plus/icons-vue'
import { reportApi, workOrderApi, masterDataApi, serialNumberApi } from '@/api'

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
// V3.8 设备(联动产线,按需懒加载)
const equipmentOptions = ref<any[]>([])
const selectedWorkOrder = ref<any>(null)

const form = reactive({
  workOrderId: undefined as number | undefined,
  employeeId: undefined as number | undefined,
  lineId: undefined as number | undefined,
  operationId: undefined as number | undefined,
  equipmentId: undefined as number | undefined,  // V3.8
  reportQty: 1,
  goodQty: 1,
  defectQty: 0,
  remark: ''
})

// V3.6 工艺路线进度
const routingProgress = ref<{
  hasRouting: boolean
  routingName?: string
  routingCode?: string
  currentSeqNo?: number | null
  items: any[]
}>({ hasRouting: false, items: [] })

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
  form.operationId = undefined
  form.equipmentId = undefined  // V3.8
  form.reportQty = 1
  form.goodQty = 1
  form.defectQty = 0
  form.remark = ''
  selectedWorkOrder.value = null
  routingProgress.value = { hasRouting: false, items: [] }
  equipmentOptions.value = []  // V3.8 重置时清空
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

const handleWorkOrderChange = async (val: number) => {
  selectedWorkOrder.value = workOrders.value.find(wo => wo.id === val) || null
  if (selectedWorkOrder.value) {
    form.lineId = selectedWorkOrder.value.lineId
    // 重置数量
    form.reportQty = 1
    form.goodQty = 1
    form.defectQty = 0
    // V3.6 加载工艺路线进度
    await loadRoutingProgress(val)
    // V3.8 按产线预加载设备(用户可下拉)
    await loadEquipmentByLine(form.lineId)
  } else {
    routingProgress.value = { hasRouting: false, items: [] }
    form.operationId = undefined
    form.equipmentId = undefined
    equipmentOptions.value = []
  }
}

/**
 * V3.8 - 按产线懒加载设备列表
 * 优先取 form.lineId(已绑定产线),为空则取全部
 */
const loadEquipmentByLine = async (lineId?: number) => {
  try {
    const res = await masterDataApi.equipmentByLine(lineId)
    equipmentOptions.value = res.data.data || []
  } catch {
    equipmentOptions.value = []
  }
}

/**
 * V3.8 - 设备下拉打开时(可见性变化)按需加载
 * 兜底:若工单切换过但未预加载,这里再补一次
 */
const onEquipmentDropdownToggle = (visible: boolean) => {
  if (visible && equipmentOptions.value.length === 0 && form.lineId) {
    loadEquipmentByLine(form.lineId)
  }
}

// V3.6 加载工单关联的工艺路线进度,自动选中下一道待报工序
const loadRoutingProgress = async (workOrderId: number) => {
  try {
    const res = await workOrderApi.getRoutingProgress(workOrderId)
    const data = res.data.data
    if (data && data.hasRouting) {
      routingProgress.value = data
      // 自动选中当前应进行的工序
      const cur = (data.items || []).find((x: any) => x.isCurrent)
      if (cur) {
        form.operationId = cur.operationId
      } else {
        form.operationId = undefined
      }
    } else {
      routingProgress.value = { hasRouting: false, items: [] }
      form.operationId = undefined
    }
  } catch {
    routingProgress.value = { hasRouting: false, items: [] }
    form.operationId = undefined
  }
}

// 自动联动：良品 + 不良 = 报工总数
watch([() => form.goodQty, () => form.defectQty], ([g, d]) => {
  if (g + d > 0 && !showQtyWarning.value) {
    form.reportQty = g + d
  }
})

// 报工总数 / 合格 / 不良 — 紧凑调整辅助函数
// 上限考虑：总数不能超过 overreportLimit, 合格与不良各自不能超过总数
const canAdjustGood = (delta: number) => {
  if (!selectedWorkOrder.value) return false
  const next = (form.goodQty || 0) + delta
  if (next < 0) return false
  if (next > (form.reportQty || 0)) return false
  return true
}
const canAdjustDefect = (delta: number) => {
  if (!selectedWorkOrder.value) return false
  const next = (form.defectQty || 0) + delta
  if (next < 0) return false
  if (next > (form.reportQty || 0)) return false
  return true
}
const adjustGood = (delta: number) => {
  if (!canAdjustGood(delta)) return
  form.goodQty = (form.goodQty || 0) + delta
  // 报工总数由 watch 自动同步
}
const adjustDefect = (delta: number) => {
  if (!canAdjustDefect(delta)) return
  form.defectQty = (form.defectQty || 0) + delta
  // 报工总数由 watch 自动同步
}

// 快捷场景
const setAllGood = () => {
  if (!selectedWorkOrder.value) return
  // 全填合格：把当前总数置为合格(不去改坏已有不良品,而是直接良 = 报工总数 - 不良)
  const total = Math.max(1, form.reportQty || 1)
  form.goodQty = total
  form.defectQty = 0
  form.reportQty = total
}
const setRemainAsGood = () => {
  if (!selectedWorkOrder.value) return
  const target = Math.max(1, remainingQty.value)
  form.goodQty = target
  form.defectQty = 0
  form.reportQty = target
}
const setHalfHalf = () => {
  if (!selectedWorkOrder.value) return
  form.goodQty = 1
  form.defectQty = 1
  form.reportQty = 2
}
const setAllDefect = () => {
  if (!selectedWorkOrder.value) return
  // 全填不良：把当前总数置为不良
  const total = Math.max(1, form.reportQty || 1)
  form.goodQty = 0
  form.defectQty = total
  form.reportQty = total
}

// V3.12 - 序列号贴号(报工可选步骤)
const snDialogVisible = ref(false)
const snSubmitting = ref(false)
const snText = ref('')
const lastReportId = ref<number | null>(null)
const lastReportBatch = ref<any | null>(null)

const openSnDialog = () => {
  if (!selectedWorkOrder.value) { ElMessage.warning('请先选择工单'); return }
  snText.value = ''
  snDialogVisible.value = true
}

const submitSn = async () => {
  if (!selectedWorkOrder.value) { ElMessage.warning('请先选择工单'); return }
  const serialNos = snText.value.split(/\r?\n/).map(s => s.trim()).filter(Boolean)
  if (serialNos.length === 0) { ElMessage.warning('请至少录入一个序列号'); return }
  snSubmitting.value = true
  try {
    const r = await serialNumberApi.batchCreate({
      productId: selectedWorkOrder.value.productId,
      workOrderId: selectedWorkOrder.value.id,
      reportId: lastReportId.value || undefined,
      lotNo: selectedWorkOrder.value.lotNo,
      lineId: selectedWorkOrder.value.lineId,
      qualityStatus: 'good',
      serialNos
    })
    ElMessage.success(`已新增 ${r.data.data.inserted} / ${r.data.data.total} 条序列号`)
    snDialogVisible.value = false
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '提交序列号失败')
  } finally {
    snSubmitting.value = false
  }
}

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
    const res = await reportApi.submit({
      workOrderId: form.workOrderId!,
      employeeId: form.employeeId,
      lineId: form.lineId || 1,
      operationId: form.operationId,
      equipmentId: form.equipmentId,  // V3.8
      reportQty: form.reportQty,
      goodQty: form.goodQty,
      defectQty: form.defectQty,
      remark: form.remark,
      idempotencyKey
    })
    // V3.10 - 自动建不良兜底告警
    const warn = res.data?.data?.autoDefectWarning
    if (warn) {
      ElMessageBox.alert(warn, '报工已提交,但请补录不良', { type: 'warning' }).catch(() => {})
    } else {
      ElMessage.success('报工提交成功！')
    }
    // V3.12 - 记录报工 id,用于序列号反查
    const rid = res.data?.data?.id
    if (typeof rid === 'number') {
      lastReportId.value = rid
      lastReportBatch.value = res.data.data
    } else {
      lastReportId.value = null
    }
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

    // V3.12 - 报工良品 > 0 时,询问是否现在贴号
    if (form.goodQty > 0 && form.workOrderId && lastReportId.value) {
      setTimeout(() => {
        ElMessageBox.confirm(
          `本次报工 ${form.goodQty} 件合格品已记录,现在录入序列号吗?`,
          '是否贴号',
          {
            confirmButtonText: '现在录入',
            cancelButtonText: '稍后到「序列号管理」补录',
            type: 'info',
            showClose: false
          }
        ).then(() => {
          openSnDialog()
        }).catch(() => { /* user skipped */ })
      }, 800)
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
.mb-12 { margin-bottom: 12px; }
.readonly { padding: 4px 0; color: #606266; font-size: 13px; }
.sn-notice { margin-bottom: 12px; background: #ecf5ff; }
.sn-notice-content { display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.sn-text { display: flex; align-items: center; gap: 8px; flex: 1; }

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

/* V3.6 工艺路线进度可视化 */
.routing-progress {
  margin-top: 12px;
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 6px;
}
.rp-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 13px;
}
.rp-title {
  font-weight: 600;
  color: #303133;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.rp-stats {
  color: #67c23a;
  font-size: 12px;
}
.rp-track {
  display: flex;
  gap: 6px;
  overflow-x: auto;
  padding: 4px 0;
}
.rp-step {
  flex: 0 0 auto;
  min-width: 96px;
  padding: 8px 10px;
  border: 1.5px solid #dcdfe6;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;
}
.rp-step:hover {
  border-color: #409eff;
  transform: translateY(-1px);
  box-shadow: 0 2px 6px rgba(64, 158, 255, 0.2);
}
.rp-pending {
  background: #fafafa;
  color: #909399;
}
.rp-in_progress {
  border-color: #e6a23c;
  background: #fdf6ec;
  color: #b88230;
}
.rp-completed {
  border-color: #67c23a;
  background: #f0f9eb;
  color: #67c23a;
}
.rp-current::before {
  content: '';
  position: absolute;
  top: -6px;
  left: 50%;
  transform: translateX(-50%);
  width: 0;
  height: 0;
  border-left: 6px solid transparent;
  border-right: 6px solid transparent;
  border-top: 6px solid #409eff;
}
.rp-current {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}
.rp-seq {
  font-size: 11px;
  font-weight: 600;
  color: #909399;
}
.rp-name {
  font-size: 13px;
  font-weight: 600;
  margin: 2px 0 4px;
  white-space: nowrap;
}
.rp-qty {
  font-size: 11px;
  display: flex;
  align-items: center;
  gap: 2px;
}

/* V3.13 - 数量填报区紧凑布局 */
.qty-row {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 12px;
  margin-bottom: 12px;
}
/* el-form-item 在 qty-row 内：去掉外距、占满格子、错误信息限定在卡片下 */
.qty-row :deep(.qty-form-item) {
  margin-bottom: 0;
  display: flex;
  flex-direction: column;
}
.qty-row :deep(.qty-form-item .el-form-item__content) {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.qty-row :deep(.qty-form-item .el-form-item__error) {
  padding-top: 4px;
  font-size: 12px;
}
.qty-cell {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 12px 12px 10px;
  background: #fafbfc;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
  flex: 1;
}
.qty-cell.qty-good   { border-top: 3px solid #67c23a; }
.qty-cell.qty-bad    { border-top: 3px solid #f56c6c; }
.qty-cell.qty-total  { border-top: 3px solid #409eff; }
.qty-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
}
.qty-input {
  width: 100%;
}
.qty-input :deep(.el-input__inner) {
  font-size: 20px;
  font-weight: 600;
  text-align: center;
  height: 40px;
  line-height: 40px;
}
.qty-steppers {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 4px;
}
.qty-step {
  appearance: none;
  -webkit-appearance: none;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  padding: 0;
  height: 26px;
  font-size: 12px;
  color: #606266;
  cursor: pointer;
  transition: all 0.15s;
  line-height: 1;
  font-family: inherit;
}
.qty-step:hover:not(:disabled) {
  border-color: #409eff;
  color: #409eff;
  background: #ecf5ff;
}
.qty-step:active:not(:disabled) {
  background: #409eff;
  color: #fff;
  border-color: #409eff;
}
.qty-step:disabled {
  background: #f5f7fa;
  color: #c0c4cc;
  cursor: not-allowed;
  border-color: #ebeef5;
}
.qty-hint {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
  min-height: 18px;
}
.qty-hint strong {
  color: #303133;
  font-weight: 600;
}
.qty-hint .qty-hint-warn {
  color: #e6a23c;
  margin-left: 4px;
}
.qty-presets {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
}
.qty-presets-label {
  font-size: 12px;
  color: #909399;
}
</style>