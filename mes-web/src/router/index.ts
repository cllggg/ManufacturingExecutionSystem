import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import Layout from '@/components/layout/Layout.vue'
import { userStore } from '@/store/user'

/**
 * 路由 meta 字段：
 *   perm       菜单权限码（取 hasMenu 判断，匹配 perm 或 perm:view）
 *   title      中文标题
 *   titleEn    英文标题
 *   icon       Element Plus 图标名
 *   hidden     true 不在菜单显示
 *   keepAlive  true 缓存页面
 */
const routes: RouteRecordRaw[] = [
  { path: '/404', name: 'NotFound', component: () => import('@/views/system/ErrorPage.vue'), props: { type: '404' } },
  { path: '/403', name: 'Forbidden', component: () => import('@/views/system/ErrorPage.vue'), props: { type: '403' } },
  { path: '/login', name: 'Login', component: () => import('@/views/system/Login.vue') },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'my',
        name: 'MyWorkbench',
        component: () => import('@/views/system/MyWorkbench.vue'),
        meta: { title: '我的工作台', titleEn: 'My Workbench', icon: 'User' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/system/Profile.vue'),
        meta: { title: '个人中心', titleEn: 'Profile', hidden: true }
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/Dashboard.vue'),
        meta: { title: '生产看板', titleEn: 'Dashboard', icon: 'Monitor', perm: 'dashboard' }
      },
      {
        path: 'work-orders',
        name: 'WorkOrders',
        component: () => import('@/views/workorder/WorkOrderList.vue'),
        meta: { title: '工单管理', titleEn: 'Work Orders', icon: 'Document', perm: 'workOrder' }
      },
      {
        path: 'work-orders/:id',
        name: 'WorkOrderDetail',
        component: () => import('@/views/workorder/WorkOrderDetail.vue'),
        meta: { title: '工单详情', titleEn: 'Work Order Detail', hidden: true, perm: 'workOrder' }
      },
      {
        path: 'reports',
        name: 'ProductionReports',
        component: () => import('@/views/report/ReportList.vue'),
        meta: { title: '生产报工', titleEn: 'Production Reports', icon: 'Edit', perm: 'report' }
      },
      {
        path: 'material-consumption',
        name: 'MaterialConsumption',
        component: () => import('@/views/material/MaterialConsumptionList.vue'),
        meta: { title: '物料消耗', titleEn: 'Material Consumption', icon: 'Box', perm: 'report' }
      },
      {
        path: 'quality',
        name: 'QualityDefects',
        component: () => import('@/views/quality/DefectList.vue'),
        meta: { title: '质量管理', titleEn: 'Quality', icon: 'Warning', perm: 'defect' }
      },
      {
        path: 'exceptions',
        name: 'ExceptionRecords',
        component: () => import('@/views/exception/ExceptionList.vue'),
        meta: { title: '异常管理', titleEn: 'Exceptions', icon: 'AlarmClock', perm: 'exception' }
      },
      {
        path: 'master-data',
        name: 'MasterData',
        component: () => import('@/views/masterdata/MasterData.vue'),
        meta: { title: '基础资料', titleEn: 'Master Data', icon: 'DataBoard', perm: 'master' }
      },
      {
        path: 'trace',
        name: 'Traceability',
        component: () => import('@/views/dashboard/Traceability.vue'),
        meta: { title: '追溯查询', titleEn: 'Traceability', icon: 'Search', perm: 'trace' }
      },
      {
        path: 'equipment-oee',
        name: 'EquipmentOEE',
        component: () => import('@/views/dashboard/EquipmentOEE.vue'),
        meta: { title: '设备 OEE 深钻', titleEn: 'Equipment OEE Drilldown', icon: 'DataAnalysis', perm: 'equipment' }
      },
      {
        path: 'serials',
        name: 'SerialNumberList',
        component: () => import('@/views/serial/SerialNumberList.vue'),
        meta: { title: '序列号管理', titleEn: 'Serial Numbers', icon: 'Postcard', perm: 'serial' }
      },
      {
        path: 'maintenance-plans',
        name: 'MaintenancePlan',
        component: () => import('@/views/equipment/MaintenancePlan.vue'),
        meta: { title: '设备维护计划', titleEn: 'Maintenance Plans', icon: 'Tools', perm: 'equipment' }
      },
      {
        path: 'trace/:workOrderNo',
        name: 'TraceabilityByNo',
        component: () => import('@/views/dashboard/Traceability.vue'),
        meta: { title: '追溯查询', titleEn: 'Traceability', icon: 'Search', hidden: true, perm: 'trace' }
      },
      {
        path: 'recalls',
        name: 'RecallList',
        component: () => import('@/views/recall/RecallList.vue'),
        meta: { title: '批次召回', titleEn: 'Recalls', icon: 'CircleClose', perm: 'recall' }
      },
      {
        path: 'recalls/wizard',
        name: 'RecallWizard',
        component: () => import('@/views/recall/RecallWizard.vue'),
        meta: { title: '批次召回向导', titleEn: 'Recall Wizard', hidden: true, perm: 'recall' }
      },
      {
        path: 'audit',
        name: 'AuditLog',
        component: () => import('@/views/system/AuditLog.vue'),
        meta: { title: '操作审计', titleEn: 'Audit Log', icon: 'Document', perm: 'audit' }
      },
      {
        path: 'system/role',
        name: 'RoleManage',
        component: () => import('@/views/system/RoleManage.vue'),
        meta: { title: '角色权限', titleEn: 'Roles', icon: 'Avatar', perm: 'system:role' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/404' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  }
})

router.beforeEach((to, from, next) => {
  userStore.bootstrap()
  const token = localStorage.getItem('token')

  if (to.name === 'Login') {
    if (token) return next({ name: 'Dashboard' })
    return next()
  }
  if (!token) return next({ name: 'Login', query: { redirect: to.fullPath } })

  // 角色级默认落地页：登录后从 /login 跳到 / 或 /dashboard 时，按 roleCode 智能跳转
  const isLanding = (to.path === '/' || to.path === '/dashboard') &&
                    (from.path === '/' || from.path === '/login')
  if (isLanding) {
    const code = userStore.current?.roleCode
    let target: string | null = null
    if (code === 'PROD_OPERATOR') target = '/my'
    else if (code === 'QC_INSPECTOR') target = '/quality'
    else if (code === 'MAINTAINER') target = '/exceptions'
    if (target) return next(target)
  }

  // 菜单权限校验（无 perm 字段不限制）
  const perm = (to.meta?.perm as string) || ''
  if (perm && !userStore.hasMenu(perm)) {
    // 没有权限 → 跳转 403（保留 token 和来源信息，便于申请权限时引用）
    return next({ name: 'Forbidden', query: { perm, from: to.fullPath } })
  }
  next()
})

export default router
