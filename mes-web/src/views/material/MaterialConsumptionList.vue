<template>
  <div class="material-page">
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">物料消耗</span>
        <span class="en">Material Consumption</span>
      </div>
      <p class="page-desc">查看工单的物料投料消耗记录，支持投入产出偏差分析</p>
    </div>

    <el-alert
      title="物料消耗：选择工单查看物料投料明细，对比标准用量与实际消耗，分析投入产出偏差。"
      type="info"
      show-icon
      :closable="true"
      class="guide-banner"
    />

    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :model="query" inline size="default">
        <el-form-item label="工单号">
          <el-input v-model="query.workOrderKeyword" placeholder="工单号/产品名称" style="width: 200px;" clearable
            @keyup.enter="searchWorkOrders" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchWorkOrders">搜索工单</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 工单选择列表 -->
    <el-card v-if="workOrders.length > 0" shadow="never" class="table-card">
      <template #header>
        <span class="section-title">选择工单</span>
      </template>
      <el-table :data="workOrders" highlight-current-row @current-change="selectWorkOrder" stripe
        :row-class-name="(row: any) => row.id === selectedWoId ? 'current-row' : ''">
        <el-table-column prop="workOrderNo" label="工单号" width="160" />
        <el-table-column prop="productName" label="产品" width="200" />
        <el-table-column prop="planQty" label="计划数量" width="100" align="right" />
        <el-table-column prop="reportedQty" label="已报工" width="100" align="right" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small" effect="dark">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lotNo" label="批次号" width="130" show-overflow-tooltip />
      </el-table>
    </el-card>

    <!-- 物料消耗详情 -->
    <template v-if="selectedWoId">
      <el-card shadow="never" class="table-card">
        <template #header>
          <div class="card-header-row">
            <span class="section-title">物料消耗明细</span>
            <el-tag type="info" size="small" effect="plain">工单: {{ selectedWoNo }}</el-tag>
          </div>
        </template>
        <el-table :data="materialList" v-loading="materialLoading" stripe empty-text="暂无物料消耗记录">
          <el-table-column prop="materialCode" label="物料编码" width="150" />
          <el-table-column prop="materialName" label="物料名称" min-width="180" />
          <el-table-column prop="materialLotNo" label="物料批次" width="150" show-overflow-tooltip />
          <el-table-column prop="consumptionQty" label="实际消耗" width="100" align="right" />
          <el-table-column prop="standardQty" label="标准用量" width="100" align="right" />
          <el-table-column prop="deviationQty" label="偏差" width="100" align="right">
            <template #default="{ row }">
              <span :style="{ color: (row.deviationQty ?? 0) > 0 ? '#f56c6c' : (row.deviationQty ?? 0) < 0 ? '#67c23a' : '' }">
                {{ row.deviationQty ?? 0 }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="unit" label="单位" width="70" />
          <el-table-column prop="remark" label="备注" width="150" show-overflow-tooltip />
          <el-table-column prop="createdTime" label="记录时间" width="170" />
        </el-table>
      </el-card>

      <!-- 偏差分析 -->
      <el-card v-if="deviationList.length > 0" shadow="never" class="table-card">
        <template #header>
          <span class="section-title">投入产出偏差分析</span>
        </template>
        <el-table :data="deviationList" stripe empty-text="暂无偏差数据">
          <el-table-column prop="materialCode" label="物料编码" width="150" />
          <el-table-column prop="materialName" label="物料名称" min-width="180" />
          <el-table-column prop="totalConsumption" label="总消耗" width="100" align="right" />
          <el-table-column prop="totalStandard" label="总标准" width="100" align="right" />
          <el-table-column prop="totalDeviation" label="总偏差" width="100" align="right">
            <template #default="{ row }">
              <span :style="{ color: (row.totalDeviation ?? 0) > 0 ? '#f56c6c' : (row.totalDeviation ?? 0) < 0 ? '#67c23a' : '' }">
                {{ row.totalDeviation ?? 0 }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="deviationRate" label="偏差率(%)" width="100" align="right">
            <template #default="{ row }">
              <span :style="{ color: (row.deviationRate ?? 0) > 10 ? '#f56c6c' : (row.deviationRate ?? 0) < -10 ? '#e6a23c' : '' }">
                {{ row.deviationRate ?? 0 }}%
              </span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </template>

    <el-empty v-if="!selectedWoId && workOrders.length === 0" description="请搜索工单查看物料消耗" />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { materialConsumptionApi, workOrderApi } from '@/api'
import { ElMessage } from 'element-plus'

const query = reactive({ workOrderKeyword: '' })
const workOrders = ref<any[]>([])
const selectedWoId = ref<number | null>(null)
const selectedWoNo = ref('')
const materialList = ref<any[]>([])
const deviationList = ref<any[]>([])
const materialLoading = ref(false)

const statusLabel = (s: string) => {
  const map: any = { draft: '草稿', released: '已下发', first_piece_pending: '待首件确认', in_process: '生产中', paused: '已暂停', completed: '已完工', closed: '已关闭', cancelled: '已取消' }
  return map[s] || s
}
const statusTag = (s: string) => {
  const map: any = { draft: 'info', released: '', first_piece_pending: 'warning', in_process: '', paused: 'danger', completed: 'success', closed: 'info', cancelled: 'danger' }
  return map[s] || 'info'
}

const searchWorkOrders = async () => {
  try {
    const res = await workOrderApi.page({
      pageNo: 1, pageSize: 50,
      keyword: query.workOrderKeyword || undefined,
      withRoutingProgress: false
    })
    workOrders.value = res.data.data.records || []
  } catch {
    ElMessage.error('搜索工单失败')
  }
}

const selectWorkOrder = async (row: any) => {
  if (!row) return
  selectedWoId.value = row.id
  selectedWoNo.value = row.workOrderNo
  materialLoading.value = true
  try {
    const [matRes, devRes] = await Promise.all([
      materialConsumptionApi.listByWorkOrder(row.id),
      materialConsumptionApi.deviationByWorkOrder(row.id)
    ])
    materialList.value = matRes.data.data || []
    deviationList.value = devRes.data.data || []
  } catch {
    materialList.value = []
    deviationList.value = []
  } finally {
    materialLoading.value = false
  }
}
</script>

<style scoped>
.material-page {
  padding: 0;
}
.page-header {
  margin-bottom: 12px;
}
.page-desc {
  color: #909399;
  font-size: 13px;
  margin: 4px 0 0;
}
.guide-banner {
  margin-bottom: 16px;
}
.search-card {
  margin-bottom: 16px;
}
.table-card {
  margin-bottom: 16px;
}
.section-title {
  font-size: 14px;
  font-weight: 600;
}
.card-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.current-row {
  background-color: #ecf5ff !important;
}
</style>