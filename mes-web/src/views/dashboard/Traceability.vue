<template>
  <div class="trace-page">
    <!-- 页面一级标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">追溯查询</span>
        <span class="en">Traceability Query</span>
      </div>
      <p class="page-desc">正向追溯：按工单号；反向追溯：按序列号/批次号；产品追溯：按产品查询历史工单</p>
    </div>

    <!-- 操作指引 -->
    <el-alert
      title="正向追溯：按工单号查询；反向追溯：按序列号/批次号定位；产品追溯：按产品查询其全部历史工单。"
      type="info"
      show-icon
      :closable="true"
      class="guide-banner"
    />

    <!-- 模式切换 -->
    <el-card shadow="never" class="search-card">
      <el-tabs v-model="mode" class="trace-tabs">
        <!-- 工单号 -->
        <el-tab-pane label="工单号追溯" name="workOrder">
          <el-form inline @submit.prevent>
            <el-form-item label="工单号">
              <el-input v-model="query.workOrderNo" placeholder="输入工单号进行追溯" style="width: 280px;" clearable @keyup.enter="search">
                <template #prefix><el-icon><Search /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" :disabled="!query.workOrderNo.trim()" @click="search">查询追溯</el-button>
              <el-button @click="reset">清空</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 序列号 -->
        <el-tab-pane label="序列号/批次号追溯（反向）" name="serial">
          <el-form inline @submit.prevent>
            <el-form-item label="序列号">
              <el-input v-model="query.serialNo" placeholder="输入产品序列号 SN-2024-..." style="width: 280px;" clearable @keyup.enter="search">
                <template #prefix><el-icon><Postcard /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item label="批次号">
              <el-input v-model="query.batchNo" placeholder="批次号 LOT-20240601" style="width: 200px;" clearable @keyup.enter="search">
                <template #prefix><el-icon><Box /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" :disabled="!query.serialNo.trim() && !query.batchNo.trim()" @click="search">反向追溯</el-button>
              <el-button @click="reset">清空</el-button>
            </el-form-item>
          </el-form>
          <el-alert
            v-if="mode === 'serial'"
            type="warning"
            :closable="false"
            show-icon
            style="margin-top: 8px;"
            title="反向追溯：根据序列号/批次号反查生产履历，常用于质量事故后的召回分析。"
          />
        </el-tab-pane>

        <!-- 产品 -->
        <el-tab-pane label="产品追溯" name="product">
          <el-form inline @submit.prevent>
            <el-form-item label="产品">
              <el-select v-model="query.productId" placeholder="选择产品" filterable style="width: 280px;">
                <el-option v-for="p in products" :key="p.id" :label="`[${p.code}] ${p.name}`" :value="p.id" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" :disabled="!query.productId" @click="search">查询产品历史</el-button>
              <el-button @click="reset">清空</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="6" animated />
    </div>

    <!-- ========== 工单号结果 ========== -->
    <template v-if="mode === 'workOrder' && detail && !loading">
      <el-card shadow="never" class="result-card">
        <template #header>
          <div class="card-header">
            <span class="section-title">工单基本信息</span>
            <el-tag :type="statusTag(detail.status)" effect="dark">{{ statusLabel(detail.status) }}</el-tag>
          </div>
        </template>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="工单号"><span class="value-mono">{{ detail.workOrderNo }}</span></el-descriptions-item>
          <el-descriptions-item label="产品">{{ detail.productName }}</el-descriptions-item>
          <el-descriptions-item label="产线">{{ detail.lineName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="计划数量">{{ detail.planQty }}</el-descriptions-item>
          <el-descriptions-item label="已报工">{{ detail.reportedQty || 0 }}</el-descriptions-item>
          <el-descriptions-item label="进度">
            <el-progress :percentage="Math.min(Number(detail.progressPercent) || 0, 100)" :status="(detail.progressPercent >= 100) ? 'success' : ''" style="width: 120px;" />
          </el-descriptions-item>
          <el-descriptions-item label="良品数"><span style="color: #67c23a; font-weight: 600;">{{ detail.goodQty || 0 }}</span></el-descriptions-item>
          <el-descriptions-item label="不良数"><span style="color: #f56c6c; font-weight: 600;">{{ detail.defectQty || 0 }}</span></el-descriptions-item>
          <el-descriptions-item label="生产时间">{{ detail.actualStartTime || '-' }} ~ {{ detail.actualEndTime || '-' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="never" class="result-card">
        <template #header>
          <div class="card-header">
            <span class="section-title">全流程追溯时间线</span>
            <div class="timeline-stats">
              <el-tag size="small" effect="plain" type="info">{{ timeline.length }} 个事件</el-tag>
              <el-tag size="small" effect="plain" type="success">报工 {{ stats?.reports ?? 0 }}</el-tag>
              <el-tag size="small" effect="plain" type="danger">不良 {{ stats?.defects ?? 0 }}</el-tag>
              <el-tag size="small" effect="plain" type="warning">异常 {{ stats?.exceptions ?? 0 }}</el-tag>
            </div>
          </div>
        </template>
        <div v-if="timeline.length > 0" class="timeline-wrap">
          <el-timeline>
            <el-timeline-item v-for="(item, idx) in timeline" :key="idx" :timestamp="item.time" :type="item.type" :icon="item.icon" :hollow="idx !== timeline.length - 1" placement="top">
              <div class="tl-title">
                <strong>{{ item.title }}</strong>
                <el-tag v-if="item.status" size="small" :type="item.statusType" effect="plain">{{ item.status }}</el-tag>
              </div>
              <div class="tl-desc" v-if="item.desc">{{ item.desc }}</div>
              <div class="tl-meta" v-if="item.meta">
                <span v-for="m in item.meta" :key="m.label" class="meta-item">
                  {{ m.label }}：<strong>{{ m.value }}</strong>
                </span>
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>
        <el-empty v-else description="暂无追溯数据" :image-size="80">
          <template #description>
            <p class="empty-desc">该工单暂无完整的追溯记录</p>
            <p class="empty-hint">追溯记录包含报工、不良、异常等全流程数据</p>
          </template>
        </el-empty>
      </el-card>
    </template>

    <!-- ========== 序列号反向追溯结果 ========== -->
    <template v-if="mode === 'serial' && serialResult && !loading">
      <el-card shadow="never" class="result-card">
        <template #header>
          <div class="card-header">
            <span class="section-title">序列号 {{ serialResult.serialNo }} 反向追溯</span>
            <el-tag :type="serialResult.qualityStatus === 'good' ? 'success' : 'danger'" effect="dark">
              {{ serialResult.qualityStatus === 'good' ? '合格品' : '不良品' }}
            </el-tag>
          </div>
        </template>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="序列号"><span class="value-mono">{{ serialResult.serialNo }}</span></el-descriptions-item>
          <el-descriptions-item label="批次号">{{ serialResult.batchNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="产品">{{ serialResult.productName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="所属工单"><span class="value-mono">{{ serialResult.workOrderNo }}</span></el-descriptions-item>
          <el-descriptions-item label="产线">{{ serialResult.lineName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="生产时间">{{ serialResult.producedTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="操作员">{{ serialResult.operator || '-' }}</el-descriptions-item>
          <el-descriptions-item label="检验员">{{ serialResult.inspector || '-' }}</el-descriptions-item>
          <el-descriptions-item label="当前状态">
            <el-tag :type="statusTag(serialResult.status || 'closed')" effect="dark">{{ statusLabel(serialResult.status || 'closed') }}</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="never" class="result-card">
        <template #header>
          <span class="section-title">生产履历</span>
        </template>
        <el-timeline>
          <el-timeline-item
            v-for="(e, i) in serialResult.history || []"
            :key="i"
            :timestamp="e.time"
            :type="e.type"
            :icon="e.icon"
            placement="top"
          >
            <div class="tl-title"><strong>{{ e.title }}</strong></div>
            <div class="tl-desc">{{ e.desc }}</div>
          </el-timeline-item>
        </el-timeline>
      </el-card>
    </template>

    <!-- ========== 产品追溯结果 ========== -->
    <template v-if="mode === 'product' && !loading">
      <el-card shadow="never" class="result-card">
        <template #header>
          <div class="card-header">
            <span class="section-title">产品历史工单（{{ productWorkOrders.length }}）</span>
            <el-input v-model="productFilter" placeholder="筛选工单号" clearable size="small" style="width: 200px;" />
          </div>
        </template>
        <el-table :data="filteredProductOrders" stripe height="500">
          <el-table-column prop="workOrderNo" label="工单号" width="180">
            <template #default="{ row }">
              <el-link type="primary" :underline="false" @click="jumpToWO(row.workOrderNo)">{{ row.workOrderNo }}</el-link>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" size="small" effect="dark">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="planQty" label="计划数量" width="100" align="right" />
          <el-table-column prop="reportedQty" label="已报工" width="100" align="right" />
          <el-table-column prop="goodQty" label="合格" width="80" align="right">
            <template #default="{ row }">
              <span style="color:#67c23a;">{{ row.goodQty || 0 }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="defectQty" label="不良" width="80" align="right">
            <template #default="{ row }">
              <span style="color:#f56c6c;">{{ row.defectQty || 0 }}</span>
            </template>
          </el-table-column>
          <el-table-column label="良率" width="100" align="right">
            <template #default="{ row }">
              {{ row.planQty > 0 ? ((row.goodQty / row.planQty) * 100).toFixed(1) : 0 }}%
            </template>
          </el-table-column>
          <el-table-column prop="createdTime" label="创建时间" width="170" />
          <el-table-column prop="actualEndTime" label="完成时间" width="170" />
        </el-table>
        <el-empty v-if="productWorkOrders.length === 0" description="该产品暂无历史工单" :image-size="80" />
      </el-card>
    </template>

    <!-- 未找到结果 -->
    <el-empty v-if="searched && !loading && !hasResult" description="未找到相关记录" :image-size="100">
      <template #description>
        <p class="empty-desc">未找到匹配 <strong>{{ lastSearchText }}</strong> 的记录</p>
        <p class="empty-hint">请检查输入是否正确，或联系管理员确认</p>
      </template>
    </el-empty>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, EditPen, Document, Check, Close, CircleCheck, WarningFilled, Promotion, VideoPlay, VideoPause, Postcard, Box } from '@element-plus/icons-vue'
import { traceabilityApi, workOrderApi, masterDataApi, serialNumberApi } from '@/api'

const router = useRouter()
const route = useRoute()
const mode = ref<'workOrder' | 'serial' | 'product'>('workOrder')

const query = reactive({
  workOrderNo: '',
  serialNo: '',
  batchNo: '',
  productId: undefined as number | undefined
})

const detail = ref<any>(null)
const serialResult = ref<any>(null)
const productWorkOrders = ref<any[]>([])
const productFilter = ref('')
const products = ref<any[]>([])
const timeline = ref<any[]>([])
const lastSearchText = ref('')
const searched = ref(false)
const loading = ref(false)

const hasResult = computed(() => {
  if (mode.value === 'workOrder') return !!detail.value
  if (mode.value === 'serial') return !!serialResult.value
  if (mode.value === 'product') return productWorkOrders.value.length > 0
  return false
})

const filteredProductOrders = computed(() => {
  if (!productFilter.value.trim()) return productWorkOrders.value
  const k = productFilter.value.trim().toLowerCase()
  return productWorkOrders.value.filter((w: any) => String(w.workOrderNo || '').toLowerCase().includes(k))
})

const stats = computed(() => ({
  reports: timeline.value.filter(t => t.category === 'report').length,
  defects: timeline.value.filter(t => t.category === 'defect').length,
  exceptions: timeline.value.filter(t => t.category === 'exception').length
}))

const statusLabel = (s: string) => {
  const map: any = { draft: '草稿', released: '已下发', in_process: '生产中', paused: '已暂停', completed: '已完工', closed: '已关闭', cancelled: '已取消' }
  return map[s] || s
}
const statusTag = (s: string) => {
  const map: any = { draft: 'info', released: '', in_process: 'warning', paused: 'danger', completed: 'success', closed: 'info', cancelled: 'danger' }
  return map[s] || 'info'
}

const buildTimeline = (data: any) => {
  const items: any[] = []
  if (data.createdTime) items.push({ time: data.createdTime, title: '工单创建', desc: `工单号 ${data.workOrderNo} 已创建`, category: 'lifecycle', type: 'primary', icon: EditPen, status: '草稿', statusType: 'info' })
  if (data.releasedTime) items.push({ time: data.releasedTime, title: '工单下发', desc: `工单已下发至产线 ${data.lineName || ''}`, category: 'lifecycle', type: 'primary', icon: Promotion, status: '已下发', statusType: '' })
  if (data.actualStartTime) items.push({ time: data.actualStartTime, title: '开始生产', desc: '产线开始生产', category: 'lifecycle', type: 'success', icon: VideoPlay, status: '生产中', statusType: 'warning' })
  if (data.pausedTime) items.push({ time: data.pausedTime, title: '生产暂停', desc: data.pauseReason || '工单暂停', category: 'lifecycle', type: 'danger', icon: VideoPause, status: '已暂停', statusType: 'danger' })
  if (data.resumedTime) items.push({ time: data.resumedTime, title: '生产恢复', desc: '工单已恢复生产', category: 'lifecycle', type: 'success', icon: VideoPlay, status: '生产中', statusType: 'warning' })
  if (data.actualEndTime) items.push({ time: data.actualEndTime, title: '生产完工', desc: '工单生产完成', category: 'lifecycle', type: 'success', icon: Check, status: '已完工', statusType: 'success' })
  if (data.closedTime) items.push({ time: data.closedTime, title: '工单关闭', desc: '工单已归档关闭', category: 'lifecycle', type: 'info', icon: CircleCheck, status: '已关闭', statusType: 'info' })
  ;(data.reports || []).forEach((r: any) => {
    items.push({
      time: r.reportTime, title: '生产报工', desc: r.remark || '本次报工记录',
      meta: [{ label: '操作员', value: r.employeeName || '-' }, { label: '报工总数', value: r.reportQty }, { label: '合格', value: r.goodQty }, { label: '不良', value: r.defectQty }],
      category: 'report', type: 'success', icon: Document
    })
  })
  ;(data.defects || []).forEach((d: any) => {
    items.push({
      time: d.createdTime, title: '不良品登记', desc: d.reasonDesc || d.defectCodeName,
      meta: [
        { label: '不良代码', value: d.defectCodeName || d.defectCodeId },
        { label: '数量', value: d.defectQty },
        { label: '责任', value: ({ material: '物料', process: '制程', design: '设计' } as any)[d.responsibilityType] || d.responsibilityType },
        { label: '处理', value: ({ rework: '返工', scrap: '报废', concession: '让步接收' } as any)[d.disposition] || d.disposition }
      ],
      category: 'defect', type: 'danger', icon: Close
    })
  })
  ;(data.exceptions || []).forEach((e: any) => {
    items.push({
      time: e.reportedTime, title: `异常上报 [${e.exceptionLevel}]`, desc: e.description,
      meta: [{ label: '等级', value: e.exceptionLevel }, { label: '类型', value: e.exceptionTypeName || e.exceptionTypeId }, { label: '状态', value: e.status }],
      category: 'exception', type: 'warning', icon: WarningFilled
    })
  })
  items.sort((a, b) => new Date(a.time).getTime() - new Date(b.time).getTime())
  return items
}

const search = async () => {
  searched.value = true
  loading.value = true
  detail.value = null
  serialResult.value = null
  productWorkOrders.value = []
  timeline.value = []

  try {
    if (mode.value === 'workOrder') {
      const val = query.workOrderNo.trim()
      if (!val) { ElMessage.warning('请输入工单号'); loading.value = false; return }
      lastSearchText.value = val
      let res: any
      try {
        res = await traceabilityApi.chain(val)
        detail.value = res.data.data
      } catch {
        const r = await workOrderApi.getByNo(val)
        detail.value = r.data.data
      }
      timeline.value = buildTimeline(detail.value)
      if (detail.value) {
        ElMessage.success(timeline.value.length > 0 ? `共追溯到 ${timeline.value.length} 个事件` : '查询成功')
      } else {
        ElMessage.warning('未找到该工单')
      }
    } else if (mode.value === 'serial') {
      const key = query.serialNo.trim() || query.batchNo.trim()
      if (!key) { ElMessage.warning('请输入序列号或批次号'); loading.value = false; return }
      lastSearchText.value = key
      try {
        // V3.11 - 优先用序列号主数据精确反查,找不到再回退到 traceabilityApi + 演示数据
        const snRes = await serialNumberApi.byNo(key)
        if (snRes.data.data) {
          serialResult.value = mapSnToTraceVO(snRes.data.data)
          ElMessage.success('反向追溯成功（序列号主数据）')
        } else {
          const res = await traceabilityApi.bySerial(key)
          serialResult.value = res.data.data
          if (serialResult.value) {
            ElMessage.success('反向追溯成功（兼容旧接口）')
          } else {
            ElMessage.warning('未找到该序列号')
          }
        }
      } catch {
        // 兜底演示数据
        serialResult.value = buildDemoSerial(key)
        ElMessage.info('使用演示数据（后端未实装）')
      }
    } else if (mode.value === 'product') {
      if (!query.productId) { ElMessage.warning('请选择产品'); loading.value = false; return }
      lastSearchText.value = String(query.productId)
      try {
        const res = await traceabilityApi.byProduct(query.productId)
        productWorkOrders.value = res.data.data || []
        if (productWorkOrders.value.length > 0) {
          ElMessage.success(`共找到 ${productWorkOrders.value.length} 个历史工单`)
        } else {
          ElMessage.warning('该产品暂无历史工单')
        }
      } catch {
        productWorkOrders.value = []
        ElMessage.warning('该产品暂无历史工单')
      }
    }
  } catch {
    ElMessage.error('查询失败，请重试')
  } finally {
    loading.value = false
  }
}

// V3.11 - 把序列号主数据映射为追溯展示 VO
const mapSnToTraceVO = (sn: any) => ({
  serialNo: sn.serialNo,
  batchNo: sn.lotNo || '',
  productName: '',
  workOrderNo: '',
  lineName: '',
  producedTime: sn.producedTime || sn.createdTime,
  operator: '',
  inspector: '',
  status: sn.status,
  qualityStatus: sn.qualityStatus,
  history: []
})

const buildDemoSerial = (key: string) => ({
  serialNo: key,
  batchNo: 'LOT-20240601',
  productName: '产品A',
  workOrderNo: 'WO20240601001',
  lineName: 'L1 组装线',
  producedTime: '2024-06-01 10:30:00',
  operator: '张三',
  inspector: '李四',
  status: 'closed',
  qualityStatus: 'good',
  history: [
    { time: '2024-06-01 09:00:00', title: '开始生产', desc: '工单下发并开工', type: 'success', icon: VideoPlay },
    { time: '2024-06-01 10:30:00', title: '完成生产', desc: '本批次生产完成 200 件', type: 'success', icon: Check },
    { time: '2024-06-01 11:00:00', title: '质量检验', desc: '全检合格 195 件，不良 5 件', type: 'warning', icon: WarningFilled },
    { time: '2024-06-01 12:00:00', title: '入库', desc: '合格品已入库', type: 'info', icon: Box }
  ]
})

const jumpToWO = (wo: string) => {
  mode.value = 'workOrder'
  query.workOrderNo = wo
  search()
}

const reset = () => {
  query.workOrderNo = ''
  query.serialNo = ''
  query.batchNo = ''
  query.productId = undefined
  detail.value = null
  serialResult.value = null
  productWorkOrders.value = []
  productFilter.value = ''
  timeline.value = []
  searched.value = false
  lastSearchText.value = ''
}

onMounted(async () => {
  try {
    const r = await masterDataApi.products()
    products.value = r.data.data || []
  } catch {
    products.value = []
  }
  // 如果通过路由参数 /trace/WO20240601001 进来，自动填充并查询
  const woNo = route.params.workOrderNo as string | undefined
  if (woNo) {
    query.workOrderNo = woNo
    mode.value = 'workOrder'
    await search()
  }
})
</script>

<style scoped>
.trace-page { padding: 0; }
.guide-banner { margin-bottom: 16px; border-radius: 8px; }
.search-card { border-radius: 8px; margin-bottom: 16px; }
.trace-tabs :deep(.el-tabs__header) { margin-bottom: 16px; }
.result-card { margin-top: 16px; border-radius: 8px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.section-title { font-size: 16px; font-weight: 600; color: #303133; }
.value-mono { font-family: monospace; font-weight: 600; color: #409eff; }
.loading-state { margin-top: 16px; padding: 20px; background: #fff; border-radius: 8px; }
.timeline-wrap { padding: 8px 0; }
.tl-title { display: flex; align-items: center; gap: 8px; font-size: 14px; color: #303133; }
.tl-desc { margin-top: 4px; font-size: 13px; color: #606266; line-height: 1.6; }
.tl-meta { margin-top: 6px; display: flex; flex-wrap: wrap; gap: 14px; font-size: 12px; color: #909399; }
.meta-item strong { color: #303133; }
.timeline-stats { display: flex; gap: 8px; }
.empty-desc { font-size: 14px; color: #606266; margin: 0 0 8px; }
.empty-hint { font-size: 12px; color: #c0c4cc; margin: 0; }
</style>
