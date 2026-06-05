-- ============================================================
-- MES V3.4 批次追溯与召回 - 数据库迁移脚本
-- 日期: 2026-06-05
-- 描述: 新增 recall_record(召回单) + recall_item(召回明细)
-- 兼容: PostgreSQL
-- 幂等: 使用 IF NOT EXISTS, 可重复执行
-- ============================================================

-- 1. 召回单主表
CREATE TABLE IF NOT EXISTS recall_record (
    id BIGSERIAL PRIMARY KEY,
    recall_no VARCHAR(40) NOT NULL,
    lot_no VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'draft',
    level VARCHAR(20) NOT NULL DEFAULT 'normal',
    reason VARCHAR(500),
    reason_type VARCHAR(50),
    initiator_id BIGINT,
    initiator_name VARCHAR(100),
    owner_id BIGINT,
    owner_name VARCHAR(100),
    notify_scope VARCHAR(500),
    total_work_orders INT NOT NULL DEFAULT 0,
    total_reports INT NOT NULL DEFAULT 0,
    total_defects INT NOT NULL DEFAULT 0,
    total_exceptions INT NOT NULL DEFAULT 0,
    total_impact_qty NUMERIC(14,2) NOT NULL DEFAULT 0,
    plan_complete_time TIMESTAMP,
    actual_complete_time TIMESTAMP,
    result_note TEXT,
    tenant_id VARCHAR(40) NOT NULL DEFAULT 'default',
    created_by BIGINT,
    created_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by BIGINT,
    updated_time TIMESTAMP,
    CONSTRAINT uk_recall_no UNIQUE (tenant_id, recall_no)
);
CREATE INDEX IF NOT EXISTS idx_recall_lot ON recall_record(lot_no);
CREATE INDEX IF NOT EXISTS idx_recall_status ON recall_record(status);
CREATE INDEX IF NOT EXISTS idx_recall_level ON recall_record(level);
CREATE INDEX IF NOT EXISTS idx_recall_created ON recall_record(created_time);
COMMENT ON TABLE recall_record IS '批次召回单：V3.4 客诉/质量异常触发的批次级召回';
COMMENT ON COLUMN recall_record.recall_no IS '召回单号: RC-yymmdd-####';
COMMENT ON COLUMN recall_record.lot_no IS '批次号: 主追溯键';
COMMENT ON COLUMN recall_record.status IS '状态: draft/in_progress/completed/closed/cancelled';
COMMENT ON COLUMN recall_record.level IS '级别: urgent/high/normal';
COMMENT ON COLUMN recall_record.reason IS '召回原因(客诉描述)';
COMMENT ON COLUMN recall_record.reason_type IS '原因类型: customer_complaint/quality_risk/regulatory/supplier';
COMMENT ON COLUMN recall_record.initiator_id IS '发起人 user_id';
COMMENT ON COLUMN recall_record.owner_id IS '处理负责人 user_id';
COMMENT ON COLUMN recall_record.notify_scope IS '通知范围(角色/部门/用户,逗号分隔)';
COMMENT ON COLUMN recall_record.total_impact_qty IS '受影响总数量(件)';
COMMENT ON COLUMN recall_record.result_note IS '召回处理结果/总结';

-- 2. 召回明细表
CREATE TABLE IF NOT EXISTS recall_item (
    id BIGSERIAL PRIMARY KEY,
    recall_id BIGINT NOT NULL,
    item_type VARCHAR(20) NOT NULL,
    item_id BIGINT NOT NULL,
    ref_no VARCHAR(60),
    lot_no VARCHAR(50),
    snapshot_qty NUMERIC(14,2),
    snapshot_status VARCHAR(20),
    snapshot_meta TEXT,
    included SMALLINT NOT NULL DEFAULT 1,
    handle_status VARCHAR(20) NOT NULL DEFAULT 'pending',
    handle_note VARCHAR(500),
    handle_time TIMESTAMP,
    handled_by BIGINT,
    tenant_id VARCHAR(40) NOT NULL DEFAULT 'default',
    created_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_recall_item_rid ON recall_item(recall_id);
CREATE INDEX IF NOT EXISTS idx_recall_item_type ON recall_item(item_type);
CREATE INDEX IF NOT EXISTS idx_recall_item_lot ON recall_item(lot_no);
COMMENT ON TABLE recall_item IS '召回单明细：记录召回影响的工单/报工/不良/异常';
COMMENT ON COLUMN recall_item.item_type IS '明细类型: work_order/report/defect/exception';
COMMENT ON COLUMN recall_item.item_id IS '明细主键ID(对应原表)';
COMMENT ON COLUMN recall_item.ref_no IS '单据号冗余(便于列表显示)';
COMMENT ON COLUMN recall_item.snapshot_qty IS '快照数量(报工/不良的数量等)';
COMMENT ON COLUMN recall_item.snapshot_status IS '快照状态(召回时的原状态)';
COMMENT ON COLUMN recall_item.snapshot_meta IS '快照摘要(JSON,产品/产线/时间等)';
COMMENT ON COLUMN recall_item.included IS '是否纳入召回范围(0=否/1=是)';
COMMENT ON COLUMN recall_item.handle_status IS '处理状态: pending/in_progress/handled/skipped';
COMMENT ON COLUMN recall_item.handle_note IS '处理说明';
COMMENT ON COLUMN recall_item.handled_by IS '处理人 user_id';

-- 3. 给 recall_item 添加外键(逻辑外键,避免强约束锁表)
-- 备注: 不加 FK 以保持 recall_record 删除时不被阻塞
