<template>
  <div class="page-container role-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">角色权限管理</span>
        <span class="en">Role & Permission</span>
      </div>
      <p class="page-desc">
        配置系统的角色及其权限点。权限按 <b>资源:操作</b> 命名（如 <code>workOrder:create</code>），
        授权后可控制菜单、按钮的可见性及接口访问。内置角色不可删除。
      </p>
    </div>

    <el-row :gutter="16" class="role-main">
      <!-- 左侧：角色列表 -->
      <el-col :xs="24" :md="9" :lg="8">
        <el-card shadow="hover" class="role-list-card">
          <template #header>
            <div class="card-header">
              <span><el-icon><Avatar /></el-icon> 角色列表（{{ roles.length }}）</span>
              <el-button v-permission="['system:user']" type="primary" size="small" :icon="Plus" @click="openCreate">新增角色</el-button>
            </div>
          </template>
          <div v-loading="loadingRole" class="role-list">
            <div
              v-for="r in roles"
              :key="r.id"
              :class="['role-item', selectedId === r.id && 'active', r.status !== 'active' && 'disabled']"
              @click="selectRole(r)"
            >
              <div class="role-item-main">
                <div class="role-name">
                  {{ r.roleName }}
                  <el-tag v-if="isSystemRole(r.roleCode)" type="warning" size="small" effect="plain">系统</el-tag>
                </div>
                <div class="role-code">{{ r.roleCode }}</div>
              </div>
              <el-tag :type="dataScopeTagType(r.dataScope)" size="small" effect="light">
                {{ dataScopeText(r.dataScope) }}
              </el-tag>
            </div>
            <el-empty v-if="!loadingRole && roles.length === 0" description="暂无角色" :image-size="80" />
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：详情 / 编辑 / 权限分配 -->
      <el-col :xs="24" :md="15" :lg="16">
        <el-card v-if="!selected" shadow="hover" class="placeholder-card">
          <el-empty description="请在左侧选择一个角色" :image-size="100" />
        </el-card>

        <template v-else>
          <!-- 1. 基础信息 -->
          <el-card shadow="hover" class="info-card">
            <template #header>
              <div class="card-header">
                <span><el-icon><InfoFilled /></el-icon> 基础信息</span>
                <div>
                  <el-button v-if="canEdit" type="primary" size="small" :icon="Edit" @click="openEdit(selected)">编辑</el-button>
                  <el-button v-if="canEdit && !isSystemRole(selected.roleCode)" type="danger" size="small" plain :icon="Delete" @click="onDelete(selected)">删除</el-button>
                </div>
              </div>
            </template>
            <el-descriptions :column="2" border size="default">
              <el-descriptions-item label="角色编码">{{ selected.roleCode }}</el-descriptions-item>
              <el-descriptions-item label="角色名称">{{ selected.roleName }}</el-descriptions-item>
              <el-descriptions-item label="数据范围">
                <el-tag :type="dataScopeTagType(selected.dataScope)" effect="dark" size="small">
                  {{ dataScopeText(selected.dataScope) }}
                </el-tag>
                <span class="ds-hint">{{ dataScopeHint(selected.dataScope) }}</span>
              </el-descriptions-item>
              <el-descriptions-item label="状态">
                <el-tag :type="selected.status === 'active' ? 'success' : 'info'" effect="dark" size="small">
                  {{ selected.status === 'active' ? '启用' : '禁用' }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="描述" :span="2">{{ selected.description || '—' }}</el-descriptions-item>
            </el-descriptions>
          </el-card>

          <!-- 2. 权限分配 -->
          <el-card shadow="hover" class="perm-card">
            <template #header>
              <div class="card-header">
                <span>
                  <el-icon><Lock /></el-icon> 权限分配
                  <span class="perm-count">已选 {{ checkedPermIds.length }} / {{ allPerms.length }} 项</span>
                </span>
                <div>
                  <el-button size="small" plain @click="expandAll(true)">展开全部</el-button>
                  <el-button size="small" plain @click="expandAll(false)">折叠全部</el-button>
                  <el-button size="small" plain @click="onSelectAll(true)">全选</el-button>
                  <el-button size="small" plain @click="onSelectAll(false)">清空</el-button>
                  <el-dropdown size="small" @command="onCopyFromRole">
                    <el-button size="small" plain>
                      复制权限 <el-icon class="el-icon--right"><ArrowDown /></el-icon>
                    </el-button>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item
                          v-for="r in rolesForCopy"
                          :key="r.id"
                          :command="r.id"
                        >
                          {{ r.roleName }} ({{ r.roleCode }})
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                  <el-button type="primary" size="small" :icon="Check" :loading="savingPerm" @click="onSavePerms">保存权限</el-button>
                </div>
              </div>
            </template>

            <el-input
              v-model="permKeyword"
              placeholder="搜索权限名 / 权限编码"
              size="default"
              clearable
              :prefix-icon="Search"
              class="perm-search"
            />

            <div v-loading="loadingPerm" class="perm-tree-wrap">
              <el-tree
                ref="treeRef"
                :data="permTree"
                node-key="id"
                show-checkbox
                :default-expand-all="false"
                :expand-on-click-node="false"
                :filter-node-method="filterPermNode"
                :props="{ children: 'children', label: (d:any) => `${d.permName} (${d.permCode})` }"
                @check="onTreeCheck"
              >
                <template #default="{ node, data }">
                  <span class="perm-node">
                    <el-tag v-if="data.type === 'menu'" type="primary" size="small" effect="plain">菜单</el-tag>
                    <el-tag v-else size="small" effect="plain" type="info">按钮</el-tag>
                    <span class="perm-name">{{ data.permName }}</span>
                    <span class="perm-code">{{ data.permCode }}</span>
                  </span>
                </template>
              </el-tree>
            </div>
            <div class="perm-tip">
              <el-icon><InfoFilled /></el-icon>
              <span>说明：仅保存<strong>全选</strong>节点；半选状态表示子节点部分被选，保存时自动转为全选。父节点（菜单）和子节点（按钮）可独立勾选。</span>
            </div>
          </el-card>
        </template>
      </el-col>
    </el-row>

    <!-- 新增 / 编辑 角色弹窗 -->
    <el-dialog v-model="editVisible" :title="editForm.id ? '编辑角色' : '新增角色'" width="520px" :close-on-click-modal="false" @closed="resetEditForm">
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="100px">
        <el-form-item label="角色编码" prop="roleCode">
          <el-input v-model="editForm.roleCode" :disabled="!!editForm.id" placeholder="英文大写，如 QM_LEADER" />
        </el-form-item>
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="editForm.roleName" placeholder="中文名，如 质量组长" />
        </el-form-item>
        <el-form-item label="数据范围" prop="dataScope">
          <el-select v-model="editForm.dataScope" style="width:100%">
            <el-option label="全部数据 (all)" value="all" />
            <el-option label="本班组 (team)" value="team" />
            <el-option label="仅本人 (self)" value="self" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editForm.description" type="textarea" :rows="2" placeholder="选填，说明角色的职责与场景" />
        </el-form-item>
        <el-form-item v-if="editForm.id" label="状态">
          <el-switch v-model="editForm.statusBool" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSaveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Avatar, Plus, Edit, Delete, Check, InfoFilled, Lock, Search, ArrowDown } from '@element-plus/icons-vue'
import { systemApi, type RoleVO, type PermissionNode } from '@/api'

// ============ State ============
const roles = ref<RoleVO[]>([])
const selected = ref<RoleVO | null>(null)
const selectedId = computed(() => selected.value?.id ?? 0)
const canEdit = computed(() => true) // 都允许编辑（后端 @PreAuthorize 兜底）

const loadingRole = ref(false)
const loadingPerm = ref(false)
const savingPerm = ref(false)
const saving = ref(false)

// 权限数据
const allPerms = ref<PermissionNode[]>([])
const permTree = ref<any[]>([])
const checkedPermIds = ref<number[]>([])
const permKeyword = ref('')
const treeRef = ref<any>(null)

// 编辑弹窗
const editVisible = ref(false)
const editFormRef = ref<any>(null)
const editForm = reactive<any>({
  id: null,
  roleCode: '',
  roleName: '',
  description: '',
  dataScope: 'all',
  statusBool: true
})
const editRules = {
  roleCode: [{ required: true, message: '请输入角色编码', trigger: 'blur' }],
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  dataScope: [{ required: true, message: '请选择数据范围', trigger: 'change' }]
}

const SYSTEM_ROLES = ['SYS_ADMIN', 'PROD_MGR', 'PLANNER', 'SHIFT_LEADER', 'PROD_OPERATOR', 'QC_INSPECTOR', 'MAINTAINER']
const rolesForCopy = computed(() => roles.value.filter(r => r.id !== selected.value?.id))

// ============ Lifecycle ============
onMounted(async () => {
  await Promise.all([loadRoles(), loadAllPerms()])
})

// ============ Data ============
async function loadRoles() {
  loadingRole.value = true
  try {
    const res = await systemApi.listRoles()
    roles.value = res.data.data || []
  } finally {
    loadingRole.value = false
  }
}

async function loadAllPerms() {
  loadingPerm.value = true
  try {
    const res = await systemApi.listPermissions()
    allPerms.value = res.data.data || []
    permTree.value = buildTree(allPerms.value)
  } finally {
    loadingPerm.value = false
  }
}

async function selectRole(r: RoleVO) {
  selected.value = r
  checkedPermIds.value = []
  try {
    const res = await systemApi.getRolePermissions(r.id)
    checkedPermIds.value = res.data.data || []
    await nextTick()
    // 关键：等 tree 渲染后再 setCheckedKeys
    if (treeRef.value) treeRef.value.setCheckedKeys(checkedPermIds.value, false)
  } catch {
    /* ignore */
  }
}

// ============ Tree 工具 ============
function buildTree(perms: PermissionNode[]): any[] {
  const map = new Map<number, any>()
  perms.forEach(p => map.set(p.id, { ...p, children: [] as any[] }))
  const roots: any[] = []
  map.forEach(node => {
    const pid = node.parentId ?? 0
    if (pid && map.has(pid)) {
      map.get(pid).children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

function filterPermNode(value: string, data: any) {
  if (!value) return true
  const s = value.toLowerCase()
  return (data.permName || '').toLowerCase().includes(s) || (data.permCode || '').toLowerCase().includes(s)
}

function onTreeCheck() {
  if (treeRef.value) {
    checkedPermIds.value = [...treeRef.value.getCheckedKeys(), ...treeRef.value.getHalfCheckedKeys()]
  }
}

function expandAll(open: boolean) {
  // 触发 tree 节点折叠/展开：通过遍历 nodes
  const nodes = treeRef.value?.store?.nodesMap || {}
  Object.values(nodes).forEach((n: any) => {
    n.expanded = open
  })
}

function onSelectAll(all: boolean) {
  if (!treeRef.value) return
  if (all) {
    // 选中所有可用的叶子+父节点
    const ids = allPerms.value.map(p => p.id)
    treeRef.value.setCheckedKeys(ids, false)
  } else {
    treeRef.value.setCheckedKeys([], false)
  }
  onTreeCheck()
}

async function onCopyFromRole(roleId: number | string) {
  if (!selected.value) return
  const src = roles.value.find(r => r.id === Number(roleId))
  if (!src) return
  try {
    await ElMessageBox.confirm(
      `确定要将「${src.roleName}」的权限复制到「${selected.value.roleName}」？\n复制后仅影响本页面，需要点击"保存权限"才生效。`,
      '复制权限', { type: 'info', confirmButtonText: '复制', cancelButtonText: '取消' }
    )
  } catch { return }
  const res = await systemApi.getRolePermissions(Number(roleId))
  const ids = res.data.data || []
  await nextTick()
  treeRef.value?.setCheckedKeys(ids, false)
  onTreeCheck()
  ElMessage.success(`已复制「${src.roleName}」的权限，请点击保存权限以生效`)
}

watch(permKeyword, (v) => {
  treeRef.value?.filter(v)
})

// ============ 角色 CRUD ============
function openCreate() {
  resetEditForm()
  editForm.statusBool = true
  editVisible.value = true
}

function openEdit(r: RoleVO) {
  Object.assign(editForm, {
    id: r.id,
    roleCode: r.roleCode,
    roleName: r.roleName,
    description: r.description,
    dataScope: r.dataScope,
    statusBool: r.status === 'active'
  })
  editVisible.value = true
}

async function onSaveRole() {
  const valid = await editFormRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (editForm.id) {
      await systemApi.updateRole(editForm.id, {
        roleName: editForm.roleName,
        description: editForm.description,
        dataScope: editForm.dataScope,
        status: editForm.statusBool ? 'active' : 'inactive'
      })
      ElMessage.success('已更新')
    } else {
      await systemApi.createRole({
        roleCode: editForm.roleCode,
        roleName: editForm.roleName,
        description: editForm.description,
        dataScope: editForm.dataScope
      })
      ElMessage.success('已创建')
    }
    editVisible.value = false
    await loadRoles()
    if (selected.value) {
      const fresh = roles.value.find(r => r.id === selected.value!.id)
      if (fresh) selected.value = fresh
    }
  } finally {
    saving.value = false
  }
}

async function onDelete(r: RoleVO) {
  try {
    await ElMessageBox.confirm(`确认删除角色「${r.roleName}」？删除前请确保无用户绑定该角色。`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
    await systemApi.deleteRole(r.id)
    ElMessage.success('已删除')
    selected.value = null
    await loadRoles()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
  }
}

async function onSavePerms() {
  if (!selected.value) return
  savingPerm.value = true
  try {
    // 父节点半选 = 子节点中部分被选 → 这种"半选"在权限语义下应全选父权限
    // 这里只取全选节点，避免子权限和父权限同时塞入造成冗余
    const checked = treeRef.value?.getCheckedKeys() || []
    await systemApi.setRolePermissions(selected.value.id, checked)
    ElMessage.success('权限已保存')
  } finally {
    savingPerm.value = false
  }
}

// ============ Helpers ============
function isSystemRole(code: string) { return SYSTEM_ROLES.includes(code) }

function dataScopeText(s: string) {
  return ({ all: '全部', team: '本班', self: '本人' } as any)[s] || s
}
function dataScopeTagType(s: string) {
  return ({ all: 'success', team: 'warning', self: 'info' } as any)[s] || ''
}
function dataScopeHint(s: string) {
  return ({ all: '可看全部数据', team: '仅看本班组数据', self: '仅看本人/本人相关数据' } as any)[s] || ''
}

function resetEditForm() {
  Object.assign(editForm, { id: null, roleCode: '', roleName: '', description: '', dataScope: 'all', statusBool: true })
}
</script>

<style scoped lang="scss">
.role-page { padding: 16px; }

.card-header {
  display: flex; align-items: center; justify-content: space-between;
  font-weight: 600;
  .el-icon { margin-right: 4px; vertical-align: -2px; }
}

.role-list-card { height: calc(100vh - 180px); }
.role-list {
  height: calc(100vh - 260px);
  overflow-y: auto;
}
.role-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 12px; margin-bottom: 6px; border-radius: 6px;
  cursor: pointer; border: 1px solid transparent;
  transition: all 0.2s;
  &:hover { background: var(--el-fill-color-light); }
  &.active { background: var(--el-color-primary-light-9); border-color: var(--el-color-primary-light-5); }
  &.disabled { opacity: 0.6; }
}
.role-name { font-weight: 600; color: var(--el-text-color-primary); display: flex; gap: 6px; align-items: center; }
.role-code { font-size: 12px; color: var(--el-text-color-secondary); font-family: 'Consolas', monospace; }

.info-card, .perm-card { margin-bottom: 16px; }
.perm-card .card-header { gap: 8px; }
.perm-count { font-weight: 400; color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px; }
.ds-hint { color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px; }

.perm-search { margin-bottom: 12px; }
.perm-tree-wrap {
  max-height: 420px; overflow-y: auto;
  border: 1px solid var(--el-border-color-lighter); border-radius: 4px;
  padding: 8px;
  background: var(--el-bg-color);
}
.perm-node { display: inline-flex; align-items: center; gap: 6px; width: 100%; }
.perm-name { color: var(--el-text-color-primary); }
.perm-code { color: var(--el-text-color-secondary); font-size: 12px; font-family: 'Consolas', monospace; }

.perm-tip {
  margin-top: 10px;
  padding: 8px 12px;
  background: var(--el-color-primary-light-9);
  border-left: 3px solid var(--el-color-primary);
  border-radius: 4px;
  color: var(--el-text-color-regular);
  font-size: 12px;
  display: flex; gap: 6px; align-items: flex-start;
  .el-icon { color: var(--el-color-primary); margin-top: 2px; }
}

.placeholder-card { display: flex; align-items: center; justify-content: center; min-height: 400px; }
</style>
