<template>
  <div class="plan-page">
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="设备">
          <el-select v-model="query.equipmentId" filterable clearable placeholder="全部设备" style="width: 240px" @change="onSearch">
            <el-option v-for="e in equipmentList" :key="e.id" :label="`[${e.code}] ${e.name}`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.planType" clearable placeholder="全部" style="width: 140px" @change="onSearch">
            <el-option v-for="t in planTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 120px" @change="onSearch">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="onSearch">查询</el-button>
          <el-button icon="Refresh" @click="onReset">重置</el-button>
          <el-button type="success" icon="Plus" @click="openCreate">新增计划</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="hover">
      <el-table :data="records" v-loading="loading" stripe empty-text="暂无维护计划">
        <el-table-column prop="planName" label="计划名称" min-width="200" />
        <el-table-column prop="equipmentName" label="设备" width="200">
          <template #default="{ row }">{{ row.equipmentCode ? '[' + row.equipmentCode + '] ' : '' }}{{ row.equipmentName || '' }}</template>
        </el-table-column>
        <el-table-column prop="planType" label="类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ typeLabel(row.planType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="cycleDays" label="周期(天)" width="100" align="center" />
        <el-table-column label="下次到期" width="170">
          <template #default="{ row }">{{ formatTime(row.nextDueTime) }}</template>
        </el-table-column>
        <el-table-column label="上次执行" width="170">
          <template #default="{ row }">{{ formatTime(row.lastDoneTime) }}</template>
        </el-table-column>
        <el-table-column prop="notifyBeforeMin" label="提前提醒(分)" width="120" align="center" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="240" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button text type="success" @click="markDone(row)">标记完成</el-button>
            <el-button text type="danger" @click="onDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑维护计划' : '新增维护计划'" width="560px" destroy-on-close @keyup.enter="onSave">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="设备" prop="equipmentId">
          <el-select v-model="form.equipmentId" filterable placeholder="选择设备" style="width: 100%" :disabled="!!editingId">
            <el-option v-for="e in equipmentList" :key="e.id" :label="`[${e.code}] ${e.name}`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划名称" prop="planName">
          <el-input v-model="form.planName" placeholder="如:轴承润滑 / 主轴校准" />
        </el-form-item>
        <el-form-item label="类型" prop="planType">
          <el-select v-model="form.planType" style="width: 100%">
            <el-option v-for="t in planTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="周期(天)">
          <el-input-number v-model="form.cycleDays" :min="1" :max="365" style="width: 100%" />
          <div class="hint">留空 = 仅按条件触发</div>
        </el-form-item>
        <el-form-item label="下次到期">
          <el-date-picker v-model="form.nextDueTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="提前提醒(分)">
          <el-input-number v-model="form.notifyBeforeMin" :min="0" :max="1440" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { equipmentMaintenanceApi, masterDataApi } from '@/api'

const query = reactive({ equipmentId: undefined as number | undefined, planType: '', status: '', pageNum: 1, pageSize: 20 })
const records = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const equipmentList = ref<any[]>([])

const planTypeOptions = [
  { value: 'daily', label: '日检' },
  { value: 'weekly', label: '周检' },
  { value: 'monthly', label: '月检' },
  { value: 'quarterly', label: '季检' },
  { value: 'condition', label: '按条件' }
]
const statusOptions = [
  { value: 'active', label: '启用' },
  { value: 'paused', label: '暂停' },
  { value: 'done', label: '已完成' }
]
const statusTagType = (s: string) => ({ active: 'success', paused: 'info', done: '' } as any)[s] || ''
const statusLabel = (s: string) => statusOptions.find(x => x.value === s)?.label || s
const typeLabel = (t: string) => planTypeOptions.find(x => x.value === t)?.label || t
const formatTime = (t: string) => t ? new Date(t).toLocaleString('zh-CN') : '—'

const load = async () => {
  loading.value = true
  try {
    const r = await equipmentMaintenanceApi.page(query)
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
  Object.assign(query, { equipmentId: undefined, planType: '', status: '', pageNum: 1, pageSize: 20 })
  load()
}

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const saving = ref(false)
const form = reactive({
  equipmentId: undefined as number | undefined,
  planName: '',
  planType: 'monthly',
  cycleDays: 30,
  nextDueTime: '',
  notifyBeforeMin: 60,
  status: 'active',
  description: ''
})
const rules = {
  equipmentId: [{ required: true, message: '请选择设备', trigger: 'change' }],
  planName: [{ required: true, message: '请输入计划名称', trigger: 'blur' }],
  planType: [{ required: true, message: '请选择类型', trigger: 'change' }]
}
const openCreate = () => {
  editingId.value = null
  Object.assign(form, { equipmentId: query.equipmentId, planName: '', planType: 'monthly', cycleDays: 30, nextDueTime: '', notifyBeforeMin: 60, status: 'active', description: '' })
  dialogVisible.value = true
}
const openEdit = (row: any) => {
  editingId.value = row.id
  Object.assign(form, {
    equipmentId: row.equipmentId,
    planName: row.planName,
    planType: row.planType,
    cycleDays: row.cycleDays,
    nextDueTime: row.nextDueTime || '',
    notifyBeforeMin: row.notifyBeforeMin,
    status: row.status,
    description: row.description
  })
  dialogVisible.value = true
}
const onSave = async () => {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) {
      await equipmentMaintenanceApi.update({ id: editingId.value, ...form })
    } else {
      await equipmentMaintenanceApi.create(form)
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
const onDelete = async (row: any) => {
  await ElMessageBox.confirm(`确定删除计划「${row.planName}」?`, '提示', { type: 'warning' })
  await equipmentMaintenanceApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}
const markDone = async (row: any) => {
  await ElMessageBox.confirm(`将计划「${row.planName}」标记为已完成?系统会自动顺延下次到期。`, '提示', { type: 'success' })
  await equipmentMaintenanceApi.markDone(row.id)
  ElMessage.success('已标记完成')
  load()
}

onMounted(async () => {
  const er = await masterDataApi.equipment()
  equipmentList.value = er.data.data || []
  load()
})
</script>

<style scoped>
.plan-page { padding: 16px; }
.filter-card { margin-bottom: 16px; }
.hint { font-size: 12px; color: #909399; margin-top: 4px; }
</style>
