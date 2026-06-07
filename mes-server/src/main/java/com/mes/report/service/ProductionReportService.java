package com.mes.report.service;

import com.mes.common.config.websocket.NotifyWebSocketHandler;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.common.security.CurrentUser;
import com.mes.common.util.RedisSequenceGenerator;
import com.mes.material.service.MaterialConsumptionService;
import com.mes.report.domain.ProductionReportCreateDTO;
import com.mes.report.domain.ProductionReportVO;
import com.mes.report.domain.entity.ProductionReportEntity;
import com.mes.report.event.ReportSubmittedEvent;
import com.mes.report.repository.ProductionReportMapper;
import com.mes.workorder.domain.RoutingProgressVO;
import com.mes.workorder.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductionReportService {

    private final ProductionReportMapper reportMapper;
    private final WorkOrderService workOrderService;
    private final MaterialConsumptionService materialConsumptionService;
    private final RedisSequenceGenerator redisSequenceGenerator;
    private final NotifyWebSocketHandler notifyWebSocketHandler;
    private final StringRedisTemplate stringRedisTemplate;
    private final ApplicationEventPublisher eventPublisher;

    // ========== 查询 ==========

    public PageResult<ProductionReportVO> pageReports(int pageNo, int pageSize, Long workOrderId, Long employeeId, Long operationId) {
        return pageReports(pageNo, pageSize, workOrderId, employeeId, operationId, null);
    }

    /**
     * V3.8 - 增加 equipmentId 筛选
     * V3.13 - 改用数据库级分页（pageReportWithDetails），避免内存分页 OOM
     * V4.1 - 增加 lotNo 筛选
     */
    public PageResult<ProductionReportVO> pageReports(int pageNo, int pageSize, Long workOrderId, Long employeeId, Long operationId, Long equipmentId) {
        return pageReports(pageNo, pageSize, workOrderId, employeeId, operationId, equipmentId, null);
    }

    public PageResult<ProductionReportVO> pageReports(int pageNo, int pageSize, Long workOrderId, Long employeeId, Long operationId, Long equipmentId, String lotNo) {
        // 行级数据范围：按 dataScope 决定 lineIdFilter / teamIdFilter
        Long lineIdFilter = null;
        Long teamIdFilter = null;
        if (!CurrentUser.canSeeAll()) {
            String scope = CurrentUser.dataScope();
            if ("team".equalsIgnoreCase(scope)) {
                teamIdFilter = CurrentUser.teamId();
            } else if ("self".equalsIgnoreCase(scope)) {
                if (employeeId == null) employeeId = CurrentUser.employeeId();
            }
        }

        // V3.13 - 数据库级分页查询
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<ProductionReportVO> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNo, pageSize);
        com.baomidou.mybatisplus.core.metadata.IPage<ProductionReportVO> result =
                reportMapper.pageReportWithDetails(page, "default", workOrderId, employeeId,
                        lineIdFilter, teamIdFilter, operationId, equipmentId, lotNo);

        return PageResult.of(result.getRecords(), (int) result.getTotal(), pageNo, pageSize);
    }

    // ========== 报工提交 ==========

    @Transactional(rollbackFor = Exception.class)
    public ProductionReportVO submitReport(@Valid ProductionReportCreateDTO dto) {
        // 0. V3.3 幂等校验：同 key 30 分钟内仅入库一次
        if (dto.getIdempotencyKey() != null && !dto.getIdempotencyKey().isEmpty()) {
            String lockKey = "report:idem:" + dto.getIdempotencyKey();
            // 已存在 → 直接返回原报工单
            String existingReportNo = stringRedisTemplate.opsForValue().get(lockKey);
            if (existingReportNo != null) {
                log.info("Report idempotency hit: key={}, returning existing reportNo={}",
                        dto.getIdempotencyKey(), existingReportNo);
                // 尝试找回原报工返回（避免重复报工）
                List<ProductionReportEntity> existList = reportMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ProductionReportEntity>()
                                .eq(ProductionReportEntity::getReportNo, existingReportNo));
                if (!existList.isEmpty()) {
                    return toVO(existList.get(0));
                }
                // 已过期/找不到，清理 key 继续
                stringRedisTemplate.delete(lockKey);
            }
        }

        // 1. 校验良品 + 不良 = 报工总数
        if (dto.getGoodQty().add(dto.getDefectQty()).compareTo(dto.getReportQty()) != 0) {
            throw new BizException(ErrorCode.REPORT_QTY_INVALID);
        }

        // 2. 检查工单是否在生产中状态（V4.0 允许 first_piece_pending 状态报首件）
        var workOrderVO = workOrderService.getWorkOrder(dto.getWorkOrderId());
        if (!"in_process".equals(workOrderVO.getStatus())
                && !"first_piece_pending".equals(workOrderVO.getStatus())) {
            throw new BizException(ErrorCode.REPORT_WO_NOT_IN_PROCESS,
                    "工单[" + workOrderVO.getWorkOrderNo() + "]当前状态为" + workOrderVO.getStatus());
        }

        // 2c1. V4.0 首件报工：在 first_piece_pending 状态下的报工视为首件报工
        boolean isFirstPiece = "first_piece_pending".equals(workOrderVO.getStatus());

        // 2c. V4.0 工序顺序校验：工单有关联工艺路线时，必须按工序顺序报工
        if (workOrderVO.getRoutingId() != null && dto.getOperationId() != null) {
            RoutingProgressVO routingProgress = workOrderService.getRoutingProgress(dto.getWorkOrderId());
            if (Boolean.TRUE.equals(routingProgress.getHasRouting()) && !routingProgress.getItems().isEmpty()) {
                // 找到当前工序（isCurrent=true）
                RoutingProgressVO.OperationProgress currentOp = routingProgress.getItems().stream()
                        .filter(op -> Boolean.TRUE.equals(op.getIsCurrent()))
                        .findFirst().orElse(null);

                if (currentOp == null) {
                    // 所有工序已完成，不可再报工
                    throw new BizException(ErrorCode.REPORT_OP_SEQ_INVALID,
                            "工单[" + workOrderVO.getWorkOrderNo() + "]所有工序已完成，不可再报工");
                }

                if (!currentOp.getOperationId().equals(dto.getOperationId())) {
                    throw new BizException(ErrorCode.REPORT_OP_NOT_CURRENT,
                            String.format("工单[%s]当前应报工序为「%s」(第%d序)，请按工艺路线顺序报工",
                                    workOrderVO.getWorkOrderNo(),
                                    currentOp.getOperationName() != null ? currentOp.getOperationName() : "工序#" + currentOp.getOperationId(),
                                    currentOp.getSeqNo()));
                }

                // 校验当前工序报工数量不超过计划数（按工序维度）
                BigDecimal opMaxAllowed = routingProgress.getPlanQty() != null
                        ? routingProgress.getPlanQty()
                        : workOrderVO.getPlanQty();
                if (currentOp.getReportedQty().add(dto.getReportQty()).compareTo(opMaxAllowed) > 0) {
                    throw new BizException(ErrorCode.WO_QTY_EXCEED,
                            String.format("工序[%s]报工超限：已完成%s + 本次%s = %s，计划%s",
                                    currentOp.getOperationName(), currentOp.getReportedQty(),
                                    dto.getReportQty(),
                                    currentOp.getReportedQty().add(dto.getReportQty()),
                                    opMaxAllowed));
                }
            }
        }

        // 2b. 校验超报：累计已报 + 本次 ≤ planQty × (1 + ratio)
        BigDecimal ratio = workOrderVO.getOverreportRatio() != null
                ? workOrderVO.getOverreportRatio()
                : new BigDecimal("0.10");
        BigDecimal maxAllowedQty = workOrderVO.getPlanQty()
                .multiply(BigDecimal.ONE.add(ratio))
                .setScale(0, java.math.RoundingMode.FLOOR);
        BigDecimal totalAfterSubmit = workOrderVO.getReportedQty().add(dto.getReportQty());
        if (totalAfterSubmit.compareTo(maxAllowedQty) > 0) {
            throw new BizException(ErrorCode.WO_QTY_EXCEED,
                    String.format("报工数量超限：累计报工%s + 本次报工%s = %s，计划%s（超报比例%s）",
                            workOrderVO.getReportedQty(), dto.getReportQty(), totalAfterSubmit,
                            maxAllowedQty, ratio));
        }

        // 3. 创建报工记录
        ProductionReportEntity entity = new ProductionReportEntity();
        entity.setReportNo(generateReportNo());
        entity.setWorkOrderId(dto.getWorkOrderId());
        entity.setOperationId(dto.getOperationId());
        entity.setLineId(dto.getLineId());
        entity.setStationId(dto.getStationId());
        entity.setEquipmentId(dto.getEquipmentId());
        // V3.3 - 报工人员:前端未传则用当前登录用户的 employeeId
        entity.setEmployeeId(dto.getEmployeeId() != null
                ? dto.getEmployeeId()
                : CurrentUser.employeeId());
        entity.setReportQty(dto.getReportQty());
        entity.setGoodQty(dto.getGoodQty());
        entity.setDefectQty(dto.getDefectQty());
        entity.setReportTime(dto.getReportTime() != null ? dto.getReportTime() : LocalDateTime.now());
        entity.setRemark(dto.getRemark());
        entity.setIdempotencyKey(dto.getIdempotencyKey());
        entity.setLotNo(dto.getLotNo() != null ? dto.getLotNo() : workOrderVO.getLotNo());
        entity.setTenantId("default");
        entity.setCreatedBy(CurrentUser.id());
        entity.setCreatedTime(LocalDateTime.now());
        reportMapper.insert(entity);

        // 3b. V3.3 写入幂等锁(30 分钟)
        if (dto.getIdempotencyKey() != null && !dto.getIdempotencyKey().isEmpty()) {
            String lockKey = "report:idem:" + dto.getIdempotencyKey();
            stringRedisTemplate.opsForValue().set(lockKey, entity.getReportNo(),
                    30, TimeUnit.MINUTES);
        }

        // 3c. V4.0 记录物料消耗（投料明细）
        if (dto.getMaterials() != null && !dto.getMaterials().isEmpty()) {
            materialConsumptionService.recordConsumption(
                    entity.getId(), dto.getWorkOrderId(), dto.getOperationId(), dto.getMaterials());
        }

        // 4. 更新工单数量（乐观锁）
        workOrderService.updateQtyAfterReport(
                dto.getWorkOrderId(), dto.getGoodQty(), dto.getDefectQty(), workOrderVO.getVersion());

        log.info("Report submitted: no={}, wo={}, good={}, defect={}",
                entity.getReportNo(), workOrderVO.getWorkOrderNo(), dto.getGoodQty(), dto.getDefectQty());

        // 5. V3.3 / V3.16 报工带不良 → 发布事件，由 ReportDefectListener 异步创建不良记录（解耦循环依赖）
        String autoDefectWarning = null;
        if (dto.getDefectQty() != null && dto.getDefectQty().compareTo(BigDecimal.ZERO) > 0) {
            eventPublisher.publishEvent(new ReportSubmittedEvent(
                    entity, dto.getDefectQty(), dto.getLineId(), dto.getStationId(),
                    dto.getEquipmentId(), entity.getLotNo(), workOrderVO.getWorkOrderNo()));
            autoDefectWarning = "不良记录将自动创建，请稍后到「不良品登记」补充详情";
        }

        // 推送报工完成通知
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "REPORT_SUBMITTED");
            payload.put("reportNo", entity.getReportNo());
            payload.put("workOrderNo", workOrderVO.getWorkOrderNo());
            payload.put("workOrderId", entity.getWorkOrderId());
            payload.put("reportQty", dto.getReportQty());
            payload.put("goodQty", dto.getGoodQty());
            payload.put("defectQty", dto.getDefectQty());
            payload.put("operator", entity.getEmployeeId());
            payload.put("firstPiece", isFirstPiece);
            payload.put("timestamp", System.currentTimeMillis());
            notifyWebSocketHandler.broadcast(payload);
        } catch (Exception e) {
            log.warn("Failed to broadcast REPORT_SUBMITTED", e);
        }
        ProductionReportVO vo = toVO(entity);
        vo.setAutoDefectWarning(autoDefectWarning);
        vo.setFirstPiece(isFirstPiece);
        return vo;
    }

    // ========== 报工删除 ==========

    @Transactional(rollbackFor = Exception.class)
    public void deleteReport(Long id) {
        ProductionReportEntity entity = reportMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "报工记录不存在");
        }

        // 检查工单是否仍可删除（V4.0 允许 first_piece_pending 和生产中状态删除报工）
        var workOrderVO = workOrderService.getWorkOrder(entity.getWorkOrderId());
        if (!"in_process".equals(workOrderVO.getStatus())
                && !"first_piece_pending".equals(workOrderVO.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE_ERROR,
                    "工单[" + workOrderVO.getWorkOrderNo() + "]当前状态为" + workOrderVO.getStatus() + "，不可删除报工记录");
        }

        // 回滚工单数量（乐观锁）
        workOrderService.updateQtyAfterReportDelete(
                entity.getWorkOrderId(), entity.getGoodQty(), entity.getDefectQty(), workOrderVO.getVersion());

        // V4.0 清理关联的物料消耗记录
        materialConsumptionService.deleteByReportId(entity.getId());

        reportMapper.deleteById(id);
        log.info("Report deleted: no={}, woId={}", entity.getReportNo(), entity.getWorkOrderId());
    }

    // ========== 内部 ==========

    private String generateReportNo() {
        return redisSequenceGenerator.generate("RP", 6);
    }

    private ProductionReportVO toVO(ProductionReportEntity entity) {
        if (entity == null) return null;
        ProductionReportVO vo = new ProductionReportVO();
        vo.setId(entity.getId());
        vo.setReportNo(entity.getReportNo());
        vo.setWorkOrderId(entity.getWorkOrderId());
        vo.setOperationId(entity.getOperationId());
        vo.setLineId(entity.getLineId());
        vo.setStationId(entity.getStationId());
        vo.setEquipmentId(entity.getEquipmentId());
        vo.setEmployeeId(entity.getEmployeeId());
        vo.setReportQty(entity.getReportQty());
        vo.setGoodQty(entity.getGoodQty());
        vo.setDefectQty(entity.getDefectQty());
        vo.setReportTime(entity.getReportTime());
        vo.setRemark(entity.getRemark());
        vo.setCreatedTime(entity.getCreatedTime());
        return vo;
    }
}