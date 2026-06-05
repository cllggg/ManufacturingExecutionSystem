package com.mes.report.service;

import com.mes.common.config.websocket.NotifyWebSocketHandler;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.common.security.CurrentUser;
import com.mes.common.util.RedisSequenceGenerator;
import com.mes.quality.domain.QualityDefectCreateDTO;
import com.mes.quality.service.QualityDefectService;
import com.mes.report.domain.ProductionReportCreateDTO;
import com.mes.report.domain.ProductionReportVO;
import com.mes.report.domain.entity.ProductionReportEntity;
import com.mes.report.repository.ProductionReportMapper;
import com.mes.workorder.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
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
    private final RedisSequenceGenerator redisSequenceGenerator;
    private final NotifyWebSocketHandler notifyWebSocketHandler;
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * V3.3 - 注入 QualityDefectService 用于"报工带不良自动建不良记录"
     * 使用 @Lazy 避免循环依赖(Defect 后续可能引用 Report)
     */
    @Autowired
    @Lazy
    private QualityDefectService qualityDefectService;

    // ========== 查询 ==========

    public PageResult<ProductionReportVO> pageReports(int pageNo, int pageSize, Long workOrderId, Long employeeId) {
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

        // 使用关联查询获取完整数据
        List<ProductionReportVO> allRecords = reportMapper.selectReportWithDetails(
                "default", workOrderId, employeeId, lineIdFilter, teamIdFilter);

        // 内存分页
        int total = allRecords.size();
        int fromIndex = (pageNo - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        if (fromIndex >= total) {
            return PageResult.of(java.util.Collections.emptyList(), total, pageNo, pageSize);
        }

        List<ProductionReportVO> records = allRecords.subList(fromIndex, toIndex);
        return PageResult.of(records, total, pageNo, pageSize);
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

        // 2. 检查工单是否在生产中状态
        var workOrderVO = workOrderService.getWorkOrder(dto.getWorkOrderId());
        if (!"in_process".equals(workOrderVO.getStatus())) {
            throw new BizException(ErrorCode.REPORT_WO_NOT_IN_PROCESS,
                    "工单[" + workOrderVO.getWorkOrderNo() + "]当前状态为" + workOrderVO.getStatus());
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
        entity.setCreatedBy(1L);
        entity.setCreatedTime(LocalDateTime.now());
        reportMapper.insert(entity);

        // 3b. V3.3 写入幂等锁(30 分钟)
        if (dto.getIdempotencyKey() != null && !dto.getIdempotencyKey().isEmpty()) {
            String lockKey = "report:idem:" + dto.getIdempotencyKey();
            stringRedisTemplate.opsForValue().set(lockKey, entity.getReportNo(),
                    30, TimeUnit.MINUTES);
        }

        // 4. 更新工单数量（乐观锁）
        workOrderService.updateQtyAfterReport(
                dto.getWorkOrderId(), dto.getGoodQty(), dto.getDefectQty(), workOrderVO.getVersion());

        log.info("Report submitted: no={}, wo={}, good={}, defect={}",
                entity.getReportNo(), workOrderVO.getWorkOrderNo(), dto.getGoodQty(), dto.getDefectQty());

        // 5. V3.3 报工带不良 → 自动生成 pending 状态不良记录(disposition=pending 等用户补充)
        Long autoCreatedDefectId = null;
        if (dto.getDefectQty() != null && dto.getDefectQty().compareTo(BigDecimal.ZERO) > 0) {
            try {
                QualityDefectCreateDTO defectDto = new QualityDefectCreateDTO();
                defectDto.setWorkOrderId(dto.getWorkOrderId());
                defectDto.setReportId(entity.getId());
                defectDto.setDefectQty(dto.getDefectQty());
                defectDto.setResponsibilityType("process"); // 默认制程责任,待用户补充
                defectDto.setDisposition("pending"); // 待用户补充登记
                defectDto.setReasonDesc("由报工[" + entity.getReportNo() + "]自动生成,请补充不良代码与详情");
                defectDto.setLineId(dto.getLineId());
                defectDto.setStationId(dto.getStationId());
                defectDto.setEquipmentId(dto.getEquipmentId());
                defectDto.setLotNo(entity.getLotNo());
                defectDto.setSeverity("minor");
                defectDto.setReworkStatus("none");
                defectDto.setAutoFromReport(true); // 标记,前端用于在弹窗内展示提示
                // 延迟插入：使用占位 defectCodeId = 1(必须由用户后续在 UI 上选真实代码),后端不强制
                // 实际做法：放到前端弹窗里让用户确认/补充，实体层允许 autoFromReport=true 跳过 defectCode 强校验
                // 这里使用 1 兜底，前端弹窗会强制让用户重新选不良代码
                defectDto.setDefectCodeId(1L);
                var defect = qualityDefectService.createDefectFromReport(defectDto);
                autoCreatedDefectId = defect.getId();
                log.info("Auto-created defect from report: reportNo={}, defectId={}, pendingUserInput=true",
                        entity.getReportNo(), autoCreatedDefectId);
            } catch (Exception e) {
                // 自动建不良失败不应阻塞报工
                log.error("Failed to auto-create defect from report, reportNo={}", entity.getReportNo(), e);
            }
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
            payload.put("autoDefectId", autoCreatedDefectId); // 前端用于跳转补充登记
            payload.put("timestamp", System.currentTimeMillis());
            notifyWebSocketHandler.broadcast(payload);
        } catch (Exception e) {
            log.warn("Failed to broadcast REPORT_SUBMITTED", e);
        }
        return toVO(entity);
    }

    // ========== 报工删除 ==========

    @Transactional(rollbackFor = Exception.class)
    public void deleteReport(Long id) {
        ProductionReportEntity entity = reportMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "报工记录不存在");
        }

        // 检查工单是否仍可删除（仅生产中状态可删除报工）
        var workOrderVO = workOrderService.getWorkOrder(entity.getWorkOrderId());
        if (!"in_process".equals(workOrderVO.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE_ERROR,
                    "工单[" + workOrderVO.getWorkOrderNo() + "]当前状态为" + workOrderVO.getStatus() + "，不可删除报工记录");
        }

        // 回滚工单数量（乐观锁）
        workOrderService.updateQtyAfterReportDelete(
                entity.getWorkOrderId(), entity.getGoodQty(), entity.getDefectQty(), workOrderVO.getVersion());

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