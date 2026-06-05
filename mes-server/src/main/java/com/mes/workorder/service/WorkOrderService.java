package com.mes.workorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.common.security.DataScopeHelper;
import com.mes.common.util.RedisSequenceGenerator;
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
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private final WorkOrderMapper workOrderMapper;
    private final RedisSequenceGenerator redisSequenceGenerator;

    // ========== 查询 ==========

    public PageResult<WorkOrderVO> pageWorkOrders(int pageNo, int pageSize, String status, Long lineId, String keyword) {
        Page<WorkOrderEntity> page = new Page<>(pageNo, pageSize);
        QueryWrapper<WorkOrderEntity> qw = new QueryWrapper<>();
        qw.eq("tenant_id", "default");
        if (status != null && !status.isEmpty()) qw.eq("status", status);
        if (lineId != null) qw.eq("line_id", lineId);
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

        return PageResult.of(records, result.getTotal(), pageNo, pageSize);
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
        entity.setCreatedBy(1L);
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
        entity.setUpdatedBy(1L);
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
        entity.setUpdatedBy(1L);
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        return toVO(entity);
    }

    // ========== 开工 ==========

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
                .eq(WorkOrderEntity::getStatus, WorkOrderStatus.IN_PROCESS.getCode())
                .ne(WorkOrderEntity::getId, id));
        if (count > 0) {
            throw new BizException(ErrorCode.WO_LINE_OCCUPIED);
        }

        entity.setStatus(WorkOrderStatus.IN_PROCESS.getCode());
        entity.setActualStartTime(LocalDateTime.now());
        entity.setUpdatedBy(1L);
        entity.setUpdatedTime(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        log.info("WorkOrder started: no={}", entity.getWorkOrderNo());
        return toVO(entity);
    }

    // ========== 暂停 ==========

    @Transactional(rollbackFor = Exception.class)
    public WorkOrderVO pauseWorkOrder(Long id, String reason) {
        WorkOrderEntity entity = workOrderMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        }
        assertStatus(entity, WorkOrderStatus.IN_PROCESS);

        entity.setStatus(WorkOrderStatus.PAUSED.getCode());
        entity.setPauseReason(reason);
        entity.setUpdatedBy(1L);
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

        entity.setStatus(WorkOrderStatus.IN_PROCESS.getCode());
        entity.setPauseReason(null);
        entity.setUpdatedBy(1L);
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

        // 可选：检查是否有报工记录
        if (entity.getReportedQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.WO_NO_REPORT);
        }

        int rows = workOrderMapper.updateStatusWithVersion(id, entity.getVersion(),
                WorkOrderStatus.IN_PROCESS.getCode(),
                WorkOrderStatus.COMPLETED.getCode(), 1L);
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

        entity.setStatus(WorkOrderStatus.CLOSED.getCode());
        entity.setUpdatedBy(1L);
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
        entity.setUpdatedBy(1L);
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
}