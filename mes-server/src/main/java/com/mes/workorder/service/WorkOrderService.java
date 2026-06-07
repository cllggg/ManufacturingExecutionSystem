package com.mes.workorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.common.security.CurrentUser;
import com.mes.common.security.DataScopeHelper;
import com.mes.common.util.RedisSequenceGenerator;
import com.mes.exception.repository.ExceptionRecordMapper;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.masterdata.domain.entity.OperationEntity;
import com.mes.masterdata.domain.entity.RoutingEntity;
import com.mes.masterdata.domain.entity.RoutingItemEntity;
import com.mes.masterdata.repository.OperationMapper;
import com.mes.masterdata.repository.RoutingItemMapper;
import com.mes.masterdata.repository.RoutingMapper;
import com.mes.report.repository.ProductionReportMapper;
import com.mes.report.domain.entity.ProductionReportEntity;
import com.mes.workorder.domain.RoutingProgressVO;
import com.mes.workorder.domain.WorkOrderCreateDTO;
import com.mes.workorder.domain.WorkOrderUpdateDTO;
import com.mes.workorder.domain.WorkOrderVO;
import com.mes.workorder.domain.entity.WorkOrderEntity;
import com.mes.workorder.domain.entity.WorkOrderStatus;
import com.mes.workorder.repository.WorkOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private final WorkOrderMapper workOrderMapper;
    private final RoutingMapper routingMapper;
    private final RoutingItemMapper routingItemMapper;
    private final OperationMapper operationMapper;
    private final ProductionReportMapper productionReportMapper;
    private final ExceptionRecordMapper exceptionRecordMapper;
    private final RedisSequenceGenerator redisSequenceGenerator;

    // ========== 查询 ==========

    public PageResult<WorkOrderVO> pageWorkOrders(int pageNo, int pageSize, String status, Long lineId, String keyword) {
        return pageWorkOrders(pageNo, pageSize, status, lineId, keyword, null, false);
    }

    /**
     * V3.7 - 支持 withRoutingProgress 选项。
     * 注意:开启后会触发每条记录的工序进度聚合计算,会多 1 次主表查询 + N*1 报工聚合 + N*1 路线查询。
     * 仅列表需要时再开启,详情页另走 getRoutingProgress 端点。
     * V4.1 - 支持 lotNo 筛选
     */
    public PageResult<WorkOrderVO> pageWorkOrders(int pageNo, int pageSize, String status, Long lineId, String keyword, boolean withRoutingProgress) {
        return pageWorkOrders(pageNo, pageSize, status, lineId, keyword, null, withRoutingProgress);
    }

    public PageResult<WorkOrderVO> pageWorkOrders(int pageNo, int pageSize, String status, Long lineId, String keyword, String lotNo, boolean withRoutingProgress) {
        Page<WorkOrderEntity> page = new Page<>(pageNo, pageSize);
        QueryWrapper<WorkOrderEntity> qw = new QueryWrapper<>();
        qw.eq("tenant_id", "default");
        if (status != null && !status.isEmpty()) qw.eq("status", status);
        if (lineId != null) qw.eq("line_id", lineId);
        if (lotNo != null && !lotNo.isEmpty()) qw.eq("lot_no", lotNo);
        if (keyword != null && !keyword.isEmpty()) {
            qw.and(w -> w.like("work_order_no", keyword)
                    .or().like("product_code", keyword)
                    .or().like("product_name", keyword));
        }

        // 行级数据范围：self/team 都按 team_id 过滤（操作工只看自己产线的工单）
        DataScopeHelper.apply(qw, null, "team_id", "created_by", null, true);

        qw.orderByDesc("created_time");
        Page<WorkOrderEntity> result = workOrderMapper.selectPage(page, qw);
        List<WorkOrderVO> records = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        if (withRoutingProgress) {
            for (WorkOrderVO vo : records) {
                try {
                    vo.setRoutingProgress(buildRoutingProgressLite(vo.getId()));
                } catch (Exception e) {
                    log.warn("加载工单{}路线进度失败:{}", vo.getId(), e.getMessage());
                    vo.setRoutingProgress(new RoutingProgressVO());
                }
            }
        }

        return PageResult.of(records, result.getTotal(), pageNo, pageSize);
    }

    /** V3.7 - 内部复用:与 getRoutingProgress 类似但只填充工序进度概要(避免重复代码) */
    private RoutingProgressVO buildRoutingProgressLite(Long workOrderId) {
        WorkOrderEntity entity = workOrderMapper.selectById(workOrderId);
        if (entity == null) {
            return new RoutingProgressVO();
        }
        return getRoutingProgress(workOrderId);
    }

    /** 按状态统计工单数（用于顶部统计卡片） */
    public java.util.Map<String, Long> countByStatus() {
        java.util.List<java.util.Map<String, Object>> rows = workOrderMapper.countByStatus("default");
        java.util.Map<String, Long> out = new java.util.LinkedHashMap<>();
        for (java.util.Map<String, Object> r : rows) {
            Object s = r.get("status");
            Object c = r.get("cnt");
            if (s != null && c != null) {
                out.put(String.valueOf(s), ((Number) c).longValue());
            }
        }
        return out;
    }

    public WorkOrderVO getWorkOrder(Long id) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return toVO(entity);
    }

    public WorkOrderVO getWorkOrderByNo(String workOrderNo) {
        WorkOrderEntity entity = workOrderMapper.selectOne(
                new LambdaQueryWrapper<WorkOrderEntity>().eq(WorkOrderEntity::getWorkOrderNo, workOrderNo));
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        return toVO(entity);
    }

    // ========== 创建 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO createWorkOrder(WorkOrderCreateDTO dto) {
        // 校验时间
        if (dto.getPlanEndTime() != null && dto.getPlanStartTime() != null
                && !dto.getPlanEndTime().isAfter(dto.getPlanStartTime())) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "计划结束时间必须大于计划开始时间");
        }

        WorkOrderEntity entity = new WorkOrderEntity();
        entity.setWorkOrderNo(generateWorkOrderNo());
        entity.setProductId(dto.getProductId());
        entity.setProductCode(dto.getProductCode());
        entity.setProductName(dto.getProductName());
        entity.setRoutingId(dto.getRoutingId());
        entity.setPlanQty(dto.getPlanQty());
        entity.setReportedQty(BigDecimal.ZERO);
        entity.setGoodQty(BigDecimal.ZERO);
        entity.setDefectQty(BigDecimal.ZERO);
        entity.setLineId(dto.getLineId());
        entity.setStationId(dto.getStationId());
        entity.setTeamId(dto.getTeamId());
        entity.setPriority(dto.getPriority() != null ? dto.getPriority() : "normal");
        entity.setStatus(WorkOrderStatus.DRAFT.getCode());
        entity.setPlanStartTime(dto.getPlanStartTime());
        entity.setPlanEndTime(dto.getPlanEndTime());
        entity.setRemark(dto.getRemark());
        entity.setSource(dto.getSource() != null ? dto.getSource() : "manual");
        entity.setSourceId(dto.getSourceId());
        entity.setOverreportRatio(dto.getOverreportRatio());
        // V3.3 批次号: 未填写则使用工单号作为默认批次号
        entity.setLotNo(dto.getLotNo() != null && !dto.getLotNo().isEmpty()
                ? dto.getLotNo()
                : ("LOT-" + entity.getWorkOrderNo()));
        entity.setTenantId("default");
        entity.setCreatedBy(CurrentUser.id());
        entity.setCreatedTime(LocalDateTime.now());
        entity.setVersion(1);

        workOrderMapper.insert(entity);
        log.info("WorkOrder created: no={}, product={}, qty={}", entity.getWorkOrderNo(), entity.getProductCode(), entity.getPlanQty());
        return toVO(entity);
    }

    // ========== 编辑 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO updateWorkOrder(Long id, WorkOrderUpdateDTO dto) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        // 仅草稿状态可编辑
        assertStatus(entity, WorkOrderStatus.DRAFT);

        // 乐观锁校验
        if (!entity.getVersion().equals(dto.getVersion())) {
            throw new BizException(ErrorCode.REPORT_DUP_SUBMIT, "工单已被其他用户修改，请刷新后重试");
        }

        // 校验时间
        if (dto.getPlanEndTime() != null && dto.getPlanStartTime() != null
                && !dto.getPlanEndTime().isAfter(dto.getPlanStartTime())) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "计划结束时间必须大于计划开始时间");
        }

        entity.setPlanQty(dto.getPlanQty());
        entity.setLineId(dto.getLineId());
        entity.setStationId(dto.getStationId());
        entity.setTeamId(dto.getTeamId());
        entity.setPriority(dto.getPriority() != null ? dto.getPriority() : "normal");
        entity.setPlanStartTime(dto.getPlanStartTime());
        entity.setPlanEndTime(dto.getPlanEndTime());
        entity.setRemark(dto.getRemark());
        entity.setOverreportRatio(dto.getOverreportRatio());
        // V3.3 批次号更新(允许在草稿态修改)
        if (dto.getLotNo() != null && !dto.getLotNo().isEmpty()) {
            entity.setLotNo(dto.getLotNo());
        }
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());

        int rows = workOrderMapper.updateById(entity);
        if (rows == 0) {
            throw new BizException(ErrorCode.REPORT_DUP_SUBMIT, "工单更新失败，请刷新后重试");
        }
        log.info("WorkOrder updated: no={}, qty={}", entity.getWorkOrderNo(), entity.getPlanQty());
        return toVO(entity);
    }

    // ========== 下发 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO releaseWorkOrder(Long id) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.DRAFT);

        entity.setStatus(WorkOrderStatus.RELEASED.getCode());
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        return toVO(entity);
    }

    // ========== 开工 ==========

    /**
     * V4.0 开工后进入「待首件确认」状态，需质检确认首件后才能正式生产
     */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO startWorkOrder(Long id) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.RELEASED);

        // 可选：检查同一产线是否有其他生产中工单（由配置控制）
        Long count = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getLineId, entity.getLineId())
                .in(WorkOrderEntity::getStatus, java.util.List.of(
                        WorkOrderStatus.FIRST_PIECE_PENDING.getCode(),
                        WorkOrderStatus.IN_PROCESS.getCode()))
                .ne(WorkOrderEntity::getId, id));
        if (count > 0) {
            throw new BizException(ErrorCode.WO_LINE_OCCUPIED);
        }

        entity.setStatus(WorkOrderStatus.FIRST_PIECE_PENDING.getCode());
        entity.setActualStartTime(LocalDateTime.now());
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        log.info("WorkOrder started (first piece pending): no={}", entity.getWorkOrderNo());
        return toVO(entity);
    }

    // ========== 首件确认 (V4.0) ==========

    /**
     * 首件确认通过：状态从 first_piece_pending → in_process
     */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO approveFirstPiece(Long id) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.FIRST_PIECE_PENDING);

        int rows = workOrderMapper.updateStatusWithVersion(id, entity.getVersion(),
                WorkOrderStatus.FIRST_PIECE_PENDING.getCode(),
                WorkOrderStatus.IN_PROCESS.getCode(), CurrentUser.id());
        if (rows == 0) {
            throw new BizException(ErrorCode.REPORT_DUP_SUBMIT, "首件确认失败，数据已被其他操作修改，请刷新后重试");
        }
        log.info("First piece approved: no={}", entity.getWorkOrderNo());
        return getWorkOrder(id);
    }

    /**
     * 首件确认退回：状态从 first_piece_pending → released（需重新开工）
     */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO rejectFirstPiece(Long id, String reason) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.FIRST_PIECE_PENDING);

        int rows = workOrderMapper.updateStatusWithVersion(id, entity.getVersion(),
                WorkOrderStatus.FIRST_PIECE_PENDING.getCode(),
                WorkOrderStatus.RELEASED.getCode(), CurrentUser.id());
        if (rows == 0) {
            throw new BizException(ErrorCode.REPORT_DUP_SUBMIT, "首件退回失败，数据已被其他操作修改，请刷新后重试");
        }
        log.info("First piece rejected: no={}, reason={}", entity.getWorkOrderNo(), reason);
        return getWorkOrder(id);
    }

    // ========== 暂停 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO pauseWorkOrder(Long id, String reason) {
        return pauseWorkOrder(id, reason, null);
    }

    /**
     * V4.0 暂停工单（支持结构化暂停类型）
     * @param pauseType 暂停类型：material_shortage, equipment_fault, quality_issue, manpower_shortage, other
     */
    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO pauseWorkOrder(Long id, String reason, String pauseType) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        // V4.0 允许在 first_piece_pending 和 in_process 状态下暂停
        if (!entity.getStatus().equals(WorkOrderStatus.FIRST_PIECE_PENDING.getCode())
                && !entity.getStatus().equals(WorkOrderStatus.IN_PROCESS.getCode())) {
            throw new BizException(ErrorCode.WO_STATUS_INVALID,
                    String.format("工单[%s]当前状态为%s，不可暂停", entity.getWorkOrderNo(), entity.getStatus()));
        }

        // V4.1 记录暂停前状态，再变更状态为 PAUSED
        entity.setPrePauseStatus(entity.getStatus());
        entity.setStatus(WorkOrderStatus.PAUSED.getCode());
        entity.setPauseReason(reason);
        entity.setPauseType(pauseType != null ? pauseType : "other");
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        return toVO(entity);
    }

    // ========== 恢复 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO resumeWorkOrder(Long id) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.PAUSED);

        // V4.1 使用暂停前记录的状态精确恢复，回退到 countReportsByWorkOrder 作为兜底
        String targetStatus;
        if (entity.getPrePauseStatus() != null && !entity.getPrePauseStatus().isEmpty()) {
            targetStatus = entity.getPrePauseStatus();
        } else {
            Long reportCount = workOrderMapper.countReportsByWorkOrder(id);
            targetStatus = reportCount != null && reportCount > 0
                    ? WorkOrderStatus.IN_PROCESS.getCode()
                    : WorkOrderStatus.FIRST_PIECE_PENDING.getCode();
        }

        entity.setStatus(targetStatus);
        entity.setPauseReason(null);
        entity.setPauseType(null);
        entity.setPrePauseStatus(null);
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        return toVO(entity);
    }

    // ========== 完工 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO completeWorkOrder(Long id) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.IN_PROCESS);

        // 检查是否有报工记录
        if (entity.getReportedQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.WO_NO_REPORT);
        }

        // V4.0 工序完整性校验：有工艺路线时，确认所有工序都已报工
        RoutingProgressVO routingProgress = getRoutingProgress(id);
        if (Boolean.TRUE.equals(routingProgress.getHasRouting())) {
            List<RoutingProgressVO.OperationProgress> operations = routingProgress.getItems();
            if (operations != null && !operations.isEmpty()) {
                List<String> unreportedOps = new ArrayList<>();
                for (RoutingProgressVO.OperationProgress op : operations) {
                    BigDecimal reported = op.getReportedQty() != null ? op.getReportedQty() : BigDecimal.ZERO;
                    if (reported.compareTo(BigDecimal.ZERO) <= 0) {
                        unreportedOps.add(op.getOperationName() != null
                                ? op.getOperationName() : "工序" + op.getSeqNo());
                    }
                }
                if (!unreportedOps.isEmpty()) {
                    throw new BizException(ErrorCode.WO_STATUS_INVALID,
                            String.format("以下工序尚未报工，无法完工：%s", String.join("、", unreportedOps)));
                }
            }
        }

        // V4.0 报工量与计划量一致性检查：告警但不阻止
        if (entity.getReportedQty().compareTo(entity.getPlanQty()) > 0) {
            log.warn("WorkOrder complete: reportedQty({}) exceeds planQty({}), wo={}",
                    entity.getReportedQty(), entity.getPlanQty(), entity.getWorkOrderNo());
        }

        int rows = workOrderMapper.updateStatusWithVersion(id, entity.getVersion(),
                WorkOrderStatus.IN_PROCESS.getCode(),
                WorkOrderStatus.COMPLETED.getCode(), CurrentUser.id());
        if (rows == 0) {
            throw new BizException(ErrorCode.REPORT_DUP_SUBMIT, "完工失败，数据已被其他操作修改，请刷新后重试");
        }

        log.info("WorkOrder completed: no={}, good={}, defect={}",
                entity.getWorkOrderNo(), entity.getGoodQty(), entity.getDefectQty());
        return getWorkOrder(id);
    }

    // ========== 关闭 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO closeWorkOrder(Long id) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.COMPLETED);

        // V4.0 异常关闭一致性检查：检查工单是否有关联的未关闭异常
        LambdaQueryWrapper<ExceptionRecordEntity> qw = new LambdaQueryWrapper<ExceptionRecordEntity>()
                .eq(ExceptionRecordEntity::getWorkOrderId, id)
                .in(ExceptionRecordEntity::getStatus, "pending", "accepted", "processed");
        long openExceptions = exceptionRecordMapper.selectCount(qw);
        if (openExceptions > 0) {
            log.warn("WorkOrder close: {} open exceptions still exist, woId={}, count={}",
                    entity.getWorkOrderNo(), id, openExceptions);
        }

        entity.setStatus(WorkOrderStatus.CLOSED.getCode());
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        return toVO(entity);
    }

    // ========== 取消 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO cancelWorkOrder(Long id, String reason) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        if (!(entity.getStatus().equals(WorkOrderStatus.DRAFT.getCode())
                || entity.getStatus().equals(WorkOrderStatus.RELEASED.getCode()))) {
            throw new BizException(ErrorCode.WO_STATUS_INVALID, "只有草稿或已下发的工单可以取消");
        }

        entity.setStatus(WorkOrderStatus.CANCELLED.getCode());
        entity.setCancelReason(reason);
        entity.setUpdatedBy(CurrentUser.id());
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        return toVO(entity);
    }

    // ========== 内部方法 ==========

    private void assertStatus(WorkOrderEntity entity, WorkOrderStatus expected) {
        if (!entity.getStatus().equals(expected.getCode())) {
            throw new BizException(ErrorCode.WO_STATUS_INVALID,
                    String.format("工单[%s]当前状态为%s，期望状态为%s",
                            entity.getWorkOrderNo(), entity.getStatus(), expected.getCode()));
        }
    }

    private String generateWorkOrderNo() {
        return redisSequenceGenerator.generate("WO", 4);
    }

    private WorkOrderVO toVO(WorkOrderEntity entity) {
        if (entity == null) return null;
        WorkOrderVO vo = new WorkOrderVO();
        vo.setId(entity.getId());
        vo.setWorkOrderNo(entity.getWorkOrderNo());
        vo.setProductId(entity.getProductId());
        vo.setProductCode(entity.getProductCode());
        vo.setProductName(entity.getProductName());
        vo.setRoutingId(entity.getRoutingId());
        vo.setPlanQty(entity.getPlanQty());
        vo.setReportedQty(entity.getReportedQty());
        vo.setGoodQty(entity.getGoodQty());
        vo.setDefectQty(entity.getDefectQty());
        vo.setLineId(entity.getLineId());
        vo.setStationId(entity.getStationId());
        vo.setTeamId(entity.getTeamId());
        vo.setPriority(entity.getPriority());
        vo.setStatus(entity.getStatus());
        vo.setPlanStartTime(entity.getPlanStartTime());
        vo.setPlanEndTime(entity.getPlanEndTime());
        vo.setActualStartTime(entity.getActualStartTime());
        vo.setActualEndTime(entity.getActualEndTime());
        vo.setPauseReason(entity.getPauseReason());
        vo.setPauseType(entity.getPauseType());
        vo.setCancelReason(entity.getCancelReason());
        vo.setRemark(entity.getRemark());
        vo.setSource(entity.getSource());
        vo.setCreatedTime(entity.getCreatedTime());
        vo.setVersion(entity.getVersion());
        vo.setOverreportRatio(entity.getOverreportRatio());
        vo.setLotNo(entity.getLotNo());

        // 计算进度百分比
        if (entity.getPlanQty().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal progress = entity.getReportedQty()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(entity.getPlanQty(), 2, java.math.RoundingMode.HALF_UP);
            vo.setProgressPercent(progress);
        } else {
            vo.setProgressPercent(BigDecimal.ZERO);
        }

        return vo;
    }

    /**
     * 更新工单数量（报工后调用，含乐观锁）
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateQtyAfterReport(Long workOrderId, java.math.BigDecimal goodQty,
                                         java.math.BigDecimal defectQty, Integer version) {
        int rows = workOrderMapper.updateQtyWithVersion(
                workOrderId, version, WorkOrderStatus.IN_PROCESS.getCode(),
                WorkOrderStatus.IN_PROCESS.getCode(),
                goodQty.add(defectQty), goodQty, defectQty);
        if (rows == 0) {
            throw new BizException(ErrorCode.REPORT_DUP_SUBMIT, "报工提交失败，请刷新后重试");
        }
        return true;
    }

    /**
     * 报工删除后回滚工单数量（负增量，乐观锁）
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateQtyAfterReportDelete(Long workOrderId, java.math.BigDecimal goodQty,
                                               java.math.BigDecimal defectQty, Integer version) {
        java.math.BigDecimal deltaReported = goodQty.add(defectQty).negate();
        java.math.BigDecimal deltaGood = goodQty.negate();
        java.math.BigDecimal deltaDefect = defectQty.negate();
        int rows = workOrderMapper.updateQtyWithVersion(
                workOrderId, version, WorkOrderStatus.IN_PROCESS.getCode(),
                WorkOrderStatus.IN_PROCESS.getCode(),
                deltaReported, deltaGood, deltaDefect);
        if (rows == 0) {
            throw new BizException(ErrorCode.REPORT_DUP_SUBMIT, "报工删除失败，工单数据已被修改，请刷新后重试");
        }
        return true;
    }

    // ========== V3.6 工艺路线进度 ==========

    /**
     * 加载工单关联的工艺路线 + 各工序累计报工情况 + 当前应进行的工序。
     * 业务流程:
     *   1) 查工单实体,无数据抛 404
     *   2) 查产品下的 active 工艺路线(按 routing_id 优先,无则按 product_id 关联)
     *   3) 加载工序明细(按 seq_no ASC)
     *   4) 按 operationId group by 统计该工单已报工数(从 production_report 拉数据)
     *   5) 推断每道工序状态:未报工=pending / 已报工未达计划=in_progress / 达到或超过计划=completed
     *   6) 首个非 completed 的工序标记 isCurrent=true
     *   7) 全 completed 时 currentSeqNo=null(代表工单所有工序都已完成)
     */
    public RoutingProgressVO getRoutingProgress(Long workOrderId) {
        WorkOrderEntity entity = workOrderMapper.selectById(workOrderId);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        RoutingProgressVO vo = new RoutingProgressVO();
        vo.setPlanQty(entity.getPlanQty());

        // 1) 解析工艺路线(优先用工单的 routingId,无则按产品反查 active 路线)
        RoutingEntity routing = null;
        if (entity.getRoutingId() != null) {
            routing = routingMapper.selectById(entity.getRoutingId());
        }
        if (routing == null && entity.getProductId() != null) {
            routing = routingMapper.selectOne(
                    new LambdaQueryWrapper<RoutingEntity>()
                            .eq(RoutingEntity::getProductId, entity.getProductId())
                            .eq(RoutingEntity::getStatus, "active")
                            .orderByDesc(RoutingEntity::getCreatedTime)
                            .last("LIMIT 1"));
        }

        if (routing == null) {
            vo.setHasRouting(false);
            vo.setItems(java.util.Collections.emptyList());
            return vo;
        }

        vo.setHasRouting(true);
        vo.setRoutingId(routing.getId());
        vo.setRoutingCode(routing.getCode());
        vo.setRoutingName(routing.getName());

        // 2) 加载工序明细
        List<RoutingItemEntity> items = routingItemMapper.selectList(
                new LambdaQueryWrapper<RoutingItemEntity>()
                        .eq(RoutingItemEntity::getRoutingId, routing.getId())
                        .orderByAsc(RoutingItemEntity::getSeqNo));

        // 3) 一次性拉取该工单的所有报工,内存 group by 聚合
        List<ProductionReportEntity> reports = productionReportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .eq(ProductionReportEntity::getWorkOrderId, workOrderId)
                        .isNotNull(ProductionReportEntity::getOperationId));

        java.util.Map<Long, BigDecimal[]> agg = new java.util.HashMap<>(); // opId -> [reported, good, defect]
        java.util.Map<Long, Integer> count = new java.util.HashMap<>();    // opId -> reportCount
        for (ProductionReportEntity r : reports) {
            Long opId = r.getOperationId();
            if (opId == null) continue;
            BigDecimal[] stat = agg.computeIfAbsent(opId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            stat[0] = stat[0].add(r.getReportQty() == null ? BigDecimal.ZERO : r.getReportQty());
            stat[1] = stat[1].add(r.getGoodQty() == null ? BigDecimal.ZERO : r.getGoodQty());
            stat[2] = stat[2].add(r.getDefectQty() == null ? BigDecimal.ZERO : r.getDefectQty());
            count.merge(opId, 1, (a, b) -> a + b);
        }

        // 4) 批量加载工序基础信息(避免 N+1)
        java.util.Map<Long, OperationEntity> opMap = new java.util.HashMap<>();
        if (!items.isEmpty()) {
            java.util.List<Long> opIds = items.stream()
                    .map(RoutingItemEntity::getOperationId)
                    .filter(java.util.Objects::nonNull)
                    .distinct()
                    .collect(java.util.stream.Collectors.toList());
            if (!opIds.isEmpty()) {
                List<OperationEntity> ops = operationMapper.selectBatchIds(opIds);
                for (OperationEntity o : ops) {
                    opMap.put(o.getId(), o);
                }
            }
        }

        // 5) 组装进度明细
        java.util.List<RoutingProgressVO.OperationProgress> progresses = new java.util.ArrayList<>();
        Integer currentSeqNo = null;
        BigDecimal planQty = entity.getPlanQty() == null ? BigDecimal.ZERO : entity.getPlanQty();

        for (RoutingItemEntity it : items) {
            RoutingProgressVO.OperationProgress p = new RoutingProgressVO.OperationProgress();
            p.setId(it.getId());
            p.setSeqNo(it.getSeqNo());
            p.setOperationId(it.getOperationId());
            p.setStandardTime(it.getStandardTime());
            p.setDescription(it.getDescription());

            OperationEntity op = it.getOperationId() == null ? null : opMap.get(it.getOperationId());
            if (op != null) {
                p.setOperationCode(op.getCode());
                p.setOperationName(op.getName());
            }

            BigDecimal[] stat = agg.get(it.getOperationId());
            if (stat != null) {
                p.setReportedQty(stat[0]);
                p.setGoodQty(stat[1]);
                p.setDefectQty(stat[2]);
            } else {
                p.setReportedQty(BigDecimal.ZERO);
                p.setGoodQty(BigDecimal.ZERO);
                p.setDefectQty(BigDecimal.ZERO);
            }
            p.setReportCount(count.getOrDefault(it.getOperationId(), 0));

            // 状态判定
            String status;
            if (p.getReportedQty().compareTo(planQty) >= 0) {
                status = "completed";
            } else if (p.getReportedQty().compareTo(BigDecimal.ZERO) > 0) {
                status = "in_progress";
            } else {
                status = "pending";
            }
            p.setStatus(status);
            p.setIsCurrent(false);
            progresses.add(p);
        }

        // 6) 推进 currentSeqNo:首个 status != completed
        for (RoutingProgressVO.OperationProgress p : progresses) {
            if (!"completed".equals(p.getStatus())) {
                p.setIsCurrent(true);
                currentSeqNo = p.getSeqNo();
                break;
            }
        }
        vo.setCurrentSeqNo(currentSeqNo);
        vo.setItems(progresses);
        return vo;
    }
}