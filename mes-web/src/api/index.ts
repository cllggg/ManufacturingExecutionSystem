import http, { type R, type PageResult } from './http'

// ========== Auth ==========
export interface LoginDTO { username: string; password: string }
export interface LoginVO {
  token: string; refreshToken: string; userId: number
  username: string; realName: string; avatar?: string
  roleCode: string; roleName: string
  dataScope: 'all' | 'team' | 'self'
  roles: string[]; permissions: string[]
  employeeId?: number; teamId?: number; lineId?: number; tenantId?: string
}
export const authApi = {
  login: (data: LoginDTO) => http.post<R<LoginVO>>('/auth/login', data)
}

// ========== System Admin (RBAC) ==========
export interface RoleVO {
  id: number; roleCode: string; roleName: string
  description: string; dataScope: string; status: string
}
export interface PermissionNode {
  id: number; permCode: string; permName: string
  parentId: number; type: 'menu' | 'button'; path: string; icon: string
}
export const systemApi = {
  listRoles: () => http.get<R<RoleVO[]>>('/system/roles'),
  createRole: (data: any) => http.post<R<void>>('/system/roles', data),
  updateRole: (id: number, data: any) => http.put<R<void>>(`/system/roles/${id}`, data),
  deleteRole: (id: number) => http.delete<R<void>>(`/system/roles/${id}`),

  listPermissions: () => http.get<R<PermissionNode[]>>('/system/permissions'),

  getUserRoles: (userId: number) => http.get<R<number[]>>(`/system/users/${userId}/roles`),
  setUserRoles: (userId: number, roleIds: number[]) => http.put<R<void>>(`/system/users/${userId}/roles`, { roleIds }),

  getRolePermissions: (roleId: number) => http.get<R<number[]>>(`/system/roles/${roleId}/permissions`),
  setRolePermissions: (roleId: number, permIds: number[]) => http.put<R<void>>(`/system/roles/${roleId}/permissions`, { roleIds: permIds })
}

// ========== Work Orders ==========
export interface WorkOrderVO {
  id: number; workOrderNo: string; productId: number
  productCode: string; productName: string; planQty: number
  reportedQty: number; goodQty: number; defectQty: number
  lineId: number; lineName: string; teamId: number
  priority: string; status: string; progressPercent: number
  planStartTime: string; planEndTime: string
  actualStartTime: string; actualEndTime: string
  pauseReason: string; cancelReason: string; remark: string; version: number
  createdByName: string; createdTime: string
  /** V3.3 批次号 */
  lotNo?: string
}
export interface WorkOrderCreateDTO {
  productId: number; productCode: string; productName: string
  planQty: number; lineId: number; priority: string
  planStartTime: string; planEndTime: string; remark?: string
  overreportRatio?: number; lotNo?: string
}
export interface WorkOrderUpdateDTO {
  planQty: number; lineId: number; stationId?: number; teamId?: number
  priority: string; planStartTime: string; planEndTime: string
  remark?: string; overreportRatio?: number; version: number
}
export const workOrderApi = {
  page: (params: { pageNo: number; pageSize: number; status?: string; lineId?: number; keyword?: string }) =>
    http.get<R<PageResult<WorkOrderVO>>>('/work-orders', { params }),
  getById: (id: number) => http.get<R<WorkOrderVO>>(`/work-orders/${id}`),
  getByNo: (no: string) => http.get<R<WorkOrderVO>>(`/work-orders/no/${no}`),
  stats: () => http.get<R<Record<string, number>>>('/work-orders/stats'),
  create: (data: WorkOrderCreateDTO) => http.post<R<WorkOrderVO>>('/work-orders', data),
  update: (id: number, data: WorkOrderUpdateDTO) => http.put<R<WorkOrderVO>>(`/work-orders/${id}`, data),
  release: (id: number) => http.put<R<WorkOrderVO>>(`/work-orders/${id}/release`),
  start: (id: number) => http.put<R<WorkOrderVO>>(`/work-orders/${id}/start`),
  pause: (id: number, reason: string) => http.put<R<WorkOrderVO>>(`/work-orders/${id}/pause`, null, { params: { reason } }),
  resume: (id: number) => http.put<R<WorkOrderVO>>(`/work-orders/${id}/resume`),
  complete: (id: number) => http.put<R<WorkOrderVO>>(`/work-orders/${id}/complete`),
  close: (id: number) => http.put<R<WorkOrderVO>>(`/work-orders/${id}/close`),
  cancel: (id: number, reason: string) => http.put<R<WorkOrderVO>>(`/work-orders/${id}/cancel`, null, { params: { reason } })
}

// ========== Reports ==========
export interface ReportVO {
  id: number; reportNo: string; workOrderId: number
  workOrderNo: string; employeeId: number; employeeName: string
  reportQty: number; goodQty: number; defectQty: number
  reportTime: string; remark: string; createdTime: string
  /** V3.3 幂等键(断网重试用) */
  idempotencyKey?: string
  /** V3.3 批次号 */
  lotNo?: string
}
export interface ReportCreateDTO {
  workOrderId: number; employeeId?: number; reportQty: number
  goodQty: number; defectQty: number; lineId: number; remark?: string
  /** V3.3 幂等键(前端生成 UUID,30 分钟内同 key 仅入库一次) */
  idempotencyKey?: string
  /** V3.3 批次号(留空则取工单 lotNo) */
  lotNo?: string
}
export const reportApi = {
  page: (params: { pageNo: number; pageSize: number; workOrderId?: number }) =>
    http.get<R<PageResult<ReportVO>>>('/reports', { params }),
  submit: (data: ReportCreateDTO) => http.post<R<ReportVO>>('/reports', data),
  delete: (id: number) => http.delete<R<void>>(`/reports/${id}`)
}

// ========== Defects ==========
export interface DefectVO {
  id: number; defectRecordNo: string; workOrderId: number
  defectCodeId: number; defectQty: number
  responsibilityType: string; disposition: string; reasonDesc: string
  createdTime: string
}
export interface DefectCreateDTO {
  workOrderId: number; reportId?: number; defectCodeId: number
  defectQty: number; responsibilityType: string; disposition: string; reasonDesc?: string
  severity?: string; lotNo?: string
  reworkStatus?: string; reworkBy?: number; reworkTime?: string; reworkResult?: string
}
export const defectApi = {
  page: (params: { pageNo: number; pageSize: number; workOrderId?: number }) =>
    http.get<R<PageResult<DefectVO>>>('/defects', { params }),
  create: (data: DefectCreateDTO) => http.post<R<DefectVO>>('/defects', data),
  /** V3.3 返工闭环:复检 */
  closeRework: (id: number, status: string, result?: string) =>
    http.put<R<DefectVO>>(`/defects/${id}/rework`, null, { params: { status, result } }),
  top: (topN?: number) => http.get<R<any[]>>('/defects/top', { params: { topN: topN || 10 } }),
  /** 全量聚合统计（不随分页变化），供列表页 KPI 卡片使用 */
  stats: (params?: { keyword?: string; responsibilityType?: string; disposition?: string; startDate?: string; endDate?: string }) =>
    http.get<R<{ totalCount: number; totalDefectQty: number; reworkCount: number; scrapCount: number }>>('/defects/stats', { params })
}

// ========== Exceptions ==========
export interface ExceptionVO {
  id: number; exceptionNo: string; exceptionTypeId: number
  exceptionLevel: string; workOrderId: number; description: string
  status: string; reportedTime: string; assignedTo: number; timeoutAt: string
  /** V3.3 当前等级(随升级变化) */
  currentLevel?: string
  /** V3.3 已升级次数 */
  escalateCount?: number
  /** V3.3 最近升级时间 */
  lastEscalateTime?: string
  /** V3.3 根因分类 */
  rootCause?: string
  /** V3.3 影响停机时长(分钟) */
  impactDowntimeMinutes?: number
  /** V3.3 影响数量 */
  impactQty?: number
}
export interface ExceptionCreateDTO {
  exceptionTypeId: number; workOrderId?: number; lineId?: number
  description: string; isPausedWorkOrder?: boolean
  rootCause?: string; impactDowntimeMinutes?: number; impactQty?: number
}
export const exceptionApi = {
  page: (params: { pageNo: number; pageSize: number; status?: string }) =>
    http.get<R<PageResult<ExceptionVO>>>('/exceptions', { params }),
  create: (data: ExceptionCreateDTO) => http.post<R<ExceptionVO>>('/exceptions', data),
  accept: (id: number) => http.put<R<ExceptionVO>>(`/exceptions/${id}/accept`),
  process: (id: number, result: string) => http.put<R<ExceptionVO>>(`/exceptions/${id}/process`, null, { params: { result } }),
  close: (id: number) => http.put<R<ExceptionVO>>(`/exceptions/${id}/close`),
  /** V3.3 手动升级异常(L1->L2->L3->L4) */
  escalate: (id: number) => http.put<R<boolean>>(`/exceptions/${id}/escalate`)
}

// ========== Master Data ==========
export interface ProductVO { id: number; code: string; name: string; spec: string; unit: string; status: string }
export interface LineVO { id: number; code: string; name: string; status: string }
export interface DefectCodeVO { id: number; code: string; name: string; category: string }
export interface ExceptionTypeVO { id: number; code: string; name: string; level: string; timeoutMinutes: number }
export interface TeamVO { id: number; code: string; name: string; lineId: number }
export interface EmployeeVO { id: number; code: string; name: string; teamId: number }
export interface EquipmentVO { id: number; code: string; name: string; lineId: number; status: string }
export const masterDataApi = {
  products: (params?: { pageNo?: number; pageSize?: number; keyword?: string }) =>
    http.get<R<PageResult<ProductVO>>>('/master-data/products', { params }),
  createProduct: (data: any) => http.post<R<void>>('/master-data/products', data),
  updateProduct: (id: number, data: any) => http.put<R<void>>(`/master-data/products/${id}`, data),
  deleteProduct: (id: number) => http.delete<R<void>>(`/master-data/products/${id}`),

  operations: (params?: { pageNo?: number; pageSize?: number; keyword?: string }) =>
    http.get<R<PageResult<any>>>('/master-data/operations', { params }),
  createOperation: (data: any) => http.post<R<void>>('/master-data/operations', data),
  updateOperation: (id: number, data: any) => http.put<R<void>>(`/master-data/operations/${id}`, data),
  deleteOperation: (id: number) => http.delete<R<void>>(`/master-data/operations/${id}`),

  lines: () => http.get<R<LineVO[]>>('/master-data/lines'),
  linesWithStatus: () => http.get<R<any[]>>('/master-data/lines/with-status'),
  createLine: (data: any) => http.post<R<void>>('/master-data/lines', data),
  updateLine: (id: number, data: any) => http.put<R<void>>(`/master-data/lines/${id}`, data),
  deleteLine: (id: number) => http.delete<R<void>>(`/master-data/lines/${id}`),

  defectCodes: () => http.get<R<DefectCodeVO[]>>('/master-data/defect-codes'),
  createDefectCode: (data: any) => http.post<R<void>>('/master-data/defect-codes', data),
  updateDefectCode: (id: number, data: any) => http.put<R<void>>(`/master-data/defect-codes/${id}`, data),
  deleteDefectCode: (id: number) => http.delete<R<void>>(`/master-data/defect-codes/${id}`),

  exceptionTypes: () => http.get<R<ExceptionTypeVO[]>>('/master-data/exception-types'),
  teams: () => http.get<R<TeamVO[]>>('/master-data/teams'),

  employees: () => http.get<R<EmployeeVO[]>>('/master-data/employees'),
  createEmployee: (data: any) => http.post<R<void>>('/master-data/employees', data),
  updateEmployee: (id: number, data: any) => http.put<R<void>>(`/master-data/employees/${id}`, data),
  deleteEmployee: (id: number) => http.delete<R<void>>(`/master-data/employees/${id}`),

  equipment: () => http.get<R<EquipmentVO[]>>('/master-data/equipment'),
  createEquipment: (data: any) => http.post<R<void>>('/master-data/equipment', data),
  updateEquipment: (id: number, data: any) => http.put<R<void>>(`/master-data/equipment/${id}`, data),
  deleteEquipment: (id: number) => http.delete<R<void>>(`/master-data/equipment/${id}`)
}

// ========== Dashboard ==========
export const dashboardApi = {
  production: () => http.get<R<any>>('/dashboard/production'),
  quality: () => http.get<R<any>>('/dashboard/quality'),
  exception: () => http.get<R<any>>('/dashboard/exception'),
  lineStatus: () => http.get<R<any[]>>('/dashboard/line-status'),
  // 趋势/排行/分布（后端可后续实装，前端有兜底演示数据）
  productionTrend: (days: number = 7) => http.get<R<any[]>>('/dashboard/production-trend', { params: { days } }),
  defectTop: (limit: number = 5) => http.get<R<any[]>>('/dashboard/defect-top', { params: { limit } }),
  lineUtilization: () => http.get<R<any[]>>('/dashboard/line-utilization'),
  exceptionByLevel: () => http.get<R<any>>('/dashboard/exception-by-level')
}

// ========== Traceability ==========
export const traceabilityApi = {
  chain: (workOrderNo: string) => http.get<R<any>>(`/traceability/${workOrderNo}`),
  // 反向追溯：序列号 → 工单 → 报工/不良/异常
  bySerial: (serialNo: string) => http.get<R<any>>(`/traceability/serial/${serialNo}`),
  // 产品维度追溯：产品 → 历史工单列表
  byProduct: (productId: number) => http.get<R<any[]>>(`/traceability/product/${productId}`)
}

// ========== 操作审计日志 ==========
export interface AuditLogVO {
  id: number
  module: string         // 工单 / 报工 / 质量 / 异常 / 主数据 / 看板
  action: string         // CREATE / UPDATE / DELETE / RELEASE / START ...
  targetType: string     // 实体类型
  targetId: string|number
  targetNo: string       // 业务编号（工单号等）
  operatorId: number
  operatorName: string
  ip: string
  costMs: number
  status: 'SUCCESS' | 'FAIL'
  errorMsg?: string
  detail?: string        // 差异 JSON
  createdTime: string
}
export const auditApi = {
  page: (params: any) => http.get<R<{ records: AuditLogVO[]; total: number }>>('/audit-logs', { params }),
  detail: (id: number) => http.get<R<AuditLogVO>>(`/audit-logs/${id}`),
  /**
   * 全量聚合统计（不随分页变化），供 KPI 卡片 + 快捷筛选 + 模块分布使用
   * 返回 todayTotal / successTotal / failTotal / activeOperators / topOperators(数组) / moduleDist(数组)
   */
  stats: (params?: { module?: string; action?: string; operatorName?: string; status?: string; keyword?: string; startTime?: string; endTime?: string }) =>
    http.get<R<{
      todayTotal: number
      successTotal: number
      failTotal: number
      activeOperators: number
      topOperators: { name: string; count: number }[]
      moduleDist: { module: string; count: number }[]
    }>>('/audit-logs/stats', { params })
}

// ========== Recall (V3.4 批次追溯与召回) ==========
export interface LotTraceSummaryVO {
  workOrderCount: number
  reportCount: number
  defectCount: number
  exceptionCount: number
  totalReportedQty: number
  totalGoodQty: number
  totalDefectQty: number
  totalImpactQty: number
}
export interface LotTraceWorkOrderItem {
  id: number; workOrderNo: string; productCode: string; productName: string
  lineName: string; planQty: number; reportedQty: number; status: string; priority: string
}
export interface LotTraceReportItem {
  id: number; reportNo: string; workOrderId: number; workOrderNo: string; productName: string
  employeeName: string; reportQty: number; goodQty: number; defectQty: number; reportTime: string
}
export interface LotTraceDefectItem {
  id: number; defectRecordNo: string; defectCode: string; defectName: string
  workOrderId: number; workOrderNo: string; defectQty: number
  severity: string; disposition: string; reworkStatus: string; createdTime: string
}
export interface LotTraceExceptionItem {
  id: number; exceptionNo: string; exceptionType: string
  exceptionLevel: string; currentLevel: string
  workOrderId: number; workOrderNo: string
  status: string; rootCause: string; description: string; reportedTime: string
}
export interface LotTraceVO {
  lotNo: string
  summary: LotTraceSummaryVO
  workOrders: LotTraceWorkOrderItem[]
  reports: LotTraceReportItem[]
  defects: LotTraceDefectItem[]
  exceptions: LotTraceExceptionItem[]
}
export interface RecallRecordVO {
  id: number; recallNo: string; lotNo: string
  status: string; level: string
  reason: string; reasonType: string
  initiatorId: number; initiatorName: string
  ownerId: number; ownerName: string
  notifyScope: string
  totalWorkOrders: number; totalReports: number; totalDefects: number; totalExceptions: number
  totalImpactQty: number
  planCompleteTime: string; actualCompleteTime: string
  resultNote: string
  createdTime: string; updatedTime: string
}
export interface RecallItemVO {
  id: number; recallId: number
  itemType: string; itemId: number
  refNo: string; lotNo: string
  snapshotQty: number; snapshotStatus: string
  snapshotMeta: string
  included: number; handleStatus: string
  handleNote: string; handleTime: string; handledBy: number
}
export interface RecallDetailVO {
  record: RecallRecordVO
  items: RecallItemVO[]
  progress: { total: number; pending: number; inProgress: number; handled: number; skipped: number; completionRate: number }
}
export interface RecallCreateDTO {
  lotNo: string
  level: string  // urgent/high/normal
  reason: string
  reasonType?: string  // customer_complaint/quality_risk/regulatory/supplier
  ownerId?: number; ownerName?: string
  notifyScope?: string
  planCompleteTime?: string
  items?: { itemType: string; itemId: number; included?: boolean }[]
}
export const recallApi = {
  /** 批次追溯(纯查询, 4-7 列表 + 汇总) */
  trace: (lotNo: string) => http.post<R<LotTraceVO>>('/recalls/trace', null, { params: { lotNo } }),
  /** 创建召回单 */
  create: (data: RecallCreateDTO) => http.post<R<RecallRecordVO>>('/recalls', data),
  /** 召回单列表 */
  page: (params: { pageNo: number; pageSize: number; status?: string; level?: string; lotNo?: string }) =>
    http.get<R<PageResult<RecallRecordVO>>>('/recalls', { params }),
  /** 召回单详情(明细+进度) */
  detail: (id: number) => http.get<R<RecallDetailVO>>(`/recalls/${id}`),
  /** 状态推进 */
  updateStatus: (id: number, status: string, resultNote?: string) =>
    http.put<R<RecallRecordVO>>(`/recalls/${id}/status`, null, { params: { status, resultNote } })
}