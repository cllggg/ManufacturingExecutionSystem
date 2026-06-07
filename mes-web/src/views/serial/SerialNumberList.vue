<template>
  <div class="serial-page">
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="序列号">
          <el-input v-model="query.keyword" placeholder="模糊搜索" clearable style="width: 200px" @keyup.enter="onSearch" />
        </el-form-item>
        <el-form-item label="工单号">
          <el-input v-model="query.workOrderNo" placeholder="搜索关联工单" clearable style="width: 180px" @keyup.enter="onSearch" />
        </el-form-item>
        <el-form-item label="批次">
          <el-input v-model="query.lotNo" placeholder="按批次精确" clearable style="width: 160px" @keyup.enter="onSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="质量">
          <el-select v-model="query.qualityStatus" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="q in qualityOptions" :key="q.value" :label="q.label" :value="q.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="onSearch">查询</el-button>
          <el-button icon="Refresh" @click="onReset">重置</el-button>
          <el-button type="success" icon="Plus" @click="openCreate">新增序列号</el-button>
          <el-button type="warning" icon="Upload" @click="openBatch">批量贴号</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="hover">
      <el-table :data="records" v-loading="loading" stripe empty-text="暂无序列号">
        <el-table-column prop="serialNo" label="序列号" min-width="180" fixed />
        <el-table-column prop="productName" label="产品" width="160">
          <template #default="{ row }">{{ row.productCode ? '[' + row.productCode + '] ' : '' }}{{ row.productName }}</template>
        </el-table-column>
        <el-table-column prop="workOrderNo" label="工单号" width="160" />
        <el-table-column prop="lotNo" label="批次" width="120" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="qualityStatus" label="质量" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="qualityTagType(row.qualityStatus)" size="small" effect="light">{{ qualityLabel(row.qualityStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="生产时间" width="170">
          <template #default="{ row }">{{ formatTime(row.producedTime) }}</template>
        </el-table-column>
        <el-table-column prop="customer" label="客户" width="140" show-overflow-tooltip />
        <el-table-column label="操作" min-width="220" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button text type="success" @click="markStatus(row, 'inspected', 'good')">检验合格</el-button>
            <el-button text type="danger" @click="markStatus(row, 'recalled', 'defect')" v-if="row.status !== 'recalled'">召回</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="onSearch"
        @current-change="onSearch"
        class="pagination-mt"
      />
    </el-card>

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑序列号' : '新增序列号'" width="540px" destroy-on-close @keyup.enter="onSave">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="序列号" prop="serialNo">
          <el-input v-model="form.serialNo" :disabled="!!editingId" placeholder="唯一编号,如 SN-20260606-0001" />
        </el-form-item>
        <el-form-item label="产品" prop="productId">
          <el-select v-model="form.productId" filterable placeholder="选择产品" style="width: 100%">
            <el-option v-for="p in products" :key="p.id" :label="`[${p.code}] ${p.name}`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工单">
          <el-select v-model="form.workOrderId" filterable clearable placeholder="(可选) 关联工单" style="width: 100%">
            <el-option v-for="w in workOrders" :key="w.id" :label="`${w.workOrderNo} - ${w.productName}`" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次">
          <el-input v-model="form.lotNo" placeholder="批次号(可手动填,或选工单后自动回填)" />
        </el-form-item>
        <el-form-item label="质量">
          <el-select v-model="form.qualityStatus" style="width: 100%">
            <el-option v-for="q in qualityOptions" :key="q.value" :label="q.label" :value="q.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="客户">
          <el-input v-model="form.customer" placeholder="(可选) 发货客户" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量贴号 -->
    <el-dialog v-model="batchVisible" title="批量贴号" width="640px" destroy-on-close>
      <el-alert title="每行一个序列号;若序列号已存在会自动跳过,只会返回成功新增数。" type="info" :closable="false" show-icon class="mb-12" />
      <el-form :model="batchForm" label-width="100px">
        <el-form-item label="产品">
          <el-select v-model="batchForm.productId" filterable placeholder="选择产品" style="width: 100%">
            <el-option v-for="p in products" :key="p.id" :label="`[${p.code}] ${p.name}`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工单">
          <el-select v-model="batchForm.workOrderId" filterable clearable placeholder="(可选) 关联工单" style="width: 100%">
            <el-option v-for="w in workOrders" :key="w.id" :label="`${w.workOrderNo} - ${w.productName}`" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="批次">
          <el-input v-model="batchForm.lotNo" placeholder="(可选) 批次号" />
        </el-form-item>
        <el-form-item label="质量">
          <el-select v-model="batchForm.qualityStatus" style="width: 100%">
            <el-option v-for="q in qualityOptions" :key="q.value" :label="q.label" :value="q.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="序列号">
          <el-input v-model="batchForm.serialText" type="textarea" :rows="6"
            placeholder="每行一个,如：&#10;SN-001&#10;SN-002&#10;SN-003" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" :loading="batchSaving" @click="onBatchSave">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { serialNumberApi, masterDataApi, workOrderApi } from '@/api'

const query = reactive({
  keyword: '',
  workOrderNo: '',
  lotNo: '',
  status: '',
  qualityStatus: '',
  pageNum: 1,
  pageSize: 20
})
const records = ref<any[]>([])
const total = ref(0)
const loading = ref(false)

const products = ref<any[]>([])
const workOrders = ref<any[]>([])

const statusOptions = [
  { value: 'produced', label: '已生产' },
  { value: 'inspected', label: '已检验' },
  { value: 'shipped', label: '已发货' },
  { value: 'recalled', label: '已召回' },
  { value: 'scrapped', label: '已报废' }
]
const qualityOptions = [
  { value: 'good', label: '合格' },
  { value: 'defect', label: '不良' },
  { value: 'rework', label: '返工' },
  { value: 'pending', label: '待检' },
  { value: 'unknown', label: '未知' }
]
const statusTagType = (s: string) => ({ produced: 'info', inspected: 'success', shipped: 'primary', recalled: 'danger', scrapped: 'warning' } as any)[s] || 'info'
const statusLabel = (s: string) => statusOptions.find(x => x.value === s)?.label || s
const qualityTagType = (q: string) => ({ good: 'success', defect: 'danger', rework: 'warning', pending: 'info', unknown: '' } as any)[q] || ''
const qualityLabel = (q: string) => qualityOptions.find(x => x.value === q)?.label || q
const formatTime = (t: string) => t ? new Date(t).toLocaleString('zh-CN') : '—'

const load = async () => {
  loading.value = true
  try {
    const r = await serialNumberApi.page(query)
    records.value = r.data.data.records || []
    total.value = r.data.data.total || 0
  } catch {
    records.value = []
  } finally {
    loading.value = false
  }
}
const onSearch = () => { query.pageNum = 1; load() }
const onReset = () => {
  Object.assign(query, { keyword: '', workOrderNo: '', lotNo: '', status: '', qualityStatus: '', pageNum: 1, pageSize: 20 })
  load()
}

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const saving = ref(false)
const form = reactive({ serialNo: '', productId: undefined as number | undefined, workOrderId: undefined as number | undefined, lotNo: '', qualityStatus: 'good', customer: '', remark: '' })
const rules = {
  serialNo: [{ required: true, message: '请输入序列号', trigger: 'blur' }],
  productId: [{ required: true, message: '请选择产品', trigger: 'change' }]
}
const openCreate = () => {
  editingId.value = null
  Object.assign(form, { serialNo: '', productId: undefined, workOrderId: undefined, lotNo: '', qualityStatus: 'good', customer: '', remark: '' })
  dialogVisible.value = true
}
const openEdit = (row: any) => {
  editingId.value = row.id
  Object.assign(form, { serialNo: row.serialNo, productId: row.productId, workOrderId: row.workOrderId, lotNo: row.lotNo, qualityStatus: row.qualityStatus, customer: row.customer, remark: row.remark })
  dialogVisible.value = true
}
const onSave = async () => {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) {
      await serialNumberApi.updateStatus(editingId.value, undefined, form.qualityStatus)
      // 后端 updateStatus 只更新状态/质量,如要改全字段,需另开 DTO;此处只更新质量
    } else {
      await serialNumberApi.create(form)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const batchVisible = ref(false)
const batchSaving = ref(false)
const batchForm = reactive({ productId: undefined as number | undefined, workOrderId: undefined as number | undefined, lotNo: '', qualityStatus: 'good', serialText: '' })
const openBatch = () => {
  Object.assign(batchForm, { productId: undefined, workOrderId: undefined, lotNo: '', qualityStatus: 'good', serialText: '' })
  batchVisible.value = true
}
const onBatchSave = async () => {
  if (!batchForm.productId) { ElMessage.warning('请选择产品'); return }
  if (!batchForm.serialText.trim()) { ElMessage.warning('请填写序列号'); return }
  const serialNos = batchForm.serialText.split(/\r?\n/).map(s => s.trim()).filter(Boolean)
  if (serialNos.length === 0) { ElMessage.warning('序列号为空'); return }
  batchSaving.value = true
  try {
    const r = await serialNumberApi.batchCreate({ ...batchForm, serialNos })
    ElMessage.success(`已新增 ${r.data.data.inserted} / ${r.data.data.total} 条`)
    batchVisible.value = false
    load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '提交失败')
  } finally {
    batchSaving.value = false
  }
}

const markStatus = async (row: any, status: string, qualityStatus?: string) => {
  try {
    await ElMessageBox.confirm(`确定将序列号「${row.serialNo}」标记为「${statusLabel(status)}」?`, '状态变更', { type: 'warning' })
    await serialNumberApi.updateStatus(row.id, status, qualityStatus)
    ElMessage.success('已更新')
    load()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    }
  }
}

onMounted(async () => {
  const [pr, wo] = await Promise.allSettled([
    masterDataApi.products({ pageSize: 200 }),
    workOrderApi.page({ pageSize: 200, status: 'in_process' })
  ])
  products.value = pr.status === 'fulfilled' ? (pr.value.data.data.records || []) : []
  workOrders.value = wo.status === 'fulfilled' ? (wo.value.data.data.records || []) : []
  load()
})
</script>

<style scoped>
.serial-page { padding: 16px; }
.filter-card { margin-bottom: 16px; }
.mb-12 { margin-bottom: 12px; }
</style>
