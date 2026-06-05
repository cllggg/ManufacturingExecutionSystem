-- ============================================================
-- MES V3.3 严谨性 P0 整改 - 数据库迁移脚本
-- 日期: 2026-06-05
-- 描述: 工单批次号、报工幂等键、报工/不良批次号、
--       不良严重度与返工闭环、异常升级链
-- 兼容: PostgreSQL
-- 幂等: 使用 IF NOT EXISTS, 可重复执行
-- ============================================================

-- 1. 工单批次号(用于批次追溯/召回)
ALTER TABLE work_order ADD COLUMN IF NOT EXISTS lot_no VARCHAR(50);
COMMENT ON COLUMN work_order.lot_no IS '批次号：用于批次级追溯与召回';

-- 2. 报工表：幂等键 + 批次号
ALTER TABLE production_report ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(64);
ALTER TABLE production_report ADD COLUMN IF NOT EXISTS lot_no VARCHAR(50);
CREATE UNIQUE INDEX IF NOT EXISTS uk_report_idem ON production_report(tenant_id, idempotency_key)
  WHERE idempotency_key IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_report_lot ON production_report(lot_no);
COMMENT ON COLUMN production_report.idempotency_key IS '幂等键：断网重试时 30 分钟内同 key 仅入库一次';
COMMENT ON COLUMN production_report.lot_no IS '批次号：与工单 lot_no 同步，便于批次追溯';

-- 3. 不良记录：严重度 + 返工闭环 + 批次号
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS severity VARCHAR(20) DEFAULT 'minor';
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_status VARCHAR(20) DEFAULT 'none';
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_by BIGINT;
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_time TIMESTAMP;
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS rework_result TEXT;
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS lot_no VARCHAR(50);
ALTER TABLE quality_defect ADD COLUMN IF NOT EXISTS auto_from_report BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS idx_defect_severity ON quality_defect(severity);
CREATE INDEX IF NOT EXISTS idx_defect_rework_status ON quality_defect(rework_status);
CREATE INDEX IF NOT EXISTS idx_defect_lot ON quality_defect(lot_no);
COMMENT ON COLUMN quality_defect.severity IS '严重度: critical/major/minor';
COMMENT ON COLUMN quality_defect.rework_status IS '返工状态: none/in_progress/completed/failed(disposition=rework 必填)';
COMMENT ON COLUMN quality_defect.rework_by IS '复检人 user_id';
COMMENT ON COLUMN quality_defect.rework_time IS '复检时间';
COMMENT ON COLUMN quality_defect.rework_result IS '复检结论/措施';
COMMENT ON COLUMN quality_defect.lot_no IS '批次号';
COMMENT ON COLUMN quality_defect.auto_from_report IS '是否由报工自动生成(disposition=pending 待补充登记)';

-- 4. 异常记录：升级链 + 根因 + 影响度
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS current_level VARCHAR(10);
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS escalate_count INT NOT NULL DEFAULT 0;
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS last_escalate_time TIMESTAMP;
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS root_cause VARCHAR(50);
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS impact_downtime_minutes INT;
ALTER TABLE exception_record ADD COLUMN IF NOT EXISTS impact_qty NUMERIC(12,2);
COMMENT ON COLUMN exception_record.current_level IS '当前等级(随升级变化),初始等于 exception_level';
COMMENT ON COLUMN exception_record.escalate_count IS '已升级次数';
COMMENT ON COLUMN exception_record.last_escalate_time IS '最近一次升级时间';
COMMENT ON COLUMN exception_record.root_cause IS '根因分类: equipment/material/process/quality/human/other';
COMMENT ON COLUMN exception_record.impact_downtime_minutes IS '影响停机时长(分钟)';
COMMENT ON COLUMN exception_record.impact_qty IS '影响数量(件)';

-- 5. 设备表：状态字段已存在(idle/running/down/maintenance),确认无 NULL
UPDATE equipment SET status = 'idle' WHERE status IS NULL OR status = 'active';
-- 兼容老数据:历史 'active' 视为 'idle' 运行中

-- 6. 索引:异常升级扫描 + 设备状态看板
CREATE INDEX IF NOT EXISTS idx_exp_level_status ON exception_record(current_level, status);
CREATE INDEX IF NOT EXISTS idx_exp_last_escalate ON exception_record(last_escalate_time) WHERE escalate_count > 0;
CREATE INDEX IF NOT EXISTS idx_equipment_status ON equipment(status);
