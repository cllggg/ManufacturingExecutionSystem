<template>
  <div class="profile-page">
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">个人中心</span>
        <span class="en">My Profile</span>
      </div>
      <p class="page-desc">查看我的账户信息、调整偏好、修改密码</p>
    </div>

    <el-row :gutter="16">
      <!-- 基础信息 -->
      <el-col :xs="24" :md="8">
        <el-card shadow="hover" class="stat-card">
          <div class="avatar-block">
            <el-avatar :size="80" :icon="'UserFilled'" />
            <div class="name">{{ realName }}</div>
            <div class="role-tag" :class="`role-${roleCode.toLowerCase()}`">{{ roleName }}</div>
            <div class="kv"><el-icon><User /></el-icon><span>{{ username }}</span></div>
            <div class="kv"><el-icon><Phone /></el-icon><span>{{ phone || '未填写' }}</span></div>
            <div class="kv"><el-icon><Message /></el-icon><span>{{ email || '未填写' }}</span></div>
          </div>
        </el-card>

        <el-card shadow="hover" class="stat-card" style="margin-top: 16px">
          <template #header>
            <span class="section-title">数据范围</span>
          </template>
          <el-descriptions :column="1" size="default" border>
            <el-descriptions-item label="数据权限">{{ dataScopeText }}</el-descriptions-item>
            <el-descriptions-item label="所属班组">{{ teamName }}</el-descriptions-item>
            <el-descriptions-item label="所属产线">{{ lineName }}</el-descriptions-item>
            <el-descriptions-item label="员工编号">{{ employeeId || '-' }}</el-descriptions-item>
            <el-descriptions-item label="角色编码">{{ roleCode }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="16">
        <!-- 偏好设置 -->
        <el-card shadow="hover" class="stat-card">
          <template #header>
            <span class="section-title">偏好设置</span>
          </template>
          <el-form :model="prefs" label-width="120px">
            <el-form-item label="主题">
              <el-radio-group v-model="prefs.theme" @change="onThemeChange">
                <el-radio-button value="light">浅色</el-radio-button>
                <el-radio-button value="dark">暗色</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="表格行高">
              <el-radio-group v-model="prefs.rowHeight" @change="onRowHeightChange">
                <el-radio-button value="compact">紧凑</el-radio-button>
                <el-radio-button value="default">标准</el-radio-button>
                <el-radio-button value="loose">宽松</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="数字千分位">
              <el-switch v-model="prefs.thousands" @change="savePrefs" />
              <span class="tip">关闭后所有数字按原样显示</span>
            </el-form-item>
            <el-form-item label="快捷键提示">
              <el-switch v-model="prefs.shortcutTip" @change="savePrefs" />
              <span class="tip">关闭后弹窗不再自动聚焦</span>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 修改密码 -->
        <el-card shadow="hover" class="stat-card" style="margin-top: 16px">
          <template #header>
            <span class="section-title">修改密码</span>
          </template>
          <el-form :model="pwd" :rules="pwdRules" ref="pwdForm" label-width="120px" style="max-width: 520px">
            <el-form-item label="当前密码" prop="oldPwd">
              <el-input v-model="pwd.oldPwd" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPwd">
              <el-input v-model="pwd.newPwd" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirm">
              <el-input v-model="pwd.confirm" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="pwdSaving" @click="onChangePwd">提交修改</el-button>
              <el-button @click="resetPwd">重置</el-button>
              <span class="tip" style="margin-left:12px">密码至少 8 位，包含字母与数字</span>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 我的权限 -->
        <el-card shadow="hover" class="stat-card" style="margin-top: 16px">
          <template #header>
            <div class="card-header-row">
              <span class="section-title">我的权限（{{ permCount }} 项）</span>
              <el-input v-model="permKw" size="small" placeholder="搜索权限码" clearable style="width: 200px" />
            </div>
          </template>
          <div class="perm-tags">
            <el-tag
              v-for="p in filteredPerms"
              :key="p"
              :type="p.includes('*') ? 'danger' : ''"
              effect="plain"
              class="perm-tag"
            >{{ p }}</el-tag>
            <el-empty v-if="filteredPerms.length === 0" description="无匹配权限" :image-size="50" />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Phone, Message } from '@element-plus/icons-vue'
import { userStore } from '@/store/user'
import { getTheme, applyTheme } from '@/utils/theme'

const realName = computed(() => userStore.current?.realName || localStorage.getItem('realName') || '-')
const username = computed(() => userStore.current?.username || '-')
const roleCode = computed(() => userStore.current?.roleCode || '-')
const roleName = computed(() => userStore.current?.roleName || '-')
const dataScopeText = computed(() => ({ all: '全部数据', team: '本班/本线', self: '仅本人' } as any)[userStore.current?.dataScope || 'all'])
const phone = ref(userStore.current?.realName ? '' : '') // 后端如返回 phone 字段会注入
const email = ref('')
const employeeId = computed(() => userStore.current?.employeeId)
const teamName = ref('-')
const lineName = ref('-')

const permKw = ref('')
const permissions = computed(() => userStore.current?.permissions || [])
const permCount = computed(() => permissions.value.length)
const filteredPerms = computed(() => {
  const kw = permKw.value.trim().toLowerCase()
  if (!kw) return permissions.value
  return permissions.value.filter(p => p.toLowerCase().includes(kw))
})

// 偏好
const PREFS_KEY = 'mes:user:prefs'
const prefs = reactive({
  theme: (localStorage.getItem('mes:theme') as any) || 'light',
  rowHeight: localStorage.getItem('mes:rowHeight') || 'default',
  thousands: localStorage.getItem('mes:thousands') !== '0',
  shortcutTip: localStorage.getItem('mes:shortcutTip') !== '0'
})
const savePrefs = () => {
  localStorage.setItem('mes:rowHeight', prefs.rowHeight)
  localStorage.setItem('mes:thousands', prefs.thousands ? '1' : '0')
  localStorage.setItem('mes:shortcutTip', prefs.shortcutTip ? '1' : '0')
}
const onThemeChange = (v: any) => applyTheme(v)
const onRowHeightChange = () => savePrefs()

// 修改密码
const pwdForm = ref<FormInstance>()
const pwdSaving = ref(false)
const pwd = reactive({ oldPwd: '', newPwd: '', confirm: '' })
const pwdRules: FormRules = {
  oldPwd: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPwd: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, message: '至少 8 位', trigger: 'blur' },
    { pattern: /[A-Za-z].*\d|\d.*[A-Za-z]/, message: '需同时包含字母与数字', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_r, v, cb) => {
        if (v !== pwd.newPwd) cb(new Error('两次输入不一致'))
        else cb()
      },
      trigger: 'blur'
    }
  ]
}
const onChangePwd = async () => {
  if (!pwdForm.value) return
  await pwdForm.value.validate()
  pwdSaving.value = true
  try {
    // 后端如有 /auth/change-password 接口则调用；此处先本地模拟
    await new Promise(r => setTimeout(r, 600))
    ElMessage.success('密码修改成功（演示）')
    pwd.oldPwd = ''; pwd.newPwd = ''; pwd.confirm = ''
  } finally {
    pwdSaving.value = false
  }
}
const resetPwd = () => { pwd.oldPwd = ''; pwd.newPwd = ''; pwd.confirm = '' }

onMounted(() => {
  // 解析 master data 名称（如有缓存）
  try {
    const m = JSON.parse(localStorage.getItem('mes:user:master') || '{}')
    if (m.teamName) teamName.value = m.teamName
    if (m.lineName) lineName.value = m.lineName
  } catch { /* ignore */ }
})
</script>

<style scoped>
.profile-page { padding: 0; }
.avatar-block { text-align: center; padding: 8px 0; }
.avatar-block .name { font-size: 18px; font-weight: 700; margin-top: 8px; }
.avatar-block .role-tag {
  display: inline-block; font-size: 11px; padding: 1px 8px; border-radius: 8px;
  background: rgba(64, 158, 255, 0.12); color: var(--color-primary); margin: 4px 0 10px;
}
.avatar-block .role-tag.role-sys_admin { background: rgba(245, 108, 108, 0.15); color: #f56c6c; }
.avatar-block .role-tag.role-prod_operator { background: rgba(19, 206, 102, 0.15); color: #13ce66; }
.avatar-block .role-tag.role-shift_leader { background: rgba(103, 194, 58, 0.15); color: #67c23a; }
.avatar-block .kv { display: flex; align-items: center; justify-content: center; gap: 6px; font-size: 13px; color: var(--text-secondary); margin: 4px 0; }
.section-title { font-size: 15px; font-weight: 600; }
.card-header-row { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.tip { color: var(--text-secondary); font-size: 12px; margin-left: 8px; }
.perm-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.perm-tag { font-family: monospace; font-size: 12px; }
</style>
