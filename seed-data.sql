-- ============================================================
-- MES System - Realistic Seed Data
-- Version: 1.0.0
-- Purpose: 模拟真实生产场景，生成连续 14 天的业务数据
--
-- 使用方式：
--   psql -U mes -d mesdb -f init.sql
--   psql -U mes -d mesdb -f seed-data.sql
--
-- ⚠️ 此脚本会清空业务数据并重建（基础资料/角色/权限会保留）
-- ============================================================

-- ============================================================
-- 0. 清理已有业务数据（保留基础资料与系统表）
-- ============================================================
TRUNCATE TABLE production_report   RESTART IDENTITY CASCADE;
TRUNCATE TABLE quality_defect      RESTART IDENTITY CASCADE;
TRUNCATE TABLE exception_record    RESTART IDENTITY CASCADE;
TRUNCATE TABLE work_order          RESTART IDENTITY CASCADE;
TRUNCATE TABLE audit_log           RESTART IDENTITY CASCADE;
TRUNCATE TABLE routing_item        RESTART IDENTITY CASCADE;
TRUNCATE TABLE routing             RESTART IDENTITY CASCADE;
TRUNCATE TABLE operation           RESTART IDENTITY CASCADE;
TRUNCATE TABLE product             RESTART IDENTITY CASCADE;
TRUNCATE TABLE employee            RESTART IDENTITY CASCADE;
TRUNCATE TABLE team                RESTART IDENTITY CASCADE;
TRUNCATE TABLE equipment           RESTART IDENTITY CASCADE;
TRUNCATE TABLE production_line     RESTART IDENTITY CASCADE;
TRUNCATE TABLE sys_user_role       RESTART IDENTITY CASCADE;
-- role/permission/defect_code/exception_type 保留

-- ============================================================
-- 1. 角色（带 data_scope 行级权限）
-- ============================================================
INSERT INTO sys_role (role_code, role_name, description, data_scope) VALUES
    ('SYS_ADMIN',     '系统管理员',  '系统全部权限',                  'all'),
    ('PROD_MGR',      '生产主管',    '看板/工单管理/追溯/统计',       'all'),
    ('PLANNER',       '计划员',      '工单创建/下发/查询',            'all'),
    ('SHIFT_LEADER',  '班组长',      '本班内：开工/暂停/恢复/报工/异常上报/不良登记', 'team'),
    ('PROD_OPERATOR', '操作工',      '仅本人：开工/报工/异常上报',    'self'),
    ('QC_INSPECTOR',  '质检员',      '全部数据：不良登记/统计/追溯',  'all'),
    ('MAINTAINER',    '维修员',      '全部数据：异常受理/处理/关闭',  'all')
ON CONFLICT (role_code) DO UPDATE SET
    role_name   = EXCLUDED.role_name,
    description = EXCLUDED.description,
    data_scope  = EXCLUDED.data_scope;

-- 把 init.sql 写入的 admin 用户主角色绑到 SYS_ADMIN
UPDATE sys_user u SET role_id = r.id
   FROM sys_role r
  WHERE u.username = 'admin' AND r.role_code = 'SYS_ADMIN';
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
  FROM sys_user u, sys_role r
 WHERE u.username = 'admin' AND r.role_code = 'SYS_ADMIN'
ON CONFLICT (user_id, role_id) DO NOTHING;

-- ============================================================
-- 2. 权限（menu + button，按模块分）
-- ============================================================
-- 用 DO 块批量插入，按 perm_code 去重
DO $$
DECLARE
    perms TEXT[][] := ARRAY[
        -- 我的工作台
        ['myWorkbench:view',         'button',   '我的工作台'],
        -- 看板
        ['dashboard:view',           'menu',     '生产看板'],
        -- 工单
        ['workOrder:view',           'menu',     '工单管理'],
        ['workOrder:create',         'button',   '工单-新建'],
        ['workOrder:edit',           'button',   '工单-编辑'],
        ['workOrder:release',        'button',   '工单-下发'],
        ['workOrder:start',          'button',   '工单-开工'],
        ['workOrder:pause',          'button',   '工单-暂停'],
        ['workOrder:resume',         'button',   '工单-恢复'],
        ['workOrder:complete',       'button',   '工单-完工'],
        ['workOrder:cancel',         'button',   '工单-取消'],
        ['workOrder:close',          'button',   '工单-关闭'],
        ['workOrder:delete',         'button',   '工单-删除'],
        -- 报工
        ['report:view',              'menu',     '生产报工'],
        ['report:create',            'button',   '报工-新建'],
        ['report:delete',            'button',   '报工-删除'],
        -- 质量
        ['defect:view',              'menu',     '不良管理'],
        ['defect:create',            'button',   '不良-登记'],
        ['defect:delete',            'button',   '不良-删除'],
        -- 异常
        ['exception:view',           'menu',     '异常管理'],
        ['exception:create',         'button',   '异常-上报'],
        ['exception:accept',         'button',   '异常-受理'],
        ['exception:process',        'button',   '异常-处理'],
        ['exception:close',          'button',   '异常-关闭'],
        -- 基础资料
        ['master:view',              'menu',     '基础资料'],
        ['master:product',           'button',   '产品管理'],
        ['master:line',              'button',   '产线管理'],
        ['master:team',              'button',   '班组管理'],
        ['master:employee',          'button',   '人员管理'],
        ['master:equipment',         'button',   '设备管理'],
        ['master:routing',           'button',   '工艺路线'],
        ['master:defectCode',        'button',   '不良代码'],
        ['master:exceptionType',     'button',   '异常类型'],
        -- 追溯
        ['trace:view',               'menu',     '质量追溯'],
        -- 审计
        ['audit:view',               'menu',     '操作审计'],
        -- 系统
        ['system:user',              'menu',     '用户管理'],
        ['system:role',              'menu',     '角色管理']
    ];
    p TEXT[];
BEGIN
    FOREACH p SLICE 1 IN ARRAY perms
    LOOP
        INSERT INTO sys_permission (perm_code, perm_name, type, status)
        VALUES (p[1], p[2] || ' | ' || p[3], p[2], 'active')
        ON CONFLICT (perm_code) DO NOTHING;
    END LOOP;
END $$;

-- ============================================================
-- 3. 角色-权限 分配
-- ============================================================
-- 管理员：全开（用代码绑定 *:*:* 不入库）
-- 生产主管：看板/工单/报工/质量/异常/追溯/审计
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'PROD_MGR' AND p.perm_code IN (
    'myWorkbench:view','dashboard:view',
    'workOrder:view','report:view','defect:view','exception:view',
    'trace:view','audit:view','master:view'
)
ON CONFLICT DO NOTHING;

-- 计划员：工单/报工/异常/基础资料
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'PLANNER' AND p.perm_code IN (
    'myWorkbench:view','dashboard:view',
    'workOrder:view','workOrder:create','workOrder:edit','workOrder:release','workOrder:start','workOrder:pause','workOrder:resume','workOrder:complete','workOrder:cancel','workOrder:close',
    'report:view','exception:view','master:view',
    'master:product','master:line','master:team','master:employee','master:routing'
)
ON CONFLICT DO NOTHING;

-- 班组长：本班范围
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'SHIFT_LEADER' AND p.perm_code IN (
    'myWorkbench:view','dashboard:view',
    'workOrder:view','workOrder:start','workOrder:pause','workOrder:resume','workOrder:complete','workOrder:cancel','workOrder:close',
    'report:view','report:create',
    'defect:view','defect:create',
    'exception:view','exception:create','exception:accept','exception:process',
    'master:view'
)
ON CONFLICT DO NOTHING;

-- 操作工：仅本人
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'PROD_OPERATOR' AND p.perm_code IN (
    'myWorkbench:view','dashboard:view',
    'workOrder:view',
    'report:view','report:create',
    'exception:view','exception:create'
)
ON CONFLICT DO NOTHING;

-- 质检员
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'QC_INSPECTOR' AND p.perm_code IN (
    'myWorkbench:view','dashboard:view',
    'defect:view','defect:create',
    'exception:view','trace:view','workOrder:view','report:view'
)
ON CONFLICT DO NOTHING;

-- 维修员
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'MAINTAINER' AND p.perm_code IN (
    'myWorkbench:view','dashboard:view',
    'exception:view','exception:accept','exception:process','exception:close',
    'master:view','master:equipment'
)
ON CONFLICT DO NOTHING;

-- ============================================================
-- 4. 产线 / 设备
-- ============================================================
INSERT INTO production_line (code, name, type, description) VALUES
    ('L01', 'A区-装配一线',  'line', 'SMT 贴片 + 手工插件'),
    ('L02', 'A区-装配二线',  'line', '后焊 + 测试 + 包装'),
    ('L03', 'B区-机加一线',  'line', 'CNC 加工中心'),
    ('L04', 'B区-机加二线',  'line', '车铣复合 + 磨床')
ON CONFLICT (tenant_id, code) DO NOTHING;

INSERT INTO equipment (code, name, model, line_id, status) VALUES
    ('EQ-L01-01', '贴片机 1#',    'Panasonic-CM402', (SELECT id FROM production_line WHERE code='L01'), 'running'),
    ('EQ-L01-02', '回流焊 1#',    'ERSA-Hotflow-2',  (SELECT id FROM production_line WHERE code='L01'), 'running'),
    ('EQ-L02-01', 'ICT 测试台 1#','Agilent-3070',    (SELECT id FROM production_line WHERE code='L02'), 'idle'),
    ('EQ-L02-02', '自动包装机',   'YAMAHA-YK-XG',    (SELECT id FROM production_line WHERE code='L02'), 'running'),
    ('EQ-L03-01', 'CNC 加工中心', 'DMG-MORI-NLX',    (SELECT id FROM production_line WHERE code='L03'), 'running'),
    ('EQ-L03-02', '三坐标测量仪', 'ZEISS-PRISMO',    (SELECT id FROM production_line WHERE code='L03'), 'idle'),
    ('EQ-L04-01', '车铣复合机',   'Mazak-Integrex',  (SELECT id FROM production_line WHERE code='L04'), 'running'),
    ('EQ-L04-02', '外圆磨床',     'Studer-S33',      (SELECT id FROM production_line WHERE code='L04'), 'maintenance')
ON CONFLICT (tenant_id, code) DO NOTHING;

-- ============================================================
-- 5. 班组
-- ============================================================
INSERT INTO team (code, name, line_id) VALUES
    ('T-L01', 'A区装配一班', (SELECT id FROM production_line WHERE code='L01')),
    ('T-L02', 'A区装配二班', (SELECT id FROM production_line WHERE code='L02')),
    ('T-L03', 'B区机加一班', (SELECT id FROM production_line WHERE code='L03')),
    ('T-L04', 'B区机加二班', (SELECT id FROM production_line WHERE code='L04'))
ON CONFLICT (tenant_id, code) DO NOTHING;

-- ============================================================
-- 6. 用户 + 员工 关联
-- 密码统一为 BOOTSTRAP_PWD，启动时由 AuthService 升级为 BCrypt('admin123')
-- ============================================================
DO $$
DECLARE
    -- 用户定义
    users TEXT[][] := ARRAY[
        -- username,     real_name,    role_code,        team_code
        ['admin',        '系统管理员', 'SYS_ADMIN',     NULL],
        ['mgr',          '王志远',     'PROD_MGR',      NULL],
        ['planner01',    '陈思远',     'PLANNER',       NULL],
        ['planner02',    '李梓涵',     'PLANNER',       NULL],
        ['leader_l01',   '张志强',     'SHIFT_LEADER',  'T-L01'],
        ['leader_l02',   '刘建国',     'SHIFT_LEADER',  'T-L02'],
        ['leader_l03',   '赵海涛',     'SHIFT_LEADER',  'T-L03'],
        ['leader_l04',   '黄文斌',     'SHIFT_LEADER',  'T-L04'],
        ['op_l01_01',    '王建国',     'PROD_OPERATOR', 'T-L01'],
        ['op_l01_02',    '李文军',     'PROD_OPERATOR', 'T-L01'],
        ['op_l01_03',    '孙志强',     'PROD_OPERATOR', 'T-L01'],
        ['op_l02_01',    '周伟',       'PROD_OPERATOR', 'T-L02'],
        ['op_l02_02',    '吴磊',       'PROD_OPERATOR', 'T-L02'],
        ['op_l02_03',    '郑勇',       'PROD_OPERATOR', 'T-L02'],
        ['op_l03_01',    '马超',       'PROD_OPERATOR', 'T-L03'],
        ['op_l03_02',    '朱晓东',     'PROD_OPERATOR', 'T-L03'],
        ['op_l03_03',    '胡军',       'PROD_OPERATOR', 'T-L03'],
        ['op_l04_01',    '郭明',       'PROD_OPERATOR', 'T-L04'],
        ['op_l04_02',    '林峰',       'PROD_OPERATOR', 'T-L04'],
        ['op_l04_03',    '徐亮',       'PROD_OPERATOR', 'T-L04'],
        ['qc01',         '高静',       'QC_INSPECTOR',  NULL],
        ['qc02',         '何敏',       'QC_INSPECTOR',  NULL],
        ['maint01',      '罗成',       'MAINTAINER',    NULL],
        ['maint02',      '宋佳',       'MAINTAINER',    NULL]
    ];
    u TEXT[];
    v_user_id BIGINT;
    v_role_id BIGINT;
    v_team_id BIGINT;
    v_emp_id  BIGINT;
    v_team_code TEXT;
    v_emp_seq  INT;
BEGIN
    v_emp_seq := 0;
    FOREACH u SLICE 1 IN ARRAY users
    LOOP
        -- 跳过 admin
        IF u[1] = 'admin' THEN
            CONTINUE;
        END IF;

        v_role_id := (SELECT id FROM sys_role WHERE role_code = u[3]);
        v_team_code := u[4];

        -- 插入用户
        INSERT INTO sys_user (username, password, real_name, phone, email, role_id, status)
        VALUES (
            u[1], 'BOOTSTRAP_PWD', u[2],
            '139' || LPAD((RANDOM()*90000000 + 10000000)::INT::TEXT, 8, '0'),
            u[1] || '@mes.local',
            v_role_id, 'active'
        )
        ON CONFLICT (username) DO UPDATE SET real_name = EXCLUDED.real_name, role_id = EXCLUDED.role_id
        RETURNING id INTO v_user_id;

        -- 关联 user_role
        INSERT INTO sys_user_role (user_id, role_id) VALUES (v_user_id, v_role_id)
        ON CONFLICT DO NOTHING;

        -- 插入员工（如果是产线/班组的）
        IF v_team_code IS NOT NULL THEN
            v_team_id := (SELECT id FROM team WHERE code = v_team_code);
            v_emp_seq := v_emp_seq + 1;
            INSERT INTO employee (code, name, team_id, user_id, phone, status)
            VALUES (
                'EMP-' || LPAD(v_emp_seq::TEXT, 4, '0'),
                u[2],
                v_team_id,
                v_user_id,
                '139' || LPAD((RANDOM()*90000000 + 10000000)::INT::TEXT, 8, '0'),
                'active'
            )
            ON CONFLICT (tenant_id, code) DO NOTHING
            RETURNING id INTO v_emp_id;
        END IF;
    END LOOP;
END $$;

-- ============================================================
-- 7. 产品 + 工艺路线
-- ============================================================
INSERT INTO operation (code, name, standard_time, description) VALUES
    ('OP-ASM',   '装配',      15.0, '产品组装'),
    ('OP-SMT',   'SMT贴片',   8.0,  'SMT 表面贴装'),
    ('OP-SOLDER','后焊',      12.0, '手工焊接'),
    ('OP-TEST',  'ICT测试',   5.0,  '在线测试'),
    ('OP-PACK',  '包装',      3.0,  '产品包装'),
    ('OP-INSPECT','终检',     4.0,  '出厂终检'),
    ('OP-CNC',   'CNC加工',   20.0, 'CNC 加工中心'),
    ('OP-LATHE', '车削',      18.0, '车削加工'),
    ('OP-GRIND', '磨削',      10.0, '外圆/平面磨削'),
    ('OP-QC',    '质检',      6.0,  '尺寸 + 外观')
ON CONFLICT (tenant_id, code) DO NOTHING;

INSERT INTO product (code, name, spec, unit, description) VALUES
    ('P-A001',  '主控板-A型',     '100x80mm 4层板',     '片', '工业控制主板'),
    ('P-A002',  '驱动板-B型',     '80x60mm 双层板',     '片', '电机驱动板'),
    ('P-A003',  '电源模块',       '24V/5A 输出',         '个', '开关电源模块'),
    ('P-A004',  '传感器组件',     'NPN+模拟量双输出',   '套', '智能传感器'),
    ('P-B001',  '精密轴-A',       'Φ20×120 不锈钢',     '件', '传动精密轴'),
    ('P-B002',  '壳体-A型',       '铝合金 200×150×50',  '件', '设备壳体'),
    ('P-B003',  '齿轮-1.5模',     '20齿 1.5模数',        '件', '精密齿轮'),
    ('P-B004',  '法兰盘-DN50',    'DN50 不锈钢 304',     '件', '连接法兰')
ON CONFLICT (tenant_id, code) DO NOTHING;

-- 工艺路线（电子类：A001/A002/A003/A004 走装配一线 + 装配二线）
DO $$
DECLARE
    p RECORD;
    v_routing_id BIGINT;
    v_op_ids BIGINT[];
BEGIN
    FOR p IN SELECT * FROM product WHERE code LIKE 'P-A%'
    LOOP
        INSERT INTO routing (code, name, product_id, description)
        VALUES ('RT-' || p.code, p.name || '-工艺', p.id, '电子装配工艺')
        ON CONFLICT (tenant_id, code) DO NOTHING
        RETURNING id INTO v_routing_id;

        IF v_routing_id IS NULL THEN
            SELECT id INTO v_routing_id FROM routing WHERE code = 'RT-' || p.code;
        END IF;

        -- 工序：SMT → 装配 → 后焊 → 测试 → 终检 → 包装
        INSERT INTO routing_item (routing_id, operation_id, seq_no, standard_time, description)
        SELECT v_routing_id, o.id, x.seq, x.st, x.dsc
        FROM (VALUES
            (1, 'OP-SMT',   8.0,  'SMT 贴片'),
            (2, 'OP-ASM',   15.0, '手工装配'),
            (3, 'OP-SOLDER',12.0, '后焊'),
            (4, 'OP-TEST',  5.0,  'ICT 测试'),
            (5, 'OP-QC',    6.0,  '终检'),
            (6, 'OP-PACK',  3.0,  '包装')
        ) AS x(seq, op_code, st, dsc)
        JOIN operation o ON o.code = x.op_code;
    END LOOP;

    FOR p IN SELECT * FROM product WHERE code LIKE 'P-B%'
    LOOP
        INSERT INTO routing (code, name, product_id, description)
        VALUES ('RT-' || p.code, p.name || '-工艺', p.id, '机加工工艺')
        ON CONFLICT (tenant_id, code) DO NOTHING
        RETURNING id INTO v_routing_id;

        IF v_routing_id IS NULL THEN
            SELECT id INTO v_routing_id FROM routing WHERE code = 'RT-' || p.code;
        END IF;

        -- 工序：车削 → CNC → 磨削 → 质检
        INSERT INTO routing_item (routing_id, operation_id, seq_no, standard_time, description)
        SELECT v_routing_id, o.id, x.seq, x.st, x.dsc
        FROM (VALUES
            (1, 'OP-LATHE', 18.0, '车削'),
            (2, 'OP-CNC',   20.0, 'CNC 精加工'),
            (3, 'OP-GRIND', 10.0, '磨削'),
            (4, 'OP-QC',    6.0,  '终检')
        ) AS x(seq, op_code, st, dsc)
        JOIN operation o ON o.code = x.op_code;
    END LOOP;
END $$;

-- ============================================================
-- 8. 工单（连续 14 天 + 当天 + 未来 2 天）
-- 设计：每天每条产线 1 张工单，按时间分布不同状态
-- ============================================================
DO $$
DECLARE
    v_line RECORD;
    v_product RECORD;
    v_team RECORD;
    v_plan_qty   NUMERIC(12,2);
    v_priority   TEXT;
    v_status     TEXT;
    v_day_offset INT;
    v_wo_no      TEXT;
    v_start_at   TIMESTAMP;
    v_end_at     TIMESTAMP;
    v_actual_st  TIMESTAMP;
    v_actual_end TIMESTAMP;
    v_reported   NUMERIC(12,2);
    v_good       NUMERIC(12,2);
    v_defect     NUMERIC(12,2);
    v_wo_id      BIGINT;
    v_counter    INT := 0;
    v_pick_idx   INT;
    v_products_p_a TEXT[] := ARRAY['P-A001','P-A002','P-A003','P-A004'];
    v_products_p_b TEXT[] := ARRAY['P-B001','P-B002','P-B003','P-B004'];
    v_products_cur TEXT[];
    v_product_code TEXT;
    v_product_name TEXT;
    v_product_id   BIGINT;
    v_routing_id   BIGINT;
    v_remark       TEXT;
BEGIN
    -- 遍历每条产线
    FOR v_line IN SELECT * FROM production_line ORDER BY code
    LOOP
        IF v_line.code LIKE 'L0%' AND v_line.code IN ('L01','L02') THEN
            v_products_cur := v_products_p_a;
        ELSE
            v_products_cur := v_products_p_b;
        END IF;

        -- 找该产线的班组
        SELECT * INTO v_team FROM team WHERE line_id = v_line.id LIMIT 1;

        -- 生成过去 14 天 + 今天 + 未来 2 天的工单（每天 1 张/线）
        FOR v_day_offset IN REVERSE 16 .. 2  -- -16..-2 = 14 天前 ~ 2 天前（已完工/已关闭）
        LOOP
            v_counter := v_counter + 1;
            v_pick_idx := ((v_counter % 4) + 1);
            v_product_code := v_products_cur[v_pick_idx];
            SELECT id, name INTO v_product_id, v_product_name FROM product WHERE code = v_product_code;
            SELECT id INTO v_routing_id FROM routing WHERE product_id = v_product_id LIMIT 1;

            v_plan_qty := (80 + (FLOOR(RANDOM() * 6)::INT) * 20)::NUMERIC(12,2); -- 80~200
            v_priority := CASE WHEN RANDOM() < 0.2 THEN 'urgent'
                               WHEN RANDOM() < 0.4 THEN 'high'
                               WHEN RANDOM() < 0.85 THEN 'normal'
                               ELSE 'low' END;
            v_status   := 'closed';  -- 过去的全部关单
            v_start_at := (CURRENT_DATE + v_day_offset) + INTERVAL '8 hours' + ((FLOOR(RANDOM()*120)::INT) || ' minutes')::INTERVAL;
            v_end_at   := v_start_at + INTERVAL '8 hours';
            v_actual_st := v_start_at + ((FLOOR(RANDOM()*30)::INT) || ' minutes')::INTERVAL;
            v_actual_end := v_end_at - ((FLOOR(RANDOM()*30)::INT) || ' minutes')::INTERVAL;
            v_reported := v_plan_qty;
            v_good     := (v_plan_qty * (0.95 + RANDOM()*0.04))::NUMERIC(12,2);
            v_defect   := v_reported - v_good;
            v_wo_no    := 'WO' || TO_CHAR(CURRENT_DATE + v_day_offset, 'YYYYMMDD') || '-' || v_line.code || '-' || LPAD(v_counter::TEXT, 3, '0');

            INSERT INTO work_order (
                work_order_no, product_id, product_code, product_name, routing_id,
                plan_qty, reported_qty, good_qty, defect_qty,
                line_id, team_id, priority, status,
                plan_start_time, plan_end_time, actual_start_time, actual_end_time,
                source, tenant_id, created_by, created_time,
                version
            ) VALUES (
                v_wo_no, v_product_id, v_product_code, v_product_name, v_routing_id,
                v_plan_qty, v_reported, v_good, v_defect,
                v_line.id, v_team.id, v_priority, v_status,
                v_start_at, v_end_at, v_actual_st, v_actual_end,
                'manual', 'default', 1, v_actual_st - INTERVAL '1 day', 1
            ) ON CONFLICT (work_order_no) DO NOTHING
            RETURNING id INTO v_wo_id;
        END LOOP;

        -- 昨天：已完工（未关闭，可能还有收尾）
        FOR v_day_offset IN -1..-1
        LOOP
            v_counter := v_counter + 1;
            v_pick_idx := ((v_counter % 4) + 1);
            v_product_code := v_products_cur[v_pick_idx];
            SELECT id, name INTO v_product_id, v_product_name FROM product WHERE code = v_product_code;
            SELECT id INTO v_routing_id FROM routing WHERE product_id = v_product_id LIMIT 1;
            v_plan_qty := (100 + (FLOOR(RANDOM() * 5)::INT) * 20)::NUMERIC(12,2);
            v_priority := 'normal';
            v_status   := 'completed';
            v_start_at := (CURRENT_DATE + v_day_offset) + INTERVAL '8 hours';
            v_end_at   := v_start_at + INTERVAL '8 hours';
            v_actual_st := v_start_at + ((FLOOR(RANDOM()*30)::INT) || ' minutes')::INTERVAL;
            v_actual_end := v_end_at;
            v_reported := v_plan_qty;
            v_good     := (v_plan_qty * (0.95 + RANDOM()*0.04))::NUMERIC(12,2);
            v_defect   := v_reported - v_good;
            v_wo_no    := 'WO' || TO_CHAR(CURRENT_DATE + v_day_offset, 'YYYYMMDD') || '-' || v_line.code || '-' || LPAD(v_counter::TEXT, 3, '0');
            INSERT INTO work_order (
                work_order_no, product_id, product_code, product_name, routing_id,
                plan_qty, reported_qty, good_qty, defect_qty,
                line_id, team_id, priority, status,
                plan_start_time, plan_end_time, actual_start_time, actual_end_time,
                source, tenant_id, created_by, created_time, version
            ) VALUES (
                v_wo_no, v_product_id, v_product_code, v_product_name, v_routing_id,
                v_plan_qty, v_reported, v_good, v_defect,
                v_line.id, v_team.id, v_priority, v_status,
                v_start_at, v_end_at, v_actual_st, v_actual_end,
                'manual', 'default', 1, v_actual_st - INTERVAL '1 day', 1
            ) ON CONFLICT (work_order_no) DO NOTHING;
        END LOOP;

        -- 今天：1 张在产（in_process）+ 1 张已下发（released，等待明后天上）
        v_counter := v_counter + 1;
        v_pick_idx := ((v_counter % 4) + 1);
        v_product_code := v_products_cur[v_pick_idx];
        SELECT id, name INTO v_product_id, v_product_name FROM product WHERE code = v_product_code;
        SELECT id INTO v_routing_id FROM routing WHERE product_id = v_product_id LIMIT 1;
        v_plan_qty := (120 + (FLOOR(RANDOM() * 4)::INT) * 30)::NUMERIC(12,2);
        v_priority := CASE WHEN RANDOM() < 0.3 THEN 'high' ELSE 'normal' END;
        v_status   := 'in_process';
        v_start_at := CURRENT_DATE + INTERVAL '8 hours' + ((FLOOR(RANDOM()*60)::INT) || ' minutes')::INTERVAL;
        v_end_at   := v_start_at + INTERVAL '8 hours';
        v_actual_st := v_start_at;
        -- 进行中：已报工 30%~70%
        v_reported := (v_plan_qty * (0.3 + RANDOM()*0.4))::NUMERIC(12,2);
        v_good     := (v_reported * (0.94 + RANDOM()*0.05))::NUMERIC(12,2);
        v_defect   := v_reported - v_good;
        v_wo_no    := 'WO' || TO_CHAR(CURRENT_DATE, 'YYYYMMDD') || '-' || v_line.code || '-' || LPAD(v_counter::TEXT, 3, '0');
        INSERT INTO work_order (
            work_order_no, product_id, product_code, product_name, routing_id,
            plan_qty, reported_qty, good_qty, defect_qty,
            line_id, team_id, priority, status,
            plan_start_time, plan_end_time, actual_start_time,
            source, tenant_id, created_by, created_time, version
        ) VALUES (
            v_wo_no, v_product_id, v_product_code, v_product_name, v_routing_id,
            v_plan_qty, v_reported, v_good, v_defect,
            v_line.id, v_team.id, v_priority, v_status,
            v_start_at, v_end_at, v_actual_st,
            'manual', 'default', 1, v_actual_st - INTERVAL '1 day', 1
        ) ON CONFLICT (work_order_no) DO NOTHING
        RETURNING id INTO v_wo_id;

        -- 已下发（未来）
        v_counter := v_counter + 1;
        v_pick_idx := ((v_counter % 4) + 1);
        v_product_code := v_products_cur[v_pick_idx];
        SELECT id, name INTO v_product_id, v_product_name FROM product WHERE code = v_product_code;
        SELECT id INTO v_routing_id FROM routing WHERE product_id = v_product_id LIMIT 1;
        v_plan_qty := (100 + (FLOOR(RANDOM() * 4)::INT) * 30)::NUMERIC(12,2);
        v_status   := 'released';
        v_start_at := CURRENT_DATE + INTERVAL '1 day' + INTERVAL '8 hours';
        v_end_at   := v_start_at + INTERVAL '8 hours';
        v_wo_no    := 'WO' || TO_CHAR(CURRENT_DATE + 1, 'YYYYMMDD') || '-' || v_line.code || '-' || LPAD(v_counter::TEXT, 3, '0');
        INSERT INTO work_order (
            work_order_no, product_id, product_code, product_name, routing_id,
            plan_qty, line_id, team_id, priority, status,
            plan_start_time, plan_end_time,
            source, tenant_id, created_by, created_time, version
        ) VALUES (
            v_wo_no, v_product_id, v_product_code, v_product_name, v_routing_id,
            v_plan_qty, v_line.id, v_team.id, 'normal', v_status,
            v_start_at, v_end_at,
            'manual', 'default', 1, NOW(), 1
        ) ON CONFLICT (work_order_no) DO NOTHING;
    END LOOP;
END $$;

-- ============================================================
-- 9. 报工（每个工单 3~6 条连续报工记录）
-- ============================================================
DO $$
DECLARE
    v_wo RECORD;
    v_emp RECORD;
    v_emp_count INT;
    v_emp_idx INT;
    v_emp_id BIGINT;
    v_emp_user_id BIGINT;
    v_emp_team_id BIGINT;
    v_emp_line_id BIGINT;
    v_op_id BIGINT;
    v_eq_id BIGINT;
    v_reports INT;
    v_i INT;
    v_segment NUMERIC(12,2);
    v_remaining NUMERIC(12,2);
    v_segment_good NUMERIC(12,2);
    v_segment_def NUMERIC(12,2);
    v_def_rate NUMERIC;
    v_report_time TIMESTAMP;
    v_report_no TEXT;
    v_rpt_counter INT := 0;
BEGIN
    FOR v_wo IN SELECT * FROM work_order WHERE status IN ('closed','completed','in_process') ORDER BY plan_start_time
    LOOP
        SELECT COUNT(*) INTO v_emp_count FROM employee e
        JOIN team t ON t.id = e.team_id
        WHERE t.line_id = v_wo.line_id AND e.status = 'active';

        IF v_emp_count = 0 THEN CONTINUE; END IF;

        -- 找工序（取第一道工序）
        SELECT ri.operation_id INTO v_op_id
        FROM routing_item ri WHERE ri.routing_id = v_wo.routing_id
        ORDER BY ri.seq_no LIMIT 1;

        -- 找设备
        SELECT id INTO v_eq_id FROM equipment WHERE line_id = v_wo.line_id LIMIT 1;

        v_reports := 3 + (RANDOM()*4)::INT;  -- 3~6 条
        v_remaining := v_wo.reported_qty;
        v_report_time := v_wo.actual_start_time;

        FOR v_i IN 1..v_reports
        LOOP
            -- 随机选员工
            SELECT e.id, e.user_id, t.id, t.line_id
            INTO v_emp_id, v_emp_user_id, v_emp_team_id, v_emp_line_id
            FROM employee e JOIN team t ON t.id = e.team_id
            WHERE t.line_id = v_wo.line_id AND e.status = 'active'
            ORDER BY RANDOM() LIMIT 1;

            v_rpt_counter := v_rpt_counter + 1;

            -- 报工量：平均分段，最后一段取剩余
            IF v_i < v_reports THEN
                v_segment := ROUND((v_wo.reported_qty / v_reports)::NUMERIC, 2);
            ELSE
                v_segment := v_remaining;
            END IF;
            v_remaining := v_remaining - v_segment;

            -- 不良率 0~5% 随机
            v_def_rate := RANDOM() * 0.05;
            v_segment_def := GREATEST(0, ROUND(v_segment * v_def_rate, 2));
            v_segment_good := v_segment - v_segment_def;

            v_report_time := v_report_time + ((30 + RANDOM()*90)::INT || ' minutes')::INTERVAL;

            v_report_no := 'RP' || TO_CHAR(v_report_time, 'YYYYMMDDHH24MISS') || '-' || LPAD(v_rpt_counter::TEXT, 4, '0');

            INSERT INTO production_report (
                report_no, work_order_id, operation_id, line_id, equipment_id, employee_id,
                report_qty, good_qty, defect_qty, report_time, remark,
                tenant_id, created_by, created_time
            ) VALUES (
                v_report_no, v_wo.id, v_op_id, v_wo.line_id, v_eq_id, v_emp_id,
                v_segment, v_segment_good, v_segment_def, v_report_time,
                CASE WHEN v_segment_def > 0 THEN '存在少量不良，已同步登记' ELSE NULL END,
                'default', COALESCE(v_emp_user_id, 1), v_report_time
            ) ON CONFLICT (report_no) DO NOTHING;
        END LOOP;
    END LOOP;
END $$;

-- ============================================================
-- 10. 不良记录（每 5~10 条报工出现 1 条不良）
-- ============================================================
DO $$
DECLARE
    v_rpt RECORD;
    v_def_code RECORD;
    v_qty NUMERIC(12,2);
    v_defect_no TEXT;
    v_counter INT := 0;
BEGIN
    FOR v_rpt IN
        SELECT r.* FROM production_report r
        WHERE r.defect_qty > 0
        ORDER BY RANDOM()
        LIMIT 30   -- 抽样 30 条
    LOOP
        v_counter := v_counter + 1;
        v_qty := v_rpt.defect_qty;
        IF v_qty <= 0 THEN CONTINUE; END IF;

        -- 随机选一个不良代码
        SELECT * INTO v_def_code FROM defect_code ORDER BY RANDOM() LIMIT 1;

        v_defect_no := 'DF' || TO_CHAR(v_rpt.report_time, 'YYYYMMDDHH24MISS') || '-' || LPAD(v_counter::TEXT, 4, '0');

        INSERT INTO quality_defect (
            defect_record_no, work_order_id, report_id, defect_code_id, defect_qty,
            responsibility_type, disposition, reason_desc,
            operation_id, line_id, station_id, equipment_id,
            tenant_id, created_by, created_time
        ) VALUES (
            v_defect_no, v_rpt.work_order_id, v_rpt.id, v_def_code.id, v_qty,
            (ARRAY['material','process','design','other'])[FLOOR(RANDOM()*4)::INT + 1],
            (ARRAY['rework','scrap','concession','pending'])[FLOOR(RANDOM()*4)::INT + 1],
            '生产过程中出现 ' || v_def_code.name || '，已按' ||
            CASE (RANDOM()*3)::INT WHEN 0 THEN '返工' WHEN 1 THEN '报废' ELSE '让步接收' END || '处理',
            v_rpt.operation_id, v_rpt.line_id, v_rpt.station_id, v_rpt.equipment_id,
            'default', v_rpt.created_by, v_rpt.report_time
        ) ON CONFLICT (defect_record_no) DO NOTHING;
    END LOOP;
END $$;

-- ============================================================
-- 11. 异常记录（覆盖各种状态：已关闭/处理中/待受理/超时未处理）
-- ============================================================
DO $$
DECLARE
    v_wo RECORD;
    v_type RECORD;
    v_emp RECORD;
    v_user_id BIGINT;
    v_counter INT := 0;
    v_level TEXT;
    v_status TEXT;
    v_reported_time TIMESTAMP;
    v_timeout_minutes INT;
    v_timeout_at TIMESTAMP;
    v_assigned_to BIGINT;
    v_assigned_time TIMESTAMP;
    v_accepted_time TIMESTAMP;
    v_process_result TEXT;
    v_closed_by BIGINT;
    v_closed_time TIMESTAMP;
    v_wo_id BIGINT;
    v_line_id BIGINT;
    v_paused BOOLEAN := FALSE;
    v_exception_no TEXT;
    v_desc TEXT;
    v_maintainer_ids BIGINT[];
    v_chosen_handler BIGINT;
    v_chosen_reporter BIGINT;
BEGIN
    -- 维修员列表（MAINTAINER 角色的 user.id）
    SELECT ARRAY_AGG(su.id) INTO v_maintainer_ids
    FROM sys_user su JOIN sys_role r ON su.role_id = r.id
    WHERE r.role_code = 'MAINTAINER' AND su.status = 'active';

    -- 取已存在的工单作为关联
    FOR v_wo IN
        SELECT * FROM work_order
        WHERE status IN ('closed','completed','in_process')
        ORDER BY plan_start_time DESC
        LIMIT 25
    LOOP
        v_counter := v_counter + 1;
        IF v_counter > 18 THEN EXIT; END IF;  -- 限制 18 条

        -- 随机等级
        v_level := (ARRAY['L1','L2','L2','L2','L3','L3','L4'])[FLOOR(RANDOM()*7)::INT + 1];

        -- 随机状态
        v_status := CASE (RANDOM()*10)::INT
            WHEN 0 THEN 'closed'
            WHEN 1 THEN 'closed'
            WHEN 2 THEN 'processed'
            WHEN 3 THEN 'processed'
            WHEN 4 THEN 'processed'
            WHEN 5 THEN 'accepted'
            WHEN 6 THEN 'accepted'
            WHEN 7 THEN 'accepted'
            WHEN 8 THEN 'pending'
            ELSE 'pending'
        END;

        -- 取异常类型
        SELECT * INTO v_type FROM exception_type WHERE level = v_level ORDER BY RANDOM() LIMIT 1;
        IF v_type IS NULL THEN CONTINUE; END IF;

        -- 处理时限（分钟）
        v_timeout_minutes := COALESCE(v_type.timeout_minutes, 60);

        -- 随机选上报人
        SELECT u.id INTO v_chosen_reporter
        FROM employee e JOIN sys_user u ON u.id = e.user_id
        WHERE e.status = 'active'
        ORDER BY RANDOM() LIMIT 1;
        IF v_chosen_reporter IS NULL THEN v_chosen_reporter := 1; END IF;

        -- 异常上报时间：关联到工单的开始时间附近
        v_reported_time := v_wo.actual_start_time + ((RANDOM()*8)::INT || ' hours')::INTERVAL + ((RANDOM()*60)::INT || ' minutes')::INTERVAL;
        v_timeout_at := v_reported_time + (v_timeout_minutes || ' minutes')::INTERVAL;

        -- 根据状态填充字段
        v_assigned_to := NULL;
        v_assigned_time := NULL;
        v_accepted_time := NULL;
        v_process_result := NULL;
        v_closed_by := NULL;
        v_closed_time := NULL;
        v_paused := FALSE;

        IF v_status IN ('accepted','processed','closed') THEN
            v_assigned_to := v_maintainer_ids[FLOOR(RANDOM()*ARRAY_LENGTH(v_maintainer_ids, 1))::INT + 1];
            v_assigned_time := v_reported_time + ((5 + RANDOM()*30)::INT || ' minutes')::INTERVAL;
        END IF;
        IF v_status IN ('processed','closed') THEN
            v_accepted_time := v_assigned_time + ((5 + RANDOM()*30)::INT || ' minutes')::INTERVAL;
        END IF;
        IF v_status = 'processed' THEN
            v_process_result := '已现场处理，恢复生产。建议加强点检。';
        END IF;
        IF v_status = 'closed' THEN
            v_process_result := '已现场处理，恢复生产。后续跟进 OK。';
            v_closed_by := v_assigned_to;
            v_closed_time := v_accepted_time + ((30 + RANDOM()*120)::INT || ' minutes')::INTERVAL;
        END IF;

        -- 描述
        v_desc := v_type.name || '：' ||
            CASE v_type.code
                WHEN 'MATERIAL_SHORTAGE' THEN '生产物料暂时短缺，等待仓库补料。'
                WHEN 'TOOL_WEAR' THEN '工具磨损严重，已申请更换。'
                WHEN 'EQUIPMENT_MINOR' THEN '设备出现' || (ARRAY['报警','异响','震动异常'])[FLOOR(RANDOM()*3)::INT + 1] || '，需现场处理。'
                WHEN 'QUALITY_DEVIATION' THEN '首件检测发现尺寸偏差，需工艺确认。'
                WHEN 'LINE_STOPPAGE' THEN '产线因' || (ARRAY['设备故障','物料断供'])[FLOOR(RANDOM()*2)::INT + 1] || ' 临时停线。'
                WHEN 'BATCH_DEFECT' THEN '连续出现 ' || (5 + (RANDOM()*10)::INT) || ' 件不良，需停机分析。'
                WHEN 'SAFETY_ACCIDENT' THEN '现场发生' || (ARRAY['轻微刮伤','烫伤'])[FLOOR(RANDOM()*2)::INT + 1] || '，已紧急处理。'
                WHEN 'EQUIPMENT_DAMAGE' THEN '主轴' || (ARRAY['异响','抱死'])[FLOOR(RANDOM()*2)::INT + 1] || '，需大修。'
                ELSE v_type.description
            END;

        -- 暂停工单（仅 L3/L4 严重情况）
        IF v_level IN ('L3','L4') AND v_status IN ('pending','accepted') THEN
            v_paused := TRUE;
        END IF;

        v_wo_id := v_wo.id;
        v_line_id := v_wo.line_id;

        v_exception_no := 'EX' || TO_CHAR(v_reported_time, 'YYYYMMDDHH24MISS') || '-' || LPAD(v_counter::TEXT, 4, '0');

        INSERT INTO exception_record (
            exception_no, exception_type_id, exception_level,
            work_order_id, line_id, equipment_id, description,
            status, is_paused_work_order,
            reported_by, reported_time, assigned_to, assigned_time, accepted_time,
            process_result, closed_by, closed_time,
            timeout_at, timeout_notified, tenant_id
        ) VALUES (
            v_exception_no, v_type.id, v_level,
            v_wo_id, v_line_id, (SELECT id FROM equipment WHERE line_id = v_line_id LIMIT 1), v_desc,
            v_status, v_paused,
            v_chosen_reporter, v_reported_time, v_assigned_to, v_assigned_time, v_accepted_time,
            v_process_result, v_closed_by, v_closed_time,
            v_timeout_at, FALSE, 'default'
        ) ON CONFLICT (exception_no) DO NOTHING;
    END LOOP;

    -- 额外插入 1~2 条"紧急+超时"演示数据
    FOR v_i IN 1..2 LOOP
        v_counter := v_counter + 1;
        v_level := 'L4';
        v_status := 'pending';
        SELECT * INTO v_type FROM exception_type WHERE code = 'SAFETY_ACCIDENT';
        v_reported_time := NOW() - INTERVAL '3 hours';
        v_timeout_at := v_reported_time + INTERVAL '5 minutes';
        SELECT id INTO v_line_id FROM production_line ORDER BY code LIMIT 1;
        SELECT id INTO v_wo_id FROM work_order WHERE line_id = v_line_id AND status = 'in_process' LIMIT 1;

        v_exception_no := 'EX' || TO_CHAR(v_reported_time, 'YYYYMMDDHH24MISS') || '-' || LPAD(v_counter::TEXT, 4, '0');
        INSERT INTO exception_record (
            exception_no, exception_type_id, exception_level,
            work_order_id, line_id, description,
            status, is_paused_work_order,
            reported_by, reported_time, timeout_at, timeout_notified, tenant_id
        ) VALUES (
            v_exception_no, v_type.id, v_level,
            v_wo_id, v_line_id, '现场发生紧急安全事故，相关区域已隔离！',
            v_status, TRUE, 1, v_reported_time, v_timeout_at, TRUE, 'default'
        ) ON CONFLICT (exception_no) DO NOTHING;
    END LOOP;
END $$;

-- ============================================================
-- 12. 审计日志（关键操作抽样记录）
-- ============================================================
DO $$
DECLARE
    v_wo RECORD;
    v_user RECORD;
    v_counter INT := 0;
    v_action TEXT;
    v_module TEXT;
    v_business_no TEXT;
    v_detail JSONB;
    v_ip TEXT;
    v_time TIMESTAMP;
BEGIN
    -- 登录日志
    FOR v_user IN SELECT * FROM sys_user WHERE status = 'active' LIMIT 10
    LOOP
        v_counter := v_counter + 1;
        INSERT INTO audit_log (tenant_id, user_id, username, action, module, business_type,
            business_no, detail, ip_address, result, created_time)
        VALUES (
            'default', v_user.id, v_user.username, 'LOGIN', 'system', 'LOGIN',
            NULL, jsonb_build_object('method', 'password', 'success', true),
            '192.168.10.' || (RANDOM()*255)::INT,
            'success', NOW() - ((RANDOM()*14) || ' hours')::INTERVAL
        );
    END LOOP;

    -- 工单操作日志
    FOR v_wo IN
        SELECT * FROM work_order
        WHERE status IN ('released','in_process','completed','closed')
        ORDER BY plan_start_time LIMIT 30
    LOOP
        v_counter := v_counter + 1;
        v_action := (ARRAY['CREATE','RELEASE','START','PAUSE','RESUME','COMPLETE','CLOSE'])[FLOOR(RANDOM()*7)::INT + 1];
        v_module := 'workorder';
        v_business_no := v_wo.work_order_no;
        v_detail := jsonb_build_object(
            'action', v_action,
            'product', v_wo.product_code,
            'qty', v_wo.plan_qty,
            'line', v_wo.line_id
        );
        v_time := v_wo.created_time + (RANDOM()*8 || ' hours')::INTERVAL;
        v_ip := '192.168.10.' || (RANDOM()*255)::INT;

        INSERT INTO audit_log (tenant_id, user_id, username, action, module, business_type,
            business_no, detail, ip_address, result, created_time)
        VALUES (
            'default', 1, 'admin', v_action, v_module, v_action,
            v_business_no, v_detail, v_ip, 'success', v_time
        );
    END LOOP;

    -- 异常操作日志
    FOR v_wo IN (SELECT exception_no, reported_time, exception_level FROM exception_record ORDER BY reported_time LIMIT 20)
    LOOP
        v_counter := v_counter + 1;
        v_action := (ARRAY['CREATE','ACCEPT','PROCESS','CLOSE'])[FLOOR(RANDOM()*4)::INT + 1];
        v_detail := jsonb_build_object(
            'action', v_action,
            'level', v_wo.exception_level
        );
        v_time := v_wo.reported_time + (RANDOM()*4 || ' hours')::INTERVAL;
        v_ip := '192.168.10.' || (RANDOM()*255)::INT;
        INSERT INTO audit_log (tenant_id, user_id, username, action, module, business_type,
            business_no, detail, ip_address, result, created_time)
        VALUES (
            'default', 1, 'admin', v_action, 'exception', v_action,
            v_wo.exception_no, v_detail, v_ip, 'success', v_time
        );
    END LOOP;
END $$;

-- ============================================================
-- 13. 班组组长（补全 team.leader_id）
-- ============================================================
UPDATE team t SET leader_id = (
    SELECT u.id FROM sys_user u
    JOIN sys_user_role ur ON ur.user_id = u.id
    JOIN sys_role r ON r.id = ur.role_id
    WHERE r.role_code = 'SHIFT_LEADER' AND u.real_name = t.name || '长'  -- fallback
    LIMIT 1
) WHERE leader_id IS NULL;

-- 退而求其次：直接把每个 team 绑一个 SHIFT_LEADER 用户
DO $$
DECLARE
    v_team RECORD;
    v_user_id BIGINT;
BEGIN
    FOR v_team IN SELECT * FROM team ORDER BY code
    LOOP
        IF v_team.leader_id IS NOT NULL THEN CONTINUE; END IF;
        SELECT u.id INTO v_user_id
        FROM sys_user u
        JOIN sys_user_role ur ON ur.user_id = u.id
        JOIN sys_role r ON r.id = ur.role_id
        WHERE r.role_code = 'SHIFT_LEADER' AND u.status = 'active'
        ORDER BY RANDOM() LIMIT 1;
        IF v_user_id IS NOT NULL THEN
            UPDATE team SET leader_id = v_user_id WHERE id = v_team.id;
        END IF;
    END LOOP;
END $$;

-- ============================================================
-- 14. 数据完整性检查
-- ============================================================
DO $$
DECLARE
    v_users INT; v_roles INT; v_perms INT; v_lines INT; v_teams INT;
    v_employees INT; v_products INT; v_routings INT; v_wo INT;
    v_reports INT; v_defects INT; v_exceptions INT; v_audit INT;
BEGIN
    SELECT COUNT(*) INTO v_users     FROM sys_user;
    SELECT COUNT(*) INTO v_roles     FROM sys_role;
    SELECT COUNT(*) INTO v_perms     FROM sys_permission;
    SELECT COUNT(*) INTO v_lines     FROM production_line;
    SELECT COUNT(*) INTO v_teams     FROM team;
    SELECT COUNT(*) INTO v_employees FROM employee;
    SELECT COUNT(*) INTO v_products  FROM product;
    SELECT COUNT(*) INTO v_routings  FROM routing;
    SELECT COUNT(*) INTO v_wo        FROM work_order;
    SELECT COUNT(*) INTO v_reports   FROM production_report;
    SELECT COUNT(*) INTO v_defects   FROM quality_defect;
    SELECT COUNT(*) INTO v_exceptions FROM exception_record;
    SELECT COUNT(*) INTO v_audit     FROM audit_log;

    RAISE NOTICE '========== Seed Data Summary ==========';
    RAISE NOTICE '  角色     : %', v_roles;
    RAISE NOTICE '  权限     : %', v_perms;
    RAISE NOTICE '  用户     : %', v_users;
    RAISE NOTICE '  产线     : %', v_lines;
    RAISE NOTICE '  班组     : %', v_teams;
    RAISE NOTICE '  员工     : %', v_employees;
    RAISE NOTICE '  产品     : %', v_products;
    RAISE NOTICE '  工艺路线 : %', v_routings;
    RAISE NOTICE '  工单     : %', v_wo;
    RAISE NOTICE '  报工     : %', v_reports;
    RAISE NOTICE '  不良     : %', v_defects;
    RAISE NOTICE '  异常     : %', v_exceptions;
    RAISE NOTICE '  审计     : %', v_audit;
    RAISE NOTICE '=======================================';
    RAISE NOTICE '默认登录密码：所有账号 admin123';
    RAISE NOTICE '  系统管理员 : admin';
    RAISE NOTICE '  生产主管  : mgr';
    RAISE NOTICE '  计划员    : planner01 / planner02';
    RAISE NOTICE '  班组长    : leader_l01 ~ leader_l04';
    RAISE NOTICE '  操作工    : op_l01_01 ~ op_l04_03';
    RAISE NOTICE '  质检员    : qc01 / qc02';
    RAISE NOTICE '  维修员    : maint01 / maint02';
END $$;
