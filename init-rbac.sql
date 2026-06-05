-- ============================================================
-- MES System - RBAC 种子数据
-- 8 个核心角色 / 60+ 权限点 / 8 个示例账号（密码统一 admin/123456）
-- 默认明文 hash 由 AuthService 初始化时检测：若密码等于占位符
--   "BOOTSTRAP_PWD" 则用 BCrypt 替换为 admin123。
-- 实际生产请在登录后立即修改默认密码。
-- ============================================================

-- -----------------------------
-- 1) 角色（data_scope 行级权限：all / team / self）
-- -----------------------------
INSERT INTO sys_role (role_code, role_name, description, data_scope) VALUES
  ('PROD_OPERATOR',   '生产操作工', '现场工人：扫码报工、登记不良', 'self'),
  ('SHIFT_LEADER',    '班组长',     '派工、本班进度、本班异常',      'team'),
  ('QC_INSPECTOR',    '质检员',     '不良登记、处置判定、SPC',       'all'),
  ('PROCESS_ENGINEER','工艺工程师', '工艺路线、不良代码、参数维护',  'all'),
  ('MAINTENANCE',     '设备维修',   '异常受理、维修执行',            'all'),
  ('PLAN_PLANNER',    '计划员',     '工单创建/下发/优先级/关闭',     'all'),
  ('PROD_MANAGER',    '生产主管',   '看板、审批、SLA 升级、统计',    'all'),
  ('SYS_ADMIN',       '系统管理员', '用户/角色/权限/主数据/审计',    'all')
ON CONFLICT (role_code) DO NOTHING;

-- -----------------------------
-- 2) 权限点（菜单 + 按钮）
-- 资源(resource):action
-- -----------------------------
INSERT INTO sys_permission (perm_code, perm_name, parent_id, type, path, component, icon, sort_order) VALUES
-- 看板
  ('dashboard',           '生产看板',     NULL, 'menu', '/dashboard',    'views/dashboard/Dashboard.vue', 'Monitor', 1),
  ('dashboard:view',      '查看看板',     (SELECT id FROM sys_permission WHERE perm_code='dashboard'), 'button', NULL, NULL, NULL, 1),
-- 工单
  ('workOrder',           '工单管理',     NULL, 'menu', '/work-orders',  'views/workorder/WorkOrderList.vue', 'Document', 2),
  ('workOrder:view',      '查看工单',     (SELECT id FROM sys_permission WHERE perm_code='workOrder'), 'button', NULL, NULL, NULL, 1),
  ('workOrder:create',    '创建工单',     (SELECT id FROM sys_permission WHERE perm_code='workOrder'), 'button', NULL, NULL, NULL, 2),
  ('workOrder:release',   '下发工单',     (SELECT id FROM sys_permission WHERE perm_code='workOrder'), 'button', NULL, NULL, NULL, 3),
  ('workOrder:update',    '编辑工单',     (SELECT id FROM sys_permission WHERE perm_code='workOrder'), 'button', NULL, NULL, NULL, 4),
  ('workOrder:close',     '关闭工单',     (SELECT id FROM sys_permission WHERE perm_code='workOrder'), 'button', NULL, NULL, NULL, 5),
  ('workOrder:delete',    '删除工单',     (SELECT id FROM sys_permission WHERE perm_code='workOrder'), 'button', NULL, NULL, NULL, 6),
-- 报工
  ('report',              '生产报工',     NULL, 'menu', '/reports',      'views/report/ReportList.vue', 'Edit', 3),
  ('report:view',         '查看报工',     (SELECT id FROM sys_permission WHERE perm_code='report'), 'button', NULL, NULL, NULL, 1),
  ('report:create',       '提交报工',     (SELECT id FROM sys_permission WHERE perm_code='report'), 'button', NULL, NULL, NULL, 2),
  ('report:revoke',       '撤销报工',     (SELECT id FROM sys_permission WHERE perm_code='report'), 'button', NULL, NULL, NULL, 3),
-- 质量
  ('quality',             '质量管理',     NULL, 'menu', '/quality',      'views/quality/DefectList.vue', 'Warning', 4),
  ('quality:view',        '查看质量',     (SELECT id FROM sys_permission WHERE perm_code='quality'), 'button', NULL, NULL, NULL, 1),
  ('quality:create',      '登记不良',     (SELECT id FROM sys_permission WHERE perm_code='quality'), 'button', NULL, NULL, NULL, 2),
  ('quality:disposition', '不良处置',     (SELECT id FROM sys_permission WHERE perm_code='quality'), 'button', NULL, NULL, NULL, 3),
-- 异常
  ('exception',           '异常管理',     NULL, 'menu', '/exceptions',   'views/exception/ExceptionList.vue', 'AlarmClock', 5),
  ('exception:view',      '查看异常',     (SELECT id FROM sys_permission WHERE perm_code='exception'), 'button', NULL, NULL, NULL, 1),
  ('exception:create',    '登记异常',     (SELECT id FROM sys_permission WHERE perm_code='exception'), 'button', NULL, NULL, NULL, 2),
  ('exception:accept',    '受理异常',     (SELECT id FROM sys_permission WHERE perm_code='exception'), 'button', NULL, NULL, NULL, 3),
  ('exception:process',   '处理异常',     (SELECT id FROM sys_permission WHERE perm_code='exception'), 'button', NULL, NULL, NULL, 4),
  ('exception:close',     '关闭异常',     (SELECT id FROM sys_permission WHERE perm_code='exception'), 'button', NULL, NULL, NULL, 5),
-- 主数据
  ('masterData',          '基础资料',     NULL, 'menu', '/master-data',  'views/masterdata/MasterData.vue', 'DataBoard', 6),
  ('masterData:view',     '查看主数据',   (SELECT id FROM sys_permission WHERE perm_code='masterData'), 'button', NULL, NULL, NULL, 1),
  ('masterData:edit',     '维护主数据',   (SELECT id FROM sys_permission WHERE perm_code='masterData'), 'button', NULL, NULL, NULL, 2),
-- 工艺
  ('routing',             '工艺路线',     NULL, 'menu', NULL, NULL, 'Connection', 7),
  ('routing:view',        '查看工艺',     (SELECT id FROM sys_permission WHERE perm_code='routing'), 'button', NULL, NULL, NULL, 1),
  ('routing:edit',        '维护工艺',     (SELECT id FROM sys_permission WHERE perm_code='routing'), 'button', NULL, NULL, NULL, 2),
  ('defectCode',          '不良代码',     NULL, 'menu', NULL, NULL, 'PriceTag', 8),
  ('defectCode:view',     '查看代码',     (SELECT id FROM sys_permission WHERE perm_code='defectCode'), 'button', NULL, NULL, NULL, 1),
  ('defectCode:edit',     '维护代码',     (SELECT id FROM sys_permission WHERE perm_code='defectCode'), 'button', NULL, NULL, NULL, 2),
-- 追溯
  ('trace',               '追溯查询',     NULL, 'menu', '/trace',        'views/dashboard/Traceability.vue', 'Search', 9),
  ('trace:view',          '追溯查询',     (SELECT id FROM sys_permission WHERE perm_code='trace'), 'button', NULL, NULL, NULL, 1),
-- 审计
  ('audit',               '操作审计',     NULL, 'menu', '/audit',        'views/system/AuditLog.vue', 'Document', 10),
  ('audit:view',          '查看审计',     (SELECT id FROM sys_permission WHERE perm_code='audit'), 'button', NULL, NULL, NULL, 1),
  ('audit:export',        '导出审计',     (SELECT id FROM sys_permission WHERE perm_code='audit'), 'button', NULL, NULL, NULL, 2),
-- 个人中心
  ('myWorkbench',         '我的工作台',   NULL, 'menu', '/my',           'views/system/MyWorkbench.vue', 'User', 0),
  ('myWorkbench:view',    '我的工作台',   (SELECT id FROM sys_permission WHERE perm_code='myWorkbench'), 'button', NULL, NULL, NULL, 1),
-- 系统管理
  ('system',              '系统管理',     NULL, 'menu', NULL, NULL, 'Setting', 99),
  ('user',                '用户管理',     (SELECT id FROM sys_permission WHERE perm_code='system'), 'menu', NULL, NULL, 'UserFilled', 1),
  ('user:view',           '查看用户',     (SELECT id FROM sys_permission WHERE perm_code='user'), 'button', NULL, NULL, NULL, 1),
  ('user:edit',           '编辑用户',     (SELECT id FROM sys_permission WHERE perm_code='user'), 'button', NULL, NULL, NULL, 2),
  ('role',                '角色管理',     (SELECT id FROM sys_permission WHERE perm_code='system'), 'menu', NULL, NULL, 'Avatar', 2),
  ('role:view',           '查看角色',     (SELECT id FROM sys_permission WHERE perm_code='role'), 'button', NULL, NULL, NULL, 1),
  ('role:edit',           '编辑角色',     (SELECT id FROM sys_permission WHERE perm_code='role'), 'button', NULL, NULL, NULL, 2)
ON CONFLICT (perm_code) DO NOTHING;

-- -----------------------------
-- 3) 角色-权限 绑定
-- -----------------------------
DO $$
DECLARE
  r_id BIGINT;
  p_id BIGINT;
  perms TEXT[];
  r RECORD;
  perm TEXT;
BEGIN
  FOR r IN SELECT id, role_code FROM sys_role LOOP
    CASE r.role_code
      WHEN 'SYS_ADMIN' THEN
        perms := ARRAY['*:*:*'];
      WHEN 'PROD_MANAGER' THEN
        perms := ARRAY['dashboard','dashboard:view','workOrder','workOrder:view','workOrder:release','workOrder:close',
                        'report','report:view','quality','quality:view','exception','exception:view','exception:accept','exception:process','exception:close',
                        'masterData','masterData:view','routing','routing:view','defectCode','defectCode:view',
                        'trace','trace:view','audit','audit:view','audit:export','myWorkbench','myWorkbench:view'];
      WHEN 'PLAN_PLANNER' THEN
        perms := ARRAY['dashboard','dashboard:view','workOrder','workOrder:view','workOrder:create','workOrder:release','workOrder:update','workOrder:close',
                        'report','report:view','report:revoke','masterData','masterData:view','routing','routing:view',
                        'trace','trace:view','myWorkbench','myWorkbench:view'];
      WHEN 'SHIFT_LEADER' THEN
        perms := ARRAY['dashboard','dashboard:view','workOrder','workOrder:view','workOrder:update',
                        'report','report:view','report:create','report:revoke',
                        'quality','quality:view','exception','exception:view','exception:create','exception:accept','exception:process','exception:close',
                        'masterData','masterData:view','trace','trace:view','myWorkbench','myWorkbench:view'];
      WHEN 'QC_INSPECTOR' THEN
        perms := ARRAY['dashboard','dashboard:view','workOrder','workOrder:view',
                        'report','report:view','quality','quality:view','quality:create','quality:disposition',
                        'exception','exception:view','exception:create','masterData','masterData:view',
                        'defectCode','defectCode:view','trace','trace:view','myWorkbench','myWorkbench:view'];
      WHEN 'PROCESS_ENGINEER' THEN
        perms := ARRAY['dashboard','dashboard:view','workOrder','workOrder:view',
                        'report','report:view','quality','quality:view','masterData','masterData:view','masterData:edit',
                        'routing','routing:view','routing:edit','defectCode','defectCode:view','defectCode:edit',
                        'trace','trace:view','myWorkbench','myWorkbench:view'];
      WHEN 'MAINTENANCE' THEN
        perms := ARRAY['dashboard','dashboard:view','workOrder','workOrder:view','report','report:view',
                        'exception','exception:view','exception:accept','exception:process','exception:close',
                        'masterData','masterData:view','myWorkbench','myWorkbench:view'];
      WHEN 'PROD_OPERATOR' THEN
        perms := ARRAY['dashboard','dashboard:view','workOrder','workOrder:view',
                        'report','report:view','report:create',
                        'quality','quality:view','quality:create',
                        'exception','exception:view','exception:create',
                        'myWorkbench','myWorkbench:view'];
      ELSE
        perms := ARRAY['dashboard','dashboard:view','myWorkbench','myWorkbench:view'];
    END CASE;

    FOREACH perm IN ARRAY perms LOOP
      IF perm = '*:*:*' THEN
        INSERT INTO sys_role_permission (role_id, permission_id)
        SELECT r.id, id FROM sys_permission ON CONFLICT DO NOTHING;
      ELSE
        SELECT id INTO p_id FROM sys_permission WHERE perm_code = perm;
        IF p_id IS NOT NULL THEN
          INSERT INTO sys_role_permission (role_id, permission_id) VALUES (r.id, p_id) ON CONFLICT DO NOTHING;
        END IF;
      END IF;
    END LOOP;
  END LOOP;
END $$;

-- -----------------------------
-- 4) 示例账号（密码统一 admin123，BCrypt 哈希见 AuthService 启动 hook）
--    password 字段填占位符，启动时自动替换
-- -----------------------------
INSERT INTO sys_user (username, password, real_name, phone, status, role_id, tenant_id) VALUES
  ('admin',    'BOOTSTRAP_PWD', '系统管理员', '13800000001', 'active', (SELECT id FROM sys_role WHERE role_code='SYS_ADMIN'),       'default'),
  ('manager',  'BOOTSTRAP_PWD', '张主管',     '13800000002', 'active', (SELECT id FROM sys_role WHERE role_code='PROD_MANAGER'),    'default'),
  ('planner',  'BOOTSTRAP_PWD', '李计划',     '13800000003', 'active', (SELECT id FROM sys_role WHERE role_code='PLAN_PLANNER'),    'default'),
  ('leader_a', 'BOOTSTRAP_PWD', '王班长',     '13800000004', 'active', (SELECT id FROM sys_role WHERE role_code='SHIFT_LEADER'),     'default'),
  ('leader_b', 'BOOTSTRAP_PWD', '陈班长',     '13800000005', 'active', (SELECT id FROM sys_role WHERE role_code='SHIFT_LEADER'),     'default'),
  ('qc',       'BOOTSTRAP_PWD', '赵质检',     '13800000006', 'active', (SELECT id FROM sys_role WHERE role_code='QC_INSPECTOR'),     'default'),
  ('engineer', 'BOOTSTRAP_PWD', '钱工艺',     '13800000007', 'active', (SELECT id FROM sys_role WHERE role_code='PROCESS_ENGINEER'), 'default'),
  ('repair',   'BOOTSTRAP_PWD', '孙维修',     '13800000008', 'active', (SELECT id FROM sys_role WHERE role_code='MAINTENANCE'),      'default'),
  ('worker_a', 'BOOTSTRAP_PWD', '周操作工',   '13800000009', 'active', (SELECT id FROM sys_role WHERE role_code='PROD_OPERATOR'),    'default'),
  ('worker_b', 'BOOTSTRAP_PWD', '吴操作工',   '13800000010', 'active', (SELECT id FROM sys_role WHERE role_code='PROD_OPERATOR'),    'default')
ON CONFLICT (username) DO NOTHING;

-- 默认让所有用户绑定主角色
INSERT INTO sys_user_role (user_id, role_id)
SELECT id, role_id FROM sys_user WHERE role_id IS NOT NULL
ON CONFLICT DO NOTHING;
