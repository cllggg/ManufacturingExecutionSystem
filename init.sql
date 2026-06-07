-- ============================================================
-- MES System - Database Initialization Script
-- Version: 1.0.0-MVP
-- Database: PostgreSQL 15+
-- ============================================================

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================
-- 1. 系统管理模块
-- ============================================================

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id              BIGSERIAL       PRIMARY KEY,
    username        VARCHAR(50)     NOT NULL,
    password        VARCHAR(200)    NOT NULL,
    real_name       VARCHAR(100),
    phone           VARCHAR(20),
    email           VARCHAR(100),
    avatar          VARCHAR(500),
    role_id         BIGINT,
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by      BIGINT,
    updated_time    TIMESTAMP,
    deleted         INTEGER         NOT NULL DEFAULT 0,
    CONSTRAINT uk_username UNIQUE (username)
);

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role (
    id              BIGSERIAL       PRIMARY KEY,
    role_code       VARCHAR(50)     NOT NULL,
    role_name       VARCHAR(100)    NOT NULL,
    description     VARCHAR(500),
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by      BIGINT,
    updated_time    TIMESTAMP,
    CONSTRAINT uk_role_code UNIQUE (role_code)
);

-- 权限表
CREATE TABLE IF NOT EXISTS sys_permission (
    id              BIGSERIAL       PRIMARY KEY,
    perm_code       VARCHAR(100)    NOT NULL,
    perm_name       VARCHAR(100)    NOT NULL,
    parent_id       BIGINT,
    type            VARCHAR(20)     NOT NULL,       -- menu / button
    path            VARCHAR(200),
    component       VARCHAR(200),
    icon            VARCHAR(100),
    sort_order      INTEGER         DEFAULT 0,
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_perm_code UNIQUE (perm_code)
);

-- 角色-权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id              BIGSERIAL       PRIMARY KEY,
    role_id         BIGINT          NOT NULL,
    permission_id   BIGINT          NOT NULL,
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role(id),
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES sys_permission(id),
    CONSTRAINT uk_rp UNIQUE (role_id, permission_id)
);

-- 用户-角色关联表（一用户多角色；主角色由 sys_user.role_id 标记）
CREATE TABLE IF NOT EXISTS sys_user_role (
    id              BIGSERIAL       PRIMARY KEY,
    user_id         BIGINT          NOT NULL,
    role_id         BIGINT          NOT NULL,
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role(id),
    CONSTRAINT uk_ur UNIQUE (user_id, role_id)
);

-- 权限范围（用于行级数据过滤）：all=全部 / team=本班 / self=本人
ALTER TABLE sys_role ADD COLUMN IF NOT EXISTS data_scope VARCHAR(20) NOT NULL DEFAULT 'all';


-- 操作审计日志表
CREATE TABLE IF NOT EXISTS audit_log (
    id              BIGSERIAL       PRIMARY KEY,
    tenant_id       VARCHAR(50)     NOT NULL,
    user_id         BIGINT          NOT NULL,
    username        VARCHAR(100)    NOT NULL,
    action          VARCHAR(50)     NOT NULL,
    module          VARCHAR(50)     NOT NULL,
    business_type   VARCHAR(50)     NOT NULL,
    business_id     VARCHAR(100),
    business_no     VARCHAR(100),
    detail          JSONB,
    ip_address      VARCHAR(50),
    user_agent      VARCHAR(500),
    result          VARCHAR(20)     NOT NULL DEFAULT 'success',
    error_message   TEXT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW()
);

-- ============================================================
-- 2. 基础资料模块
-- ============================================================

-- 产品表
CREATE TABLE IF NOT EXISTS product (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    spec            VARCHAR(500),
    unit            VARCHAR(20)     NOT NULL DEFAULT '个',
    routing_id      BIGINT,
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    description     VARCHAR(1000),
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by      BIGINT,
    updated_time    TIMESTAMP,
    CONSTRAINT uk_product_code UNIQUE (tenant_id, code)
);

-- 工序表
CREATE TABLE IF NOT EXISTS operation (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    description     VARCHAR(500),
    standard_time   NUMERIC(10,2),                  -- 标准工时（分钟）
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_operation_code UNIQUE (tenant_id, code)
);

-- 工艺路线表
CREATE TABLE IF NOT EXISTS routing (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    product_id      BIGINT,
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    description     VARCHAR(1000),
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by      BIGINT,
    updated_time    TIMESTAMP,
    CONSTRAINT uk_routing_code UNIQUE (tenant_id, code)
);

-- 工艺路线明细表
CREATE TABLE IF NOT EXISTS routing_item (
    id              BIGSERIAL       PRIMARY KEY,
    routing_id      BIGINT          NOT NULL,
    operation_id    BIGINT          NOT NULL,
    seq_no          INTEGER         NOT NULL,
    standard_time   NUMERIC(10,2),
    description     VARCHAR(500),
    CONSTRAINT fk_ri_routing FOREIGN KEY (routing_id) REFERENCES routing(id),
    CONSTRAINT fk_ri_operation FOREIGN KEY (operation_id) REFERENCES operation(id)
);

-- 产线/工位表
CREATE TABLE IF NOT EXISTS production_line (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    type            VARCHAR(30)     NOT NULL DEFAULT 'line',
    parent_id       BIGINT,
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    description     VARCHAR(500),
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_line_code UNIQUE (tenant_id, code)
);

-- 设备表
CREATE TABLE IF NOT EXISTS equipment (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    model           VARCHAR(200),
    line_id         BIGINT,
    status          VARCHAR(30)     NOT NULL DEFAULT 'idle',
    description     VARCHAR(500),
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by      BIGINT,
    updated_time    TIMESTAMP,
    CONSTRAINT uk_equip_code UNIQUE (tenant_id, code)
);

-- 班组表
CREATE TABLE IF NOT EXISTS team (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    line_id         BIGINT,
    leader_id       BIGINT,
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_team_code UNIQUE (tenant_id, code)
);

-- 人员表
CREATE TABLE IF NOT EXISTS employee (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    team_id         BIGINT,
    user_id         BIGINT,
    phone           VARCHAR(20),
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_employee_code UNIQUE (tenant_id, code)
);

-- 不良代码表
CREATE TABLE IF NOT EXISTS defect_code (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    category        VARCHAR(100),
    description     VARCHAR(500),
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_defect_code UNIQUE (tenant_id, code)
);

-- 异常类型表
CREATE TABLE IF NOT EXISTS exception_type (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(100)    NOT NULL,
    name            VARCHAR(200)    NOT NULL,
    level           VARCHAR(10)     NOT NULL DEFAULT 'L2',
    default_handler BIGINT,                             -- 默认处理人（sys_user.id）
    timeout_minutes INTEGER,                            -- 超时分钟数
    description     VARCHAR(500),
    status          VARCHAR(20)     NOT NULL DEFAULT 'active',
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_exception_type_code UNIQUE (tenant_id, code)
);

-- ============================================================
-- 3. 工单管理模块
-- ============================================================

CREATE TABLE IF NOT EXISTS work_order (
    id              BIGSERIAL       PRIMARY KEY,
    work_order_no   VARCHAR(50)     NOT NULL,
    product_id      BIGINT          NOT NULL,
    product_code    VARCHAR(100)    NOT NULL,
    product_name    VARCHAR(200)    NOT NULL,
    routing_id      BIGINT,
    plan_qty        NUMERIC(12,2)   NOT NULL,
    reported_qty    NUMERIC(12,2)   NOT NULL DEFAULT 0,
    good_qty        NUMERIC(12,2)   NOT NULL DEFAULT 0,
    defect_qty      NUMERIC(12,2)   NOT NULL DEFAULT 0,
    line_id         BIGINT          NOT NULL,
    station_id      BIGINT,
    team_id         BIGINT,
    priority        VARCHAR(20)     NOT NULL DEFAULT 'normal',
    status          VARCHAR(30)     NOT NULL DEFAULT 'draft',
    plan_start_time TIMESTAMP,
    plan_end_time   TIMESTAMP,
    actual_start_time TIMESTAMP,
    actual_end_time TIMESTAMP,
    pause_reason    VARCHAR(500),
    cancel_reason   VARCHAR(500),
    remark          VARCHAR(500),
    source          VARCHAR(30)     NOT NULL DEFAULT 'manual',
    source_id       VARCHAR(100),
    overreport_ratio NUMERIC(5,2),
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT          NOT NULL,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by      BIGINT,
    updated_time    TIMESTAMP,
    version         INTEGER         NOT NULL DEFAULT 1,

    CONSTRAINT uk_wo_no UNIQUE (work_order_no),
    CONSTRAINT fk_wo_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_wo_line FOREIGN KEY (line_id) REFERENCES production_line(id),
    CONSTRAINT ck_wo_qty CHECK (plan_qty > 0 AND reported_qty >= 0 AND good_qty >= 0 AND defect_qty >= 0),
    CONSTRAINT ck_wo_status CHECK (status IN ('draft','released','first_piece_pending','in_process','paused','completed','closed','cancelled')),
    CONSTRAINT ck_wo_priority CHECK (priority IN ('urgent','high','normal','low'))
);

-- ============================================================
-- 4. 生产报工模块
-- ============================================================

CREATE TABLE IF NOT EXISTS production_report (
    id              BIGSERIAL       PRIMARY KEY,
    report_no       VARCHAR(50)     NOT NULL,
    work_order_id   BIGINT          NOT NULL,
    operation_id    BIGINT,
    line_id         BIGINT          NOT NULL,
    station_id      BIGINT,
    equipment_id    BIGINT,
    employee_id     BIGINT          NOT NULL,
    report_qty      NUMERIC(12,2)   NOT NULL,
    good_qty        NUMERIC(12,2)   NOT NULL,
    defect_qty      NUMERIC(12,2)   NOT NULL DEFAULT 0,
    report_time     TIMESTAMP       NOT NULL DEFAULT NOW(),
    remark          VARCHAR(500),
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by      BIGINT          NOT NULL,
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_report_no UNIQUE (report_no),
    CONSTRAINT fk_report_wo FOREIGN KEY (work_order_id) REFERENCES work_order(id),
    CONSTRAINT ck_report_qty CHECK (report_qty > 0 AND good_qty >= 0 AND defect_qty >= 0),
    CONSTRAINT ck_report_sum CHECK (good_qty + defect_qty = report_qty)
);

-- ============================================================
-- 5. 质量管理模块
-- ============================================================

CREATE TABLE IF NOT EXISTS quality_defect (
    id                  BIGSERIAL       PRIMARY KEY,
    defect_record_no    VARCHAR(50)     NOT NULL,
    work_order_id       BIGINT          NOT NULL,
    report_id           BIGINT,
    defect_code_id      BIGINT          NOT NULL,
    defect_qty          NUMERIC(12,2)   NOT NULL,
    responsibility_type VARCHAR(30)     NOT NULL,
    disposition         VARCHAR(30)     NOT NULL,
    reason_desc         VARCHAR(1000),
    operation_id        BIGINT,
    line_id             BIGINT,
    station_id          BIGINT,
    equipment_id        BIGINT,
    attachment_url      VARCHAR(500),
    tenant_id           VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by          BIGINT          NOT NULL,
    created_time        TIMESTAMP       NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_defect_no UNIQUE (defect_record_no),
    CONSTRAINT fk_defect_wo FOREIGN KEY (work_order_id) REFERENCES work_order(id),
    CONSTRAINT fk_defect_code FOREIGN KEY (defect_code_id) REFERENCES defect_code(id),
    CONSTRAINT ck_defect_qty CHECK (defect_qty > 0),
    CONSTRAINT ck_defect_resp CHECK (responsibility_type IN ('material','process','design','other')),
    CONSTRAINT ck_defect_disp CHECK (disposition IN ('rework','scrap','concession','pending'))
);

-- ============================================================
-- 6. 异常管理模块
-- ============================================================

CREATE TABLE IF NOT EXISTS exception_record (
    id                  BIGSERIAL       PRIMARY KEY,
    exception_no        VARCHAR(50)     NOT NULL,
    exception_type_id   BIGINT          NOT NULL,
    exception_level     VARCHAR(10)     NOT NULL,
    work_order_id       BIGINT,
    line_id             BIGINT,
    station_id          BIGINT,
    equipment_id        BIGINT,
    description         TEXT            NOT NULL,
    attachment_url      VARCHAR(500),
    status              VARCHAR(30)     NOT NULL DEFAULT 'pending',
    is_paused_work_order BOOLEAN        NOT NULL DEFAULT FALSE,
    reported_by         BIGINT          NOT NULL,
    reported_time       TIMESTAMP       NOT NULL DEFAULT NOW(),
    assigned_to         BIGINT,
    assigned_time       TIMESTAMP,
    accepted_time       TIMESTAMP,
    process_result      TEXT,
    closed_by           BIGINT,
    closed_time         TIMESTAMP,
    timeout_at          TIMESTAMP,
    timeout_notified    BOOLEAN         NOT NULL DEFAULT FALSE,
    tenant_id           VARCHAR(50)     NOT NULL DEFAULT 'default',

    CONSTRAINT uk_exception_no UNIQUE (exception_no),
    CONSTRAINT fk_exp_type FOREIGN KEY (exception_type_id) REFERENCES exception_type(id),
    CONSTRAINT ck_exp_level CHECK (exception_level IN ('L1','L2','L3','L4')),
    CONSTRAINT ck_exp_status CHECK (status IN ('pending','accepted','processed','closed'))
);

-- ============================================================
-- 6.5 物料消耗记录模块（V4.0）
-- ============================================================
CREATE TABLE IF NOT EXISTS material_consumption (
    id                  BIGSERIAL       PRIMARY KEY,
    report_id           BIGINT          NOT NULL,
    work_order_id       BIGINT          NOT NULL,
    operation_id        BIGINT,
    material_code       VARCHAR(100)    NOT NULL,
    material_name       VARCHAR(200)    NOT NULL,
    material_lot_no     VARCHAR(100),
    consumption_qty     NUMERIC(12,4)   NOT NULL,
    unit                VARCHAR(20)     NOT NULL DEFAULT '个',
    standard_qty        NUMERIC(12,4),
    deviation_qty       NUMERIC(12,4),
    remark              VARCHAR(500),
    tenant_id           VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by          BIGINT          NOT NULL,
    created_time        TIMESTAMP       NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_mc_report FOREIGN KEY (report_id) REFERENCES production_report(id),
    CONSTRAINT fk_mc_wo FOREIGN KEY (work_order_id) REFERENCES work_order(id),
    CONSTRAINT ck_mc_qty CHECK (consumption_qty > 0)
);

-- ============================================================
-- Indexes for performance
-- ============================================================

-- Work order indexes
CREATE INDEX IF NOT EXISTS idx_wo_tenant_status ON work_order(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_wo_tenant_line ON work_order(tenant_id, line_id);
CREATE INDEX IF NOT EXISTS idx_wo_tenant_created ON work_order(tenant_id, created_time);
CREATE INDEX IF NOT EXISTS idx_wo_status ON work_order(status);
CREATE INDEX IF NOT EXISTS idx_wo_team ON work_order(team_id);

-- Report indexes
CREATE INDEX IF NOT EXISTS idx_report_wo ON production_report(work_order_id);
CREATE INDEX IF NOT EXISTS idx_report_tenant_time ON production_report(tenant_id, report_time);
CREATE INDEX IF NOT EXISTS idx_report_employee ON production_report(employee_id);
CREATE INDEX IF NOT EXISTS idx_report_line ON production_report(line_id);

-- Defect indexes
CREATE INDEX IF NOT EXISTS idx_defect_wo ON quality_defect(work_order_id);
CREATE INDEX IF NOT EXISTS idx_defect_code ON quality_defect(defect_code_id);
CREATE INDEX IF NOT EXISTS idx_defect_tenant_time ON quality_defect(tenant_id, created_time);
CREATE INDEX IF NOT EXISTS idx_defect_lot ON quality_defect(lot_no);
CREATE INDEX IF NOT EXISTS idx_defect_line ON quality_defect(line_id);

-- Exception indexes
CREATE INDEX IF NOT EXISTS idx_exp_tenant_status ON exception_record(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_exp_wo ON exception_record(work_order_id);
CREATE INDEX IF NOT EXISTS idx_exp_line ON exception_record(line_id);
CREATE INDEX IF NOT EXISTS idx_exp_timeout ON exception_record(status, timeout_at)
    WHERE status IN ('pending', 'accepted') AND timeout_at IS NOT NULL;

-- Audit log indexes
CREATE INDEX IF NOT EXISTS idx_audit_tenant_time ON audit_log(tenant_id, created_time);
CREATE INDEX IF NOT EXISTS idx_audit_business ON audit_log(business_no);

-- ============================================================
-- Seed Data - Default Roles and Admin User
-- ============================================================

-- 注：标准 7 角色（全部大写）由 init-rbac.sql / seed-data.sql 写入；
-- 早期 init.sql 写入的小写角色（admin/prod_mgr/...）已在生产清理脚本中移除。

-- Default admin user (password: admin123, BCrypt encoded)
-- 主角色 = SYS_ADMIN（标准大写角色）
INSERT INTO sys_user (username, password, real_name, role_id, status) VALUES
    ('admin', '$2b$12$yBWFgTht9OIfGnwc1T8iceeK1PVX5WOM5n2NxPhp/RJ3WgKeBxwuu', '系统管理员',
     (SELECT id FROM sys_role WHERE role_code='SYS_ADMIN'), 'active')
ON CONFLICT (username) DO NOTHING;

-- Default defect codes
INSERT INTO defect_code (code, name, category, description, tenant_id) VALUES
    -- V3.11 报工自动建不良的占位代码(由 ProductionReportService 反查 code='AUTO_PENDING')
    ('AUTO_PENDING', '报工自动占位', '系统', '由报工自动生成的待补充不良记录的占位代码,需后续在不良登记中补充真实不良信息', 'default'),
    ('SIZE_OVER', '尺寸超差', '尺寸', '产品尺寸超出公差范围', 'default'),
    ('SURFACE_SCRATCH', '表面划伤', '外观', '产品表面存在划痕', 'default'),
    ('SURFACE_RUST', '表面生锈', '外观', '产品表面出现锈迹', 'default'),
    ('CRACK', '裂纹', '材料', '产品出现裂纹', 'default'),
    ('DEFORMATION', '变形', '材料', '产品发生形变', 'default'),
    ('THREAD_BAD', '螺纹不良', '加工', '螺纹加工不符合要求', 'default'),
    ('BURR', '毛刺', '加工', '产品边缘有毛刺', 'default'),
    ('ASSEMBLY_MISMATCH', '装配不匹配', '装配', '装配后间隙/配合不符合要求', 'default')
ON CONFLICT (tenant_id, code) DO NOTHING;

-- Default exception types
INSERT INTO exception_type (code, name, level, timeout_minutes, description, tenant_id) VALUES
    ('MATERIAL_SHORTAGE', '物料短缺', 'L1', NULL, '生产物料暂时短缺', 'default'),
    ('TOOL_WEAR', '工具磨损', 'L1', NULL, '生产工具磨损需要更换', 'default'),
    ('EQUIPMENT_MINOR', '设备小故障', 'L2', 30, '设备出现可快速修复的小故障', 'default'),
    ('QUALITY_DEVIATION', '质量偏差', 'L2', 30, '产品质量出现偏差，需评估', 'default'),
    ('LINE_STOPPAGE', '产线停线', 'L3', 15, '产线非计划停止', 'default'),
    ('BATCH_DEFECT', '批量不良', 'L3', 15, '出现批量性质量不良', 'default'),
    ('SAFETY_ACCIDENT', '安全事故', 'L4', 5, '发生安全生产事故', 'default'),
    ('EQUIPMENT_DAMAGE', '设备严重损坏', 'L4', 5, '设备严重损坏需要大修', 'default')
ON CONFLICT (tenant_id, code) DO NOTHING;

COMMENT ON TABLE work_order IS '工单表 - 生产执行的核心实体';
COMMENT ON TABLE production_report IS '报工记录表 - 每次报工的明细数据';
COMMENT ON TABLE quality_defect IS '不良记录表 - 记录每笔不良的明细信息';

-- ========== V3.11 序列号主数据表 ==========
-- 取代 V3.x 通过 attachmentUrl 模糊匹配 SN 的方案,提供独立、按工单/报工精确反查
CREATE TABLE IF NOT EXISTS serial_number (
    id              BIGSERIAL       PRIMARY KEY,
    serial_no       VARCHAR(100)    NOT NULL,
    product_id      BIGINT          NOT NULL,
    work_order_id   BIGINT,
    report_id       BIGINT,
    lot_no          VARCHAR(100),
    line_id         BIGINT,
    status          VARCHAR(30)     NOT NULL DEFAULT 'produced',  -- produced/inspected/shipped/recalled/scrapped
    quality_status  VARCHAR(20)     NOT NULL DEFAULT 'unknown',  -- good/defect/rework/pending
    produced_time   TIMESTAMP,
    inspected_time  TIMESTAMP,
    shipped_time    TIMESTAMP,
    customer        VARCHAR(200),
    remark          VARCHAR(500),
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_time    TIMESTAMP       NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, serial_no)
);
CREATE INDEX IF NOT EXISTS idx_serial_wo    ON serial_number(work_order_id);
CREATE INDEX IF NOT EXISTS idx_serial_lot   ON serial_number(lot_no);
CREATE INDEX IF NOT EXISTS idx_serial_prod  ON serial_number(product_id);
COMMENT ON TABLE serial_number IS '序列号主数据表 - 每件产品的唯一身份,支持精准追溯与召回';
COMMENT ON TABLE exception_record IS '异常记录表 - 生产异常的全生命周期记录';

-- ========== V3.11 设备维护计划表 ==========
CREATE TABLE IF NOT EXISTS equipment_maintenance_plan (
    id                  BIGSERIAL       PRIMARY KEY,
    equipment_id        BIGINT          NOT NULL,
    plan_type           VARCHAR(30)     NOT NULL,         -- daily/weekly/monthly/quarterly/condition
    plan_name           VARCHAR(200)    NOT NULL,
    description         VARCHAR(500),
    cycle_days          INTEGER,                          -- 间隔天数;null 表示按条件触发
    next_due_time       TIMESTAMP,                        -- 下次执行时间
    last_done_time      TIMESTAMP,                        -- 上次执行时间
    status              VARCHAR(20)     NOT NULL DEFAULT 'active',
    notify_before_min   INTEGER         NOT NULL DEFAULT 60,
    created_by          BIGINT,
    created_time        TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by          BIGINT,
    updated_time        TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_eqm_eq    ON equipment_maintenance_plan(equipment_id);
CREATE INDEX IF NOT EXISTS idx_eqm_due   ON equipment_maintenance_plan(next_due_time);
COMMENT ON TABLE equipment_maintenance_plan IS '设备维护计划 - V3.11 设备健康度预警基础数据';

-- ========== V3.11 设备预警事件表 ==========
CREATE TABLE IF NOT EXISTS equipment_alert_event (
    id              BIGSERIAL       PRIMARY KEY,
    equipment_id    BIGINT          NOT NULL,
    alert_type      VARCHAR(50)     NOT NULL,             -- maintenance_due/oee_decline/exception_burst
    severity        VARCHAR(20)     NOT NULL DEFAULT 'warn', -- info/warn/error
    title           VARCHAR(200)    NOT NULL,
    content         VARCHAR(2000),
    status          VARCHAR(20)     NOT NULL DEFAULT 'open', -- open/acknowledged/resolved
    triggered_at    TIMESTAMP       NOT NULL DEFAULT NOW(),
    resolved_at     TIMESTAMP,
    resolved_by     BIGINT,
    tenant_id       VARCHAR(50)     NOT NULL DEFAULT 'default'
);
CREATE INDEX IF NOT EXISTS idx_eqa_eq    ON equipment_alert_event(equipment_id);
CREATE INDEX IF NOT EXISTS idx_eqa_st    ON equipment_alert_event(status);
COMMENT ON TABLE equipment_alert_event IS '设备预警事件表 - 记录维护到期/OEE下滑/异常爆发等预警';

-- ============================================================
-- 表结构进化：ALTER TABLE 补列（V3.13 字段对齐）
-- 确保 MyBatis-Plus 实体映射与数据库列一致
-- ============================================================

-- work_order: V3.3 批次号
ALTER TABLE work_order ADD COLUMN IF NOT EXISTS lot_no VARCHAR(100);
ALTER TABLE work_order ADD COLUMN IF NOT EXISTS pause_type VARCHAR(30);
-- V4.1 暂停前状态，用于恢复时精确还原
ALTER TABLE work_order ADD COLUMN IF NOT EXISTS pre_pause_status VARCHAR(30);
CREATE INDEX IF NOT EXISTS idx_wo_lot ON work_order(lot_no);

-- production_report: V3.3 幂等键 + 批次号
ALTER TABLE production_report ADD COLUMN IF NOT EXISTS lot_no VARCHAR(100);
ALTER TABLE production_report ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(100);
CREATE INDEX IF NOT EXISTS idx_report_lot ON production_report(lot_no);
CREATE UNIQUE INDEX IF NOT EXISTS uk_report_idempotency ON production_report(idempotency_key) WHERE idempotency_key IS NOT NULL;

-- quality_defect: V3.3 返工 + 严重度 + 批次号 + 自动标记
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS severity VARCHAR(20) NOT NULL DEFAULT 'minor';
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_status VARCHAR(20) NOT NULL DEFAULT 'none';
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_by BIGINT;
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_time TIMESTAMP;
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_result VARCHAR(1000);
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS lot_no VARCHAR(100);
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS auto_from_report BOOLEAN NOT NULL DEFAULT FALSE;

-- exception_record: V3.3 升级链 + 根因 + 影响评估
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS current_level VARCHAR(10) NOT NULL DEFAULT 'L1';
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS escalate_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS last_escalate_time TIMESTAMP;
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS root_cause VARCHAR(50);
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS impact_downtime_minutes INTEGER NOT NULL DEFAULT 0;
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS impact_qty NUMERIC(12,2) NOT NULL DEFAULT 0;

-- ============================================================
-- V3.4 召回模块（批次追溯与召回）
-- ============================================================
CREATE TABLE IF NOT EXISTS recall_record (
    id                  BIGSERIAL       PRIMARY KEY,
    recall_no           VARCHAR(40)     NOT NULL,
    lot_no              VARCHAR(50)     NOT NULL,
    status              VARCHAR(20)     NOT NULL DEFAULT 'draft',
    level               VARCHAR(20)     NOT NULL DEFAULT 'normal',
    reason              TEXT            NOT NULL,
    reason_type         VARCHAR(30),
    initiator_id        BIGINT          NOT NULL,
    initiator_name      VARCHAR(100),
    owner_id            BIGINT,
    owner_name          VARCHAR(100),
    notify_scope        VARCHAR(500),
    total_work_orders   INTEGER         NOT NULL DEFAULT 0,
    total_reports       INTEGER         NOT NULL DEFAULT 0,
    total_defects       INTEGER         NOT NULL DEFAULT 0,
    total_exceptions    INTEGER         NOT NULL DEFAULT 0,
    total_impact_qty    NUMERIC(12,2)   NOT NULL DEFAULT 0,
    plan_complete_time  TIMESTAMP,
    actual_complete_time TIMESTAMP,
    result_note         TEXT,
    tenant_id           VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_by          BIGINT          NOT NULL,
    created_time        TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by          BIGINT,
    updated_time        TIMESTAMP,
    CONSTRAINT uk_recall_no UNIQUE (tenant_id, recall_no),
    CONSTRAINT ck_recall_status CHECK (status IN ('draft','in_progress','completed','closed','cancelled')),
    CONSTRAINT ck_recall_level CHECK (level IN ('urgent','high','normal'))
);
CREATE INDEX IF NOT EXISTS idx_recall_lot ON recall_record(lot_no);
CREATE INDEX IF NOT EXISTS idx_recall_status ON recall_record(tenant_id, status);

CREATE TABLE IF NOT EXISTS recall_item (
    id                  BIGSERIAL       PRIMARY KEY,
    recall_id           BIGINT          NOT NULL,
    item_type           VARCHAR(20)     NOT NULL,
    item_id             BIGINT          NOT NULL,
    ref_no              VARCHAR(100),
    lot_no              VARCHAR(50),
    snapshot_qty        NUMERIC(12,2),
    snapshot_status     VARCHAR(30),
    snapshot_meta       TEXT,
    included            INTEGER         NOT NULL DEFAULT 1,
    handle_status       VARCHAR(20)     NOT NULL DEFAULT 'pending',
    handle_note         TEXT,
    handle_time         TIMESTAMP,
    handled_by          BIGINT,
    tenant_id           VARCHAR(50)     NOT NULL DEFAULT 'default',
    created_time        TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_time        TIMESTAMP,
    CONSTRAINT fk_recall_item_recall FOREIGN KEY (recall_id) REFERENCES recall_record(id) ON DELETE CASCADE,
    CONSTRAINT ck_recall_item_type CHECK (item_type IN ('work_order','report','defect','exception')),
    CONSTRAINT ck_recall_handle_status CHECK (handle_status IN ('pending','in_progress','handled','skipped'))
);
CREATE INDEX IF NOT EXISTS idx_recall_item_recall ON recall_item(recall_id);