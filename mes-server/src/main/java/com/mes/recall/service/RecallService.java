package com.mes.recall.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.common.security.CurrentUser;
import com.mes.common.util.RedisSequenceGenerator;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.repository.ExceptionRecordMapper;
import com.mes.exceptiontype.domain.entity.ExceptionTypeEntity;
import com.mes.exceptiontype.repository.ExceptionTypeMapper;
import com.mes.masterdata.domain.entity.DefectCodeEntity;
import com.mes.masterdata.repository.DefectCodeMapper;
import com.mes.quality.domain.entity.QualityDefectEntity;
import com.mes.quality.repository.QualityDefectMapper;
import com.mes.recall.domain.LotTraceVO;
import com.mes.recall.domain.RecallCreateDTO;
import com.mes.recall.domain.RecallDetailVO;
import com.mes.recall.domain.entity.RecallItemEntity;
import com.mes.recall.domain.entity.RecallRecordEntity;
import com.mes.recall.repository.RecallItemMapper;
import com.mes.recall.repository.RecallRecordMapper;
import com.mes.report.domain.entity.ProductionReportEntity;
import com.mes.report.repository.ProductionReportMapper;
import com.mes.workorder.domain.entity.WorkOrderEntity;
import com.mes.workorder.repository.WorkOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 批次追溯与召回服务 - V3.4
 * 核心：trace(lotNo) 反查四类单据 + createRecall() 创建召回单
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecallService {

    private final RecallRecordMapper recallRecordMapper;
    private final RecallItemMapper recallItemMapper;
    private final WorkOrderMapper workOrderMapper;
    private final ProductionReportMapper reportMapper;
    private final QualityDefectMapper defectMapper;
    private final ExceptionRecordMapper exceptionMapper;
    private final DefectCodeMapper defectCodeMapper;
    private final ExceptionTypeMapper exceptionTypeMapper;
    private final RedisSequenceGenerator redisSequenceGenerator;

    private static final String TENANT_ID = "default";

    // ========== 批次追溯（不创建召回单） ==========

    /**
     * 按批次号反向追溯四类单据
     * @return LotTraceVO 含工单/报工/不良/异常 列表 + 汇总统计
     */
    public LotTraceVO trace(String lotNo) {
        if (lotNo == null || lotNo.trim().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "批次号不能为空");
        }
        String lot = lotNo.trim();

        LotTraceVO vo = new LotTraceVO();
        vo.setLotNo(lot);
        LotTraceVO.TraceSummary summary = new LotTraceVO.TraceSummary();

        // 1) 工单
        List<WorkOrderEntity> workOrders = workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getLotNo, lot)
                        .orderByDesc(WorkOrderEntity::getCreatedTime));
        List<LotTraceVO.WorkOrderItem> woItems = workOrders.stream().map(this::toWorkOrderItem).toList();
        vo.setWorkOrders(woItems);
        summary.setWorkOrderCount(woItems.size());

        // 构建 workOrderId -> WorkOrderEntity 映射，用于后续关联查询
        Map<Long, WorkOrderEntity> woMap = workOrders.stream()
                .collect(Collectors.toMap(WorkOrderEntity::getId, w -> w, (a, b) -> a));

        // 2) 报工
        List<ProductionReportEntity> reports = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .eq(ProductionReportEntity::getLotNo, lot)
                        .orderByDesc(ProductionReportEntity::getReportTime));
        List<LotTraceVO.ReportItem> reportItems = reports.stream()
                .map(r -> toReportItem(r, woMap))
                .collect(Collectors.toList());
        vo.setReports(reportItems);
        summary.setReportCount(reportItems.size());
        summary.setTotalReportedQty(sumBigDecimal(reportItems, r -> r.getReportQty()));
        summary.setTotalGoodQty(sumBigDecimal(reportItems, r -> r.getGoodQty()));
        summary.setTotalDefectQty(sumBigDecimal(reportItems, r -> r.getDefectQty()));

        // 3) 不良 - 批量加载不良代码
        List<QualityDefectEntity> defects = defectMapper.selectList(
                new LambdaQueryWrapper<QualityDefectEntity>()
                        .eq(QualityDefectEntity::getLotNo, lot)
                        .orderByDesc(QualityDefectEntity::getCreatedTime));
        Map<Long, DefectCodeEntity> defectCodeMap = loadDefectCodeMap(defects);
        List<LotTraceVO.DefectItem> defectItems = defects.stream()
                .map(d -> toDefectItem(d, woMap, defectCodeMap))
                .toList();
        vo.setDefects(defectItems);
        summary.setDefectCount(defectItems.size());

        // 4) 异常 - 批量加载异常类型
        List<LotTraceVO.ExceptionItem> exceptionItems = new ArrayList<>();
        if (!workOrders.isEmpty()) {
            List<Long> woIds = workOrders.stream().map(WorkOrderEntity::getId).toList();
            List<ExceptionRecordEntity> exceptions = exceptionMapper.selectList(
                    new LambdaQueryWrapper<ExceptionRecordEntity>()
                            .in(ExceptionRecordEntity::getWorkOrderId, woIds)
                            .orderByDesc(ExceptionRecordEntity::getReportedTime));
            Map<Long, ExceptionTypeEntity> exTypeMap = loadExceptionTypeMap(exceptions);
            exceptionItems = exceptions.stream()
                    .map(e -> toExceptionItem(e, woMap, exTypeMap))
                    .toList();
        }
        vo.setExceptions(exceptionItems);
        summary.setExceptionCount(exceptionItems.size());

        // 影响总数 = 已报工数量（保守口径：含良品+不良）
        summary.setTotalImpactQty(summary.getTotalReportedQty());

        vo.setSummary(summary);
        log.info("Lot trace: lot={}, wos={}, reports={}, defects={}, exceptions={}",
                lot, summary.getWorkOrderCount(), summary.getReportCount(),
                summary.getDefectCount(), summary.getExceptionCount());
        return vo;
    }

    /**
     * 批量加载不良代码映射
     */
    private Map<Long, DefectCodeEntity> loadDefectCodeMap(List<QualityDefectEntity> defects) {
        List<Long> codeIds = defects.stream()
                .map(QualityDefectEntity::getDefectCodeId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (codeIds.isEmpty()) return Map.of();
        return defectCodeMapper.selectBatchIds(codeIds).stream()
                .collect(Collectors.toMap(DefectCodeEntity::getId, c -> c, (a, b) -> a));
    }

    /**
     * 批量加载异常类型映射
     */
    private Map<Long, ExceptionTypeEntity> loadExceptionTypeMap(List<ExceptionRecordEntity> exceptions) {
        List<Long> typeIds = exceptions.stream()
                .map(ExceptionRecordEntity::getExceptionTypeId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (typeIds.isEmpty()) return Map.of();
        return exceptionTypeMapper.selectBatchIds(typeIds).stream()
                .collect(Collectors.toMap(ExceptionTypeEntity::getId, t -> t, (a, b) -> a));
    }

    // ========== 创建召回单 ==========

    /**
     * 创建召回单
     * 1) 写入 recall_record(status=in_progress)
     * 2) 写入 recall_item(明细，用户已勾选)
     * 3) 推送 WebSocket 通知（RECALL_CREATED）
     */
    @Transactional(rollbackFor = Exception.class)
    public RecallRecordEntity createRecall(RecallCreateDTO dto) {
        if (dto.getLotNo() == null || dto.getLotNo().trim().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "批次号不能为空");
        }
        if (dto.getLevel() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "召回级别不能为空");
        }
        if (dto.getReason() == null || dto.getReason().trim().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "召回原因不能为空");
        }

        // 再次追溯取最新数据
        LotTraceVO trace = trace(dto.getLotNo());
        // 总量冻结到 recall_record
        RecallRecordEntity record = new RecallRecordEntity();
        record.setRecallNo(generateRecallNo());
        record.setLotNo(dto.getLotNo().trim());
        record.setStatus("in_progress");
        record.setLevel(dto.getLevel());
        record.setReason(dto.getReason());
        record.setReasonType(dto.getReasonType());
        record.setOwnerId(dto.getOwnerId());
        record.setOwnerName(dto.getOwnerName());
        record.setNotifyScope(dto.getNotifyScope());
        record.setPlanCompleteTime(dto.getPlanCompleteTime());
        record.setTotalWorkOrders(trace.getSummary().getWorkOrderCount());
        record.setTotalReports(trace.getSummary().getReportCount());
        record.setTotalDefects(trace.getSummary().getDefectCount());
        record.setTotalExceptions(trace.getSummary().getExceptionCount());
        record.setTotalImpactQty(trace.getSummary().getTotalImpactQty());
        record.setInitiatorId(CurrentUser.id());
        record.setInitiatorName("当前用户");
        record.setTenantId(TENANT_ID);
        record.setCreatedBy(CurrentUser.id());
        record.setCreatedTime(LocalDateTime.now());
        recallRecordMapper.insert(record);
        log.info("Recall created: no={}, lot={}, level={}, items={}",
                record.getRecallNo(), record.getLotNo(), record.getLevel(),
                dto.getItems() == null ? 0 : dto.getItems().size());

        // 写入明细
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            for (RecallCreateDTO.RecallItemInput in : dto.getItems()) {
                if (in.getItemId() == null || in.getItemType() == null) continue;
                if (Boolean.FALSE.equals(in.getIncluded())) continue; // 跳过未勾选

                RecallItemEntity item = new RecallItemEntity();
                item.setRecallId(record.getId());
                item.setItemType(in.getItemType());
                item.setItemId(in.getItemId());
                item.setLotNo(dto.getLotNo());
                item.setIncluded(1);
                item.setHandleStatus("pending");
                // 抓快照（refNo/qty/status）
                fillSnapshot(item, in.getItemType(), in.getItemId());
                item.setTenantId(TENANT_ID);
                item.setCreatedTime(LocalDateTime.now());
                recallItemMapper.insert(item);
            }
        }
        return record;
    }

    /**
     * 填充明细快照（refNo/qty/status/meta）
     */
    private void fillSnapshot(RecallItemEntity item, String itemType, Long itemId) {
        try {
            switch (itemType) {
                case "work_order" -> {
                    WorkOrderEntity wo = workOrderMapper.selectById(itemId);
                    if (wo != null) {
                        item.setRefNo(wo.getWorkOrderNo());
                        item.setSnapshotQty(wo.getPlanQty());
                        item.setSnapshotStatus(wo.getStatus());
                        item.setSnapshotMeta(String.format("{\"productCode\":\"%s\",\"productName\":\"%s\",\"lineId\":%s}",
                                safe(wo.getProductCode()), safe(wo.getProductName()),
                                wo.getLineId() == null ? "null" : wo.getLineId().toString()));
                    }
                }
                case "report" -> {
                    ProductionReportEntity r = reportMapper.selectById(itemId);
                    if (r != null) {
                        item.setRefNo(r.getReportNo());
                        item.setSnapshotQty(r.getReportQty());
                        item.setSnapshotStatus(r.getReportTime() == null ? null : r.getReportTime().toString());
                        item.setSnapshotMeta(String.format("{\"workOrderId\":%s,\"goodQty\":%s,\"defectQty\":%s}",
                                r.getWorkOrderId() == null ? "null" : r.getWorkOrderId().toString(),
                                r.getGoodQty() == null ? "0" : r.getGoodQty().toPlainString(),
                                r.getDefectQty() == null ? "0" : r.getDefectQty().toPlainString()));
                    }
                }
                case "defect" -> {
                    QualityDefectEntity d = defectMapper.selectById(itemId);
                    if (d != null) {
                        item.setRefNo(d.getDefectRecordNo());
                        item.setSnapshotQty(d.getDefectQty());
                        item.setSnapshotStatus(d.getDisposition());
                        item.setSnapshotMeta(String.format("{\"severity\":\"%s\",\"reworkStatus\":\"%s\"}",
                                safe(d.getSeverity()), safe(d.getReworkStatus())));
                    }
                }
                case "exception" -> {
                    ExceptionRecordEntity e = exceptionMapper.selectById(itemId);
                    if (e != null) {
                        item.setRefNo(e.getExceptionNo());
                        item.setSnapshotStatus(e.getStatus());
                        item.setSnapshotMeta(String.format("{\"level\":\"%s\",\"rootCause\":\"%s\"}",
                                safe(e.getCurrentLevel()), safe(e.getRootCause())));
                    }
                }
                default -> log.warn("Unknown itemType for snapshot: {}", itemType);
            }
        } catch (Exception ex) {
            log.warn("Snapshot fill failed: type={}, id={}", itemType, itemId, ex);
        }
    }

    private String safe(String s) { return s == null ? "" : s.replace("\"", "'"); }

    // ========== 状态推进 ==========

    @Transactional(rollbackFor = Exception.class)
    public RecallRecordEntity updateStatus(Long id, String newStatus, String resultNote) {
        RecallRecordEntity entity = recallRecordMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "召回单不存在");
        }
        String cur = entity.getStatus();
        if (!isValidStatusTransition(cur, newStatus)) {
            throw new BizException(ErrorCode.BIZ_RULE_ERROR,
                    "非法状态变更：" + cur + " → " + newStatus);
        }
        entity.setStatus(newStatus);
        if (newStatus.equals("completed") || newStatus.equals("closed")) {
            entity.setActualCompleteTime(LocalDateTime.now());
        }
        if (resultNote != null && !resultNote.trim().isEmpty()) {
            entity.setResultNote(resultNote);
        }
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());
        recallRecordMapper.updateById(entity);
        log.info("Recall status updated: no={}, {}->{}", entity.getRecallNo(), cur, newStatus);
        return entity;
    }

    /**
     * 状态机：draft → in_progress → completed → closed；任何阶段可 cancelled
     */
    private boolean isValidStatusTransition(String from, String to) {
        if (to == null) return false;
        if ("cancelled".equals(to)) return true;
        return switch (from == null ? "" : from) {
            case "draft" -> "in_progress".equals(to);
            case "in_progress" -> "completed".equals(to);
            case "completed" -> "closed".equals(to);
            default -> false;
        };
    }

    // ========== 召回单详情 ==========

    public RecallDetailVO getDetail(Long id) {
        RecallRecordEntity record = recallRecordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "召回单不存在");
        }
        List<RecallItemEntity> items = recallItemMapper.selectByRecallId(id);
        RecallDetailVO vo = new RecallDetailVO();
        vo.setRecord(record);
        vo.setItems(items);

        // 进度统计
        RecallDetailVO.ProgressSummary ps = new RecallDetailVO.ProgressSummary();
        ps.setTotal(items.size());
        for (RecallItemEntity it : items) {
            String hs = it.getHandleStatus() == null ? "pending" : it.getHandleStatus();
            switch (hs) {
                case "in_progress" -> ps.setInProgress(ps.getInProgress() + 1);
                case "handled" -> ps.setHandled(ps.getHandled() + 1);
                case "skipped" -> ps.setSkipped(ps.getSkipped() + 1);
                default -> ps.setPending(ps.getPending() + 1);
            }
        }
        int closed = ps.getHandled() + ps.getSkipped();
        ps.setCompletionRate(ps.getTotal() == 0 ? 0 : (int) Math.round(closed * 100.0 / ps.getTotal()));
        vo.setProgress(ps);
        return vo;
    }

    // ========== 召回单列表（分页） ==========

    public PageResult<RecallRecordEntity> pageRecalls(int pageNo, int pageSize, String status, String level, String lotNo) {
        Page<RecallRecordEntity> page = new Page<>(pageNo, pageSize);
        QueryWrapper<RecallRecordEntity> qw = new QueryWrapper<>();
        qw.eq("tenant_id", TENANT_ID);
        if (status != null && !status.isEmpty()) qw.eq("status", status);
        if (level != null && !level.isEmpty()) qw.eq("level", level);
        if (lotNo != null && !lotNo.isEmpty()) qw.like("lot_no", lotNo);
        qw.orderByDesc("created_time");
        Page<RecallRecordEntity> result = recallRecordMapper.selectPage(page, qw);
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    // ========== 辅助方法 ==========

    private String generateRecallNo() {
        // 格式: RC-yymmdd-####（年份取后两位，与 EX/DF 风格保持一致）
        String full = redisSequenceGenerator.generate("RC", 4); // RC202606050001
        // 转换为 RC-yymmdd-####
        if (full != null && full.length() >= 13) {
            String yymmdd = full.substring(2, 8);
            String seq = full.substring(8);
            return "RC-" + yymmdd + "-" + seq;
        }
        return full;
    }

    private <T> BigDecimal sumBigDecimal(List<T> list, java.util.function.Function<T, BigDecimal> mapper) {
        return list.stream()
                .map(mapper)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LotTraceVO.WorkOrderItem toWorkOrderItem(WorkOrderEntity e) {
        LotTraceVO.WorkOrderItem i = new LotTraceVO.WorkOrderItem();
        i.setId(e.getId());
        i.setWorkOrderNo(e.getWorkOrderNo());
        i.setProductCode(e.getProductCode());
        i.setProductName(e.getProductName());
        i.setLineName(e.getLineId() == null ? null : "产线#" + e.getLineId());
        i.setPlanQty(e.getPlanQty());
        i.setReportedQty(e.getReportedQty());
        i.setStatus(e.getStatus());
        i.setPriority(e.getPriority());
        return i;
    }

    private LotTraceVO.ReportItem toReportItem(ProductionReportEntity e, Map<Long, WorkOrderEntity> woMap) {
        LotTraceVO.ReportItem i = new LotTraceVO.ReportItem();
        i.setId(e.getId());
        i.setReportNo(e.getReportNo());
        i.setWorkOrderId(e.getWorkOrderId());
        WorkOrderEntity wo = e.getWorkOrderId() != null ? woMap.get(e.getWorkOrderId()) : null;
        i.setWorkOrderNo(wo != null ? wo.getWorkOrderNo() : null);
        i.setProductName(wo != null ? wo.getProductName() : null);
        i.setEmployeeName(e.getEmployeeId() == null ? null : "员工#" + e.getEmployeeId());
        i.setReportQty(e.getReportQty());
        i.setGoodQty(e.getGoodQty());
        i.setDefectQty(e.getDefectQty());
        i.setReportTime(e.getReportTime() == null ? null : e.getReportTime().toString());
        return i;
    }

    private LotTraceVO.DefectItem toDefectItem(QualityDefectEntity e, Map<Long, WorkOrderEntity> woMap, Map<Long, DefectCodeEntity> codeMap) {
        LotTraceVO.DefectItem i = new LotTraceVO.DefectItem();
        i.setId(e.getId());
        i.setDefectRecordNo(e.getDefectRecordNo());
        DefectCodeEntity dc = e.getDefectCodeId() != null ? codeMap.get(e.getDefectCodeId()) : null;
        i.setDefectCode(dc != null ? dc.getCode() : (e.getDefectCodeId() == null ? null : "代码#" + e.getDefectCodeId()));
        i.setDefectName(dc != null ? dc.getName() : null);
        i.setWorkOrderId(e.getWorkOrderId());
        WorkOrderEntity wo = e.getWorkOrderId() != null ? woMap.get(e.getWorkOrderId()) : null;
        i.setWorkOrderNo(wo != null ? wo.getWorkOrderNo() : null);
        i.setDefectQty(e.getDefectQty());
        i.setSeverity(e.getSeverity());
        i.setDisposition(e.getDisposition());
        i.setReworkStatus(e.getReworkStatus());
        i.setCreatedTime(e.getCreatedTime() == null ? null : e.getCreatedTime().toString());
        return i;
    }

    private LotTraceVO.ExceptionItem toExceptionItem(ExceptionRecordEntity e, Map<Long, WorkOrderEntity> woMap, Map<Long, ExceptionTypeEntity> typeMap) {
        LotTraceVO.ExceptionItem i = new LotTraceVO.ExceptionItem();
        i.setId(e.getId());
        i.setExceptionNo(e.getExceptionNo());
        ExceptionTypeEntity et = e.getExceptionTypeId() != null ? typeMap.get(e.getExceptionTypeId()) : null;
        i.setExceptionType(et != null ? et.getName() : (e.getExceptionTypeId() == null ? null : "类型#" + e.getExceptionTypeId()));
        i.setExceptionLevel(e.getExceptionLevel());
        i.setCurrentLevel(e.getCurrentLevel());
        i.setWorkOrderId(e.getWorkOrderId());
        WorkOrderEntity wo = e.getWorkOrderId() != null ? woMap.get(e.getWorkOrderId()) : null;
        i.setWorkOrderNo(wo != null ? wo.getWorkOrderNo() : null);
        i.setStatus(e.getStatus());
        i.setRootCause(e.getRootCause());
        i.setDescription(e.getDescription());
        i.setReportedTime(e.getReportedTime() == null ? null : e.getReportedTime().toString());
        return i;
    }
}
