package com.mes.exception.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.config.websocket.NotifyWebSocketHandler;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.common.security.CurrentUser;
import com.mes.common.security.DataScopeHelper;
import com.mes.common.util.RedisSequenceGenerator;
import com.mes.exception.domain.ExceptionCreateDTO;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.repository.ExceptionRecordMapper;
import com.mes.exceptiontype.domain.entity.ExceptionTypeEntity;
import com.mes.exceptiontype.repository.ExceptionTypeMapper;
import com.mes.masterdata.domain.entity.EquipmentEntity;
import com.mes.masterdata.repository.EquipmentMapper;
import com.mes.workorder.service.WorkOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExceptionRecordService {

    private final ExceptionRecordMapper exceptionRecordMapper;
    private final ExceptionTypeMapper exceptionTypeMapper;
    private final RedisSequenceGenerator redisSequenceGenerator;
    private final WorkOrderService workOrderService;
    private final NotifyWebSocketHandler notifyWebSocketHandler;
    private final EquipmentMapper equipmentMapper;

    // ========== 查询 ==========

    public PageResult<ExceptionRecordEntity> pageExceptions(int pageNo, int pageSize, String status, Long workOrderId) {
        Page<ExceptionRecordEntity> page = new Page<>(pageNo, pageSize);
        QueryWrapper<ExceptionRecordEntity> qw = new QueryWrapper<>();
        qw.eq("tenant_id", "default");
        if (status != null && !status.isEmpty()) qw.eq("status", status);
        if (workOrderId != null) qw.eq("work_order_id", workOrderId);

        // 行级数据范围：self 看分配给我的，team 看我产线的
        DataScopeHelper.apply(qw, null, "line_id", "assigned_to", null, true);

        qw.orderByDesc("reported_time");
        Page<ExceptionRecordEntity> result = exceptionRecordMapper.selectPage(page, qw);
        return PageResult.of(result.getRecords(), result.getTotal(), pageNo, pageSize);
    }

    // ========== 上报异常 ==========

    @Transactional(rollbackFor = Exception.class, noRollbackFor = BizException.class)
    public ExceptionRecordEntity createException(ExceptionCreateDTO dto) {
        ExceptionTypeEntity type = exceptionTypeMapper.selectById(dto.getExceptionTypeId());
        if (type == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "异常类型不存在");
        }

        ExceptionRecordEntity entity = new ExceptionRecordEntity();
        entity.setExceptionNo(generateExceptionNo());
        entity.setExceptionTypeId(dto.getExceptionTypeId());
        entity.setExceptionLevel(type.getLevel());
        entity.setWorkOrderId(dto.getWorkOrderId());
        entity.setLineId(dto.getLineId());
        entity.setStationId(dto.getStationId());
        entity.setEquipmentId(dto.getEquipmentId());
        entity.setDescription(dto.getDescription());
        entity.setAttachmentUrl(dto.getAttachmentUrl());
        entity.setStatus("pending");
        entity.setIsPausedWorkOrder(dto.getIsPausedWorkOrder() != null && dto.getIsPausedWorkOrder());
        entity.setReportedBy(CurrentUser.id());
        entity.setReportedTime(LocalDateTime.now());
        entity.setAssignedTo(dto.getAssignedTo() != null ? dto.getAssignedTo() : type.getDefaultHandler());
        // V3.3 根因 / 影响度
        entity.setRootCause(dto.getRootCause());
        entity.setImpactDowntimeMinutes(dto.getImpactDowntimeMinutes());
        entity.setImpactQty(dto.getImpactQty());
        // V3.3 升级链：currentLevel 初始等于 exceptionLevel
        entity.setCurrentLevel(type.getLevel());
        entity.setEscalateCount(0);
        // 计算超时时间
        if (type.getTimeoutMinutes() != null && type.getTimeoutMinutes() > 0) {
            entity.setTimeoutAt(LocalDateTime.now().plusMinutes(type.getTimeoutMinutes()));
        }
        entity.setTimeoutNotified(false);
        entity.setTenantId("default");

        exceptionRecordMapper.insert(entity);
        log.info("Exception reported: no={}, type={}, level={}", entity.getExceptionNo(), type.getCode(), type.getLevel());

        // 联动：自动暂停关联工单
        if (entity.getIsPausedWorkOrder() && entity.getWorkOrderId() != null) {
            try {
                workOrderService.pauseWorkOrder(entity.getWorkOrderId(),
                        "异常上报自动暂停：" + type.getName() + " - " + dto.getDescription());
                log.info("WorkOrder paused due to exception: woId={}, exceptionNo={}",
                        entity.getWorkOrderId(), entity.getExceptionNo());
            } catch (Exception e) {
                log.error("Failed to pause work order due to exception, woId={}, exceptionNo={}",
                        entity.getWorkOrderId(), entity.getExceptionNo(), e);
            }
        }

        // V3.3 联动：设备状态置为 down
        if (entity.getEquipmentId() != null) {
            try {
                EquipmentEntity equip = equipmentMapper.selectById(entity.getEquipmentId());
                if (equip != null && !"down".equals(equip.getStatus())) {
                    equip.setStatus("down");
                    equip.setUpdatedBy(CurrentUser.id());
                    equip.setUpdatedTime(LocalDateTime.now());
                    equipmentMapper.updateById(equip);
                    log.info("Equipment status -> down due to exception: equipId={}, exceptionNo={}",
                            entity.getEquipmentId(), entity.getExceptionNo());
                }
            } catch (Exception e) {
                log.error("Failed to set equipment status to down, equipId={}, exceptionNo={}",
                        entity.getEquipmentId(), entity.getExceptionNo(), e);
            }
        }

        // 推送异常上报通知（实时推送给所有在线前端）
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "EXCEPTION_REPORTED");
            payload.put("exceptionNo", entity.getExceptionNo());
            payload.put("level", entity.getExceptionLevel());
            payload.put("description", entity.getDescription());
            payload.put("workOrderId", entity.getWorkOrderId());
            payload.put("timestamp", System.currentTimeMillis());
            notifyWebSocketHandler.broadcast(payload);
        } catch (Exception e) {
            log.warn("Failed to broadcast EXCEPTION_REPORTED", e);
        }

        return entity;
    }

    // ========== 受理 ==========

    @Transactional(rollbackFor = Exception.class)
    public ExceptionRecordEntity acceptException(Long id) {
        ExceptionRecordEntity entity = exceptionRecordMapper.selectById(id);
        if (entity == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        if (!"pending".equals(entity.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE_ERROR, "异常当前状态不可受理");
        }
        entity.setStatus("accepted");
        entity.setAcceptedTime(LocalDateTime.now());
        exceptionRecordMapper.updateById(entity);
        return entity;
    }

    // ========== 处理 ==========

    @Transactional(rollbackFor = Exception.class)
    public ExceptionRecordEntity processException(Long id, String processResult) {
        return processException(id, processResult, false);
    }

    /**
     * V4.1 处理异常（可选恢复工单）
     * @param resumeWorkOrder 是否在处理后恢复被暂停的工单
     */
    @Transactional(rollbackFor = Exception.class)
    public ExceptionRecordEntity processException(Long id, String processResult, boolean resumeWorkOrder) {
        ExceptionRecordEntity entity = exceptionRecordMapper.selectById(id);
        if (entity == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        if (!"accepted".equals(entity.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE_ERROR, "异常当前状态不可处理");
        }
        entity.setStatus("processed");
        entity.setProcessResult(processResult);
        exceptionRecordMapper.updateById(entity);

        // V4.1 处理异常后可选恢复工单（现场主管可在处理完成后立即恢复生产）
        if (resumeWorkOrder && entity.getIsPausedWorkOrder() != null && entity.getIsPausedWorkOrder()
                && entity.getWorkOrderId() != null) {
            try {
                var wo = workOrderService.getWorkOrder(entity.getWorkOrderId());
                if ("paused".equals(wo.getStatus())) {
                    workOrderService.resumeWorkOrder(entity.getWorkOrderId());
                    log.info("WorkOrder resumed after exception processed: woId={}, exceptionNo={}",
                            entity.getWorkOrderId(), entity.getExceptionNo());
                }
            } catch (Exception e) {
                log.error("Failed to resume work order after exception processed, woId={}, exceptionNo={}",
                        entity.getWorkOrderId(), entity.getExceptionNo(), e);
            }
        }

        return entity;
    }

    // ========== 关闭 ==========

    @Transactional(rollbackFor = Exception.class)
    public ExceptionRecordEntity closeException(Long id) {
        ExceptionRecordEntity entity = exceptionRecordMapper.selectById(id);
        if (entity == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND);
        if (!"processed".equals(entity.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE_ERROR, "只有已处理的异常才能关闭");
        }

        // V4.0 关闭前一致性检查：确保工单状态与异常状态一致
        if (entity.getWorkOrderId() != null) {
            var wo = workOrderService.getWorkOrder(entity.getWorkOrderId());
            if (wo == null) {
                log.warn("Exception close: associated work order not found, woId={}, exceptionNo={}",
                        entity.getWorkOrderId(), entity.getExceptionNo());
            } else if (entity.getIsPausedWorkOrder() != null && entity.getIsPausedWorkOrder()
                    && !"paused".equals(wo.getStatus())) {
                log.info("Exception close: work order not paused (may have been manually resumed), woId={}, status={}",
                        entity.getWorkOrderId(), wo.getStatus());
            }
        }

        entity.setStatus("closed");
        entity.setClosedBy(CurrentUser.id());
        entity.setClosedTime(LocalDateTime.now());
        exceptionRecordMapper.updateById(entity);
        log.info("Exception closed: no={}", entity.getExceptionNo());

        recoverWorkOrder(entity);
        recoverEquipment(entity, id);

        return entity;
    }

    /**
     * 关闭异常后恢复被暂停的工单
     */
    private void recoverWorkOrder(ExceptionRecordEntity entity) {
        if (entity.getIsPausedWorkOrder() == null || !entity.getIsPausedWorkOrder()
                || entity.getWorkOrderId() == null) {
            return;
        }
        try {
            var wo = workOrderService.getWorkOrder(entity.getWorkOrderId());
            if ("paused".equals(wo.getStatus())) {
                workOrderService.resumeWorkOrder(entity.getWorkOrderId());
                log.info("WorkOrder resumed after exception closed: woId={}, exceptionNo={}",
                        entity.getWorkOrderId(), entity.getExceptionNo());
            } else {
                log.info("WorkOrder not in paused state, skip resume: woId={}, currentStatus={}",
                        entity.getWorkOrderId(), wo.getStatus());
            }
        } catch (Exception e) {
            log.error("Failed to resume work order after exception closed, woId={}, exceptionNo={}",
                    entity.getWorkOrderId(), entity.getExceptionNo(), e);
        }
    }

    /**
     * 关闭异常后检查设备是否还有其它未关闭异常，若无则恢复 idle
     */
    private void recoverEquipment(ExceptionRecordEntity entity, Long exceptionId) {
        if (entity.getEquipmentId() == null) return;
        try {
            long otherOpen = exceptionRecordMapper.selectCount(new LambdaQueryWrapper<ExceptionRecordEntity>()
                    .eq(ExceptionRecordEntity::getEquipmentId, entity.getEquipmentId())
                    .ne(ExceptionRecordEntity::getId, exceptionId)
                    .in(ExceptionRecordEntity::getStatus, "pending", "accepted", "processed"));
            if (otherOpen == 0) {
                EquipmentEntity equip = equipmentMapper.selectById(entity.getEquipmentId());
                if (equip != null && "down".equals(equip.getStatus())) {
                    equip.setStatus("idle");
                    equip.setUpdatedBy(CurrentUser.id());
                    equip.setUpdatedTime(LocalDateTime.now());
                    equipmentMapper.updateById(equip);
                    log.info("Equipment status -> idle (no other open exceptions): equipId={}",
                            entity.getEquipmentId());
                }
            } else {
                log.info("Equipment still has {} open exceptions, keep down: equipId={}",
                        otherOpen, entity.getEquipmentId());
            }
        } catch (Exception e) {
            log.error("Failed to recover equipment status, equipId={}", entity.getEquipmentId(), e);
        }
    }

    // ========== 超时检测（定时任务调用）==========

    public List<ExceptionRecordEntity> checkTimeouts(int limit) {
        return exceptionRecordMapper.findTimeoutRecords(limit);
    }

    public void markNotified(Long id) {
        exceptionRecordMapper.markTimeoutNotified(id);
    }

    // ========== V3.3 异常升级 ==========

    /**
     * 升级异常等级
     * 升级链: L1(班组)→L2(车间)→L3(部门)→L4(厂级)
     * @return true 表示实际升级了，false 表示已是最高级或已关闭
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean escalateException(Long id) {
        ExceptionRecordEntity entity = exceptionRecordMapper.selectById(id);
        if (entity == null) return false;
        if ("closed".equals(entity.getStatus())) return false;

        String current = entity.getCurrentLevel() != null ? entity.getCurrentLevel() : entity.getExceptionLevel();
        String next = nextLevel(current);
        if (next == null) {
            log.info("Exception already at max level, skip escalate: no={}, level={}",
                    entity.getExceptionNo(), current);
            return false;
        }
        entity.setCurrentLevel(next);
        entity.setEscalateCount((entity.getEscalateCount() == null ? 0 : entity.getEscalateCount()) + 1);
        entity.setLastEscalateTime(LocalDateTime.now());
        // 升级时重置超时时间：按新等级的类型超时时间重算（这里取默认 30 分钟，可后续做配置）
        // 为避免复杂性，这里只重置为当前时间 + 30 分钟
        entity.setTimeoutAt(LocalDateTime.now().plusMinutes(30));
        entity.setTimeoutNotified(false);
        exceptionRecordMapper.updateById(entity);
        log.info("Exception escalated: no={}, {}->{}, escalateCount={}",
                entity.getExceptionNo(), current, next, entity.getEscalateCount());

        // 推送升级通知
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "EXCEPTION_ESCALATED");
            payload.put("exceptionNo", entity.getExceptionNo());
            payload.put("fromLevel", current);
            payload.put("toLevel", next);
            payload.put("escalateCount", entity.getEscalateCount());
            payload.put("timestamp", System.currentTimeMillis());
            notifyWebSocketHandler.broadcast(payload);
        } catch (Exception e) {
            log.warn("Failed to broadcast EXCEPTION_ESCALATED", e);
        }
        return true;
    }

    private String nextLevel(String current) {
        if (current == null) return "L1";
        return switch (current.toUpperCase()) {
            case "L1" -> "L2";
            case "L2" -> "L3";
            case "L3" -> "L4";
            case "L4" -> null; // 最高级不再升级
            default -> "L1";
        };
    }

    private String generateExceptionNo() {
        return redisSequenceGenerator.generate("EX", 4);
    }
}