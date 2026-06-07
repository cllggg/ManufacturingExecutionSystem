<template>
  <div class="my-workbench">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="bilingual-title lg">
        <span class="divider" />
        <span class="zh">我的工作台</span>
        <span class="en">My Workbench</span>
      </div>
      <p class="page-desc">操作工视角：今天我该做什么？我已做了什么？我要处理什么？</p>
    </div>

    <!-- 个人信息卡 + 快捷入口 -->
    <el-row :gutter="16">
      <el-col :xs="24" :md="8">
        <el-card shadow="hover" class="profile-card stat-card">
          <div class="profile-row">
            <el-avatar :size="56" :icon="'UserFilled'" />
            <div class="profile-meta">
              <div class="name">{{ realName }}</div>
              <div class="role-tag" :class="`role-${roleCode.toLowerCase()}`">{{ roleName }}</div>
              <div class="meta-line">
                <el-icon><Connection /></el-icon>
                <span>{{ teamName }} · {{ lineName }}</span>
              </div>
            </div>
          </div>
          <el-divider style="margin: 12px 0;" />
          <div class="quick-grid">
            <div class="quick-item highlight" @click="scanOpen = true">
              <el-icon class="qi-icon" color="#67c23a"><Camera /></el-icon>
              <div class="qi-title">扫码报工</div>
              <div class="qi-sub">首选 · 一键</div>
              <el-icon class="qi-badge" color="#67c23a"><Star /></el-icon>
            </div>
            <div class="quick-item" v-permission="['report:create']" @click="goReport">
              <el-icon class="qi-icon" color="#409eff"><EditPen /></el-icon>
              <div class="qi-title">去报工</div>
              <div class="qi-sub">手动选择</div>
            </div>
            <div class="quick-item" v-permission="['exception:create']" @click="goException">
              <el-icon class="qi-icon" color="#f56c6c"><Warning /></el-icon>
              <div class="qi-title">上报异常</div>
              <div class="qi-sub">一键</div>
            </div>
            <div class="quick-item" @click="goProfile">
              <el-icon class="qi-icon" color="#909399"><Setting /></el-icon>
              <div class="qi-title">个人中心</div>
              <div class="qi-sub">改密 / 主题</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="16">
        <el-row :gutter="12">
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card mini-stat">
              <div class="ms-label">今日我的工单</div>
              <div class="ms-value" style="color:#409eff">{{ stats?.myWorkOrders ?? 0 }}</div>
              <div class="ms-sub">其中生产中 {{ stats?.inProcess ?? 0 }}</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card mini-stat">
              <div class="ms-label">今日我的报工</div>
              <div class="ms-value" style="color:#67c23a">{{ stats?.myReports ?? 0 }}</div>
              <div class="ms-sub">合格 {{ fmtQty(stats?.todayGood) }} / 不良 {{ fmtQty(stats?.todayDefect) }}</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card mini-stat">
              <div class="ms-label">待我处理异常</div>
              <div class="ms-value" style="color:#e6a23c">{{ stats?.pendingExceptions ?? 0 }}</div>
              <div class="ms-sub">超时 {{ stats?.timeoutExceptions ?? 0 }}</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card mini-stat">
              <div class="ms-label">个人良率</div>
              <div class="ms-value" style="color:#13ce66">{{ fmtPercent(myYield) }}</div>
              <div class="ms-sub">近 7 日</div>
            </el-card>
          </el-col>
        </el-row>

        <el-card shadow="hover" class="stat-card progress-card">
            <template #header>
              <div class="card-header-row">
                <span class="section-title">我的工单进度</span>
                <el-tag type="info" size="small" effect="plain" v-if="inProcessWO">
                  当前：{{ inProcessWO.workOrderNo }} · {{ inProcessWO.productName }}
                </el-tag>
              </div>
            </template>
            <el-empty
              v-if="!inProcessWO && myWorkOrders.length === 0 && !loading.wo"
              description="当前没有进行中的工单"
              :image-size="60"
            >
              <template #description>
                <p class="empty-hint">您尚未领取工单，请到工单管理领取任务或联系班组长下发</p>
              </template>
              <el-button type="primary" plain @click="goAllWO">前往工单管理</el-button>
            </el-empty>
            <div v-else-if="!inProcessWO" class="wo-empty-tip">
              <el-icon class="wo-tip-icon"><Document /></el-icon>
              <p>暂未开工，可到工单管理领取</p>
              <el-button text type="primary" size="small" @click="goAllWO">去领取 →</el-button>
            </div>
            <div v-else class="wo-progress">
              <div class="wo-info">
                <span>已报工</span>
                <span class="wo-qty">{{ fmtQty(inProcessWO.reportedQty) }} / {{ fmtQty(inProcessWO.planQty) }}</span>
              </div>
              <el-progress
                :percentage="Math.min(100, inProcessWO.progressPercent || 0)"
                :stroke-width="14"
                :status="(inProcessWO.progressPercent || 0) >= 100 ? 'success' : ''"
              />
              <div class="wo-foot">
                <span><el-icon><Document /></el-icon> 计划开始：{{ formatTime(inProcessWO.planStartTime) }}</span>
                <span><el-icon><AlarmClock /></el-icon> 计划结束：{{ formatTime(inProcessWO.planEndTime) }}</span>
              </div>
            </div>
          </el-card>
      </el-col>
    </el-row>

    <!-- 详情三列 -->
    <el-row :gutter="16" class="mt-16">
      <!-- 我的工单 -->
      <el-col :xs="24" :lg="14">
        <el-card shadow="hover" class="stat-card">
          <template #header>
            <div class="card-header-row">
              <span class="section-title">我的工单</span>
              <el-button text type="primary" size="small" @click="goAllWO">查看全部 →</el-button>
            </div>
          </template>
          <el-table :data="myWorkOrders" v-loading="loading.wo" size="default" empty-text="暂无我的工单">
            <el-table-column prop="workOrderNo" label="工单号" width="170" />
            <el-table-column prop="productName" label="产品" min-width="120" show-overflow-tooltip />
            <el-table-column label="进度" width="160">
              <template #default="{ row }">
                <el-progress :percentage="Math.min(100, row.progressPercent || 0)" :stroke-width="6" />
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="woStatusTag(row.status)" size="small" effect="dark">{{ woStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="goDetail(row)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 我的报工 / 我的异常 -->
      <el-col :xs="24" :lg="10">
        <el-card shadow="hover" class="stat-card">
          <template #header>
            <div class="card-header-row">
              <span class="section-title">最近报工</span>
              <el-button text type="primary" size="small" @click="goAllReports">查看全部 →</el-button>
            </div>
          </template>
          <el-table :data="myReports" v-loading="loading.rp" size="default" empty-text="暂无报工记录">
            <el-table-column prop="reportTime" label="时间" width="140">
              <template #default="{ row }">{{ formatTime(row.reportTime) }}</template>
            </el-table-column>
            <el-table-column prop="workOrderNo" label="工单" width="140" show-overflow-tooltip />
            <el-table-column label="合格/不良" width="100" align="right">
              <template #default="{ row }">
                <span style="color:#67c23a">{{ row.goodQty }}</span> / <span style="color:#f56c6c">{{ row.defectQty }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>

        <el-card shadow="hover" class="stat-card mt-16">
          <template #header>
            <div class="card-header-row">
              <span class="section-title">待我处理异常</span>
              <el-button text type="danger" size="small" @click="goException">去处理 →</el-button>
            </div>
          </template>
          <el-table :data="myExceptions" v-loading="loading.ex" size="default" empty-text="太棒了，没有待办异常 🎉">
            <el-table-column prop="exceptionNo" label="异常单号" width="140" show-overflow-tooltip />
            <el-table-column prop="exceptionLevel" label="等级" width="80" align="center">
              <template #default="{ row }">
                <el-tag :type="levelTag(row.exceptionLevel)" size="small" effect="dark">{{ row.exceptionLevel }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="description" label="描述" min-width="160" show-overflow-tooltip />
            <el-table-column label="操作" width="80" align="center">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="goExceptionRow(row)">处理</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 扫码报工弹窗 -->
    <ScanReportDialog v-model="scanOpen" @success="onScanSuccess" />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { workOrderApi, reportApi, exceptionApi, masterDataApi } from '@/api'
import { userStore } from '@/store/user'
import { fmtQty, fmtPercent } from '@/utils/number-format'
import { Connection, EditPen, Setting, Document, AlarmClock, Warning, Camera, Star, Refresh } from '@element-plus/icons-vue'
import ScanReportDialog from '@/components/ScanReportDialog.vue'

const router = useRouter()
const realName = computed(() => userStore.current?.realName || localStorage.getItem('realName') || '我')
const roleCode = computed(() => userStore.current?.roleCode || '')
const roleName = computed(() => userStore.current?.roleName || '操作工')
const employeeId = computed(() => userStore.current?.employeeId || 0)
const teamId = computed(() => userStore.current?.teamId || 0)
const lineId = computed(() => userStore.current?.lineId || 0)
const teamName = ref('未分配班组')
const lineName = ref('未分配产线')

const loading = reactive({ wo: false, rp: false, ex: false })
const myWorkOrders = ref<any[]>([])
const myReports = ref<any[]>([])
const myExceptions = ref<any[]>([])

const stats = reactive({
  myWorkOrders: 0,
  inProcess: 0,
  myReports: 0,
  todayGood: 0,
  todayDefect: 0,
  pendingExceptions: 0,
  timeoutExceptions: 0
})
const inProcessWO = computed(() => myWorkOrders.value.find(w => w.status === 'in_process') || null)
const myYield = computed(() => {
  const g = stats.todayGood, d = stats.todayDefect
  return (g + d) > 0 ? g / (g + d) : 0
})

const formatTime = (s?: string) => s ? new Date(s).toLocaleString('zh-CN', { hour12: false }) : '-'

const woStatusTag = (s: string) => ({ released: 'info', in_process: 'primary', paused: 'warning', completed: 'success', closed: 'info', cancelled: 'danger', draft: '' } as any)[s] || ''
const woStatusText = (s: string) => ({ released: '已下发', in_process: '生产中', paused: '已暂停', completed: '已完工', closed: '已关闭', cancelled: '已取消', draft: '草稿' } as any)[s] || s
const levelTag = (lv: string) => ({ L1: 'info', L2: '', L3: 'warning', L4: 'danger' } as any)[lv] || ''

const fetchMaster = async () => {
  try {
    const lines: any = await masterDataApi.lines().then((r: any) => r.data.data).catch(() => [])
    const teams: any = await masterDataApi.teams().then((r: any) => r.data.data).catch(() => [])
    const ln = lines.find((l: any) => l.id === lineId.value)
    const tm = teams.find((t: any) => t.id === teamId.value)
    if (ln) lineName.value = ln.name
    if (tm) teamName.value = tm.name
  } catch { /* ignore */ }
}

const fetchAll = async () => {
  loading.wo = true; loading.rp = true; loading.ex = true
  // 我的工单：按 lineId/teamId 过滤（生产中最有可能被分给我所在的产线；若无数据再回退）
  try {
    const params: any = { pageNo: 1, pageSize: 10 }
    if (lineId.value) params.lineId = lineId.value
    const r: any = await workOrderApi.page(params)
    myWorkOrders.value = r.data.data.records || []
    stats.myWorkOrders = r.data.data.total || 0
    stats.inProcess = myWorkOrders.value.filter((w: any) => w.status === 'in_process').length
  } catch {
    myWorkOrders.value = []
  } finally { loading.wo = false }

  // 我的报工：按 employeeId 过滤
  try {
    const params: any = { pageNo: 1, pageSize: 10 }
    if (employeeId.value) params.employeeId = employeeId.value
    const r: any = await reportApi.page(params)
    myReports.value = r.data.data.records || []
    stats.myReports = r.data.data.total || 0
    const today = new Date().toDateString()
    stats.todayGood = myReports.value.filter((x: any) => new Date(x.reportTime).toDateString() === today).reduce((s: number, x: any) => s + (x.goodQty || 0), 0)
    stats.todayDefect = myReports.value.filter((x: any) => new Date(x.reportTime).toDateString() === today).reduce((s: number, x: any) => s + (x.defectQty || 0), 0)
  } catch {
    myReports.value = []
  } finally { loading.rp = false }

  // 待我处理异常：assignee = me, status = pending/accepted
  try {
    const r: any = await exceptionApi.page({ pageNo: 1, pageSize: 10, status: 'pending' })
    const all = r.data.data.records || []
    myExceptions.value = employeeId.value ? all.filter((e: any) => e.assignedTo === employeeId.value) : all
    stats.pendingExceptions = myExceptions.value.length
    stats.timeoutExceptions = myExceptions.value.filter((e: any) => e.timeoutAt && new Date(e.timeoutAt) < new Date()).length
  } catch {
    myExceptions.value = []
  } finally { loading.ex = false }
}

const goReport = () => router.push('/reports')
const goException = () => router.push('/exceptions')
const goAllWO = () => router.push('/work-orders')
const goAllReports = () => router.push('/reports')
const goProfile = () => router.push('/profile')
const goDetail = (row: any) => router.push(`/work-orders/${row.id}`)
const goExceptionRow = (row: any) => router.push(`/exceptions?focus=${row.id}`)

// 扫码报工
const scanOpen = ref(false)
const onScanSuccess = () => {
  ElMessage.success('报工成功，统计数据已刷新')
  fetchAll()
}

let unsubscribeScope: (() => void) | null = null
onMounted(() => {
  fetchMaster()
  fetchAll()
  const handler = () => fetchAll()
  window.addEventListener('mes:scope-change', handler)
  unsubscribeScope = () => window.removeEventListener('mes:scope-change', handler)
})
onUnmounted(() => { unsubscribeScope?.() })
</script>

<style scoped>
.my-workbench { padding: 0; }
.profile-card { height: 100%; }
.profile-row { display: flex; align-items: center; gap: 14px; }
.profile-meta { flex: 1; }
.profile-meta .name { font-size: 18px; font-weight: 700; }
.profile-meta .role-tag {
  display: inline-block; font-size: 11px; padding: 1px 8px; border-radius: 8px;
  background: rgba(64, 158, 255, 0.12); color: var(--color-primary);
  margin: 4px 0;
}
.profile-meta .role-tag.role-sys_admin { background: rgba(245, 108, 108, 0.15); color: #f56c6c; }
.profile-meta .role-tag.role-prod_operator { background: rgba(19, 206, 102, 0.15); color: #13ce66; }
.profile-meta .role-tag.role-shift_leader { background: rgba(103, 194, 58, 0.15); color: #67c23a; }
.profile-meta .meta-line { font-size: 13px; color: var(--text-secondary); display: flex; align-items: center; gap: 4px; }
.quick-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 8px; }
.quick-item {
  border: 1px solid var(--border-color, #ebeef5);
  border-radius: 8px;
  padding: 12px 8px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
}
.quick-item:hover { transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.06); border-color: var(--color-primary); }
.quick-item.highlight {
  background: linear-gradient(135deg, #ecf5ff 0%, #f0f9ff 100%);
  border-color: #67c23a;
  position: relative;
  box-shadow: 0 2px 8px rgba(103,194,58,.15);
}
.quick-item.highlight .qi-badge {
  position: absolute;
  top: 4px;
  right: 6px;
  font-size: 14px;
  filter: drop-shadow(0 0 4px rgba(103, 194, 58, 0.6));
  animation: twinkle 1.4s ease-in-out infinite;
}
@keyframes twinkle {
  0%, 100% { opacity: 0.4; transform: scale(0.85); }
  50% { opacity: 1; transform: scale(1.05); }
}
.qi-icon { font-size: 22px; margin-bottom: 4px; }
.qi-title { font-size: 13px; font-weight: 600; }
.qi-sub { font-size: 11px; color: var(--text-secondary); margin-top: 2px; }
.mini-stat { text-align: center; }
.mini-stat .ms-label { font-size: 13px; color: var(--text-secondary); }
.mini-stat .ms-value { font-size: 28px; font-weight: 700; margin: 6px 0; }
.mini-stat .ms-sub { font-size: 12px; color: var(--text-secondary); }
.progress-card { margin-top: 16px; }
.wo-progress { padding: 4px 0; }
.wo-empty-tip {
  text-align: center;
  padding: 24px 0 8px;
  color: var(--text-secondary);
}
.wo-empty-tip .wo-tip-icon {
  font-size: 36px;
  color: var(--text-placeholder);
  margin-bottom: 6px;
}
.wo-empty-tip p { font-size: 13px; margin: 0 0 8px; }
.empty-hint { font-size: 12px; color: var(--text-secondary); margin: 4px 0 0; }
.wo-info { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 6px; }
.wo-qty { font-weight: 700; color: var(--color-primary); }
.wo-foot { display: flex; justify-content: space-between; font-size: 12px; color: var(--text-secondary); margin-top: 8px; }
.wo-foot span { display: flex; align-items: center; gap: 4px; }
.card-header-row { display: flex; align-items: center; justify-content: space-between; }
.section-title { font-size: 15px; font-weight: 600; }
</style>
