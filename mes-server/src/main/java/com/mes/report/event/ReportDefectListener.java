package com.mes.report.event;

import com.mes.masterdata.domain.entity.DefectCodeEntity;
import com.mes.masterdata.repository.DefectCodeMapper;
import com.mes.quality.domain.QualityDefectCreateDTO;
import com.mes.quality.service.QualityDefectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 报工不良事件监听器
 * 在报工事务提交后异步创建不良记录，解耦 Report → Quality 的循环依赖
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportDefectListener {

    private final QualityDefectService qualityDefectService;
    private final DefectCodeMapper defectCodeMapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleReportSubmitted(ReportSubmittedEvent event) {
        if (event.getDefectQty() == null || event.getDefectQty().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            return;
        }
        try {
            Long placeholderCodeId = resolvePlaceholderCodeId();
            if (placeholderCodeId == null) {
                // V4.0 即使在极端情况下无任何不良代码，仍然记录日志，确保数据不丢失
                log.error("CRITICAL: 报工[{}]不良数量={}，但系统中无任何不良代码可用，无法自动建档，请立即手动补录",
                        event.getReport().getReportNo(), event.getDefectQty());
                return;
            }

            QualityDefectCreateDTO defectDto = new QualityDefectCreateDTO();
            defectDto.setWorkOrderId(event.getReport().getWorkOrderId());
            defectDto.setReportId(event.getReport().getId());
            defectDto.setDefectQty(event.getDefectQty());
            defectDto.setResponsibilityType("process");
            defectDto.setDisposition("pending");
            defectDto.setReasonDesc("由报工[" + event.getReport().getReportNo() + "]自动生成,请补充不良代码与详情");
            defectDto.setLineId(event.getLineId());
            defectDto.setStationId(event.getStationId());
            defectDto.setEquipmentId(event.getEquipmentId());
            defectDto.setLotNo(event.getLotNo());
            defectDto.setSeverity("minor");
            defectDto.setReworkStatus("none");
            defectDto.setAutoFromReport(true);
            defectDto.setDefectCodeId(placeholderCodeId);

            var defect = qualityDefectService.createDefectFromReport(defectDto);
            log.info("Auto-created defect from report: reportNo={}, defectId={}",
                    event.getReport().getReportNo(), defect.getId());
        } catch (Exception e) {
            log.error("Failed to auto-create defect from report, reportNo={}",
                    event.getReport().getReportNo(), e);
        }
    }

    private Long resolvePlaceholderCodeId() {
        // V4.0 优先查找 AUTO_PENDING 占位代码
        DefectCodeEntity placeholder = defectCodeMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DefectCodeEntity>()
                        .eq(DefectCodeEntity::getCode, "AUTO_PENDING")
                        .last("LIMIT 1"));
        if (placeholder != null) return placeholder.getId();

        // V4.0 如果占位代码不存在，自动创建，确保不良记录不会丢失
        log.warn("AUTO_PENDING defect code not found, auto-creating...");
        DefectCodeEntity autoCreated = new DefectCodeEntity();
        autoCreated.setCode("AUTO_PENDING");
        autoCreated.setName("报工自动占位");
        autoCreated.setCategory("系统");
        autoCreated.setDescription("由报工自动生成的待补充不良记录的占位代码，需后续在不良登记中补充真实不良信息");
        autoCreated.setStatus("active");
        autoCreated.setTenantId("default");
        try {
            defectCodeMapper.insert(autoCreated);
            log.info("Auto-created AUTO_PENDING defect code, id={}", autoCreated.getId());
            return autoCreated.getId();
        } catch (Exception e) {
            log.warn("Failed to auto-create AUTO_PENDING, fallback to any active defect code", e);
        }

        // 兜底：使用任意活跃的不良代码
        DefectCodeEntity first = defectCodeMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<DefectCodeEntity>()
                        .eq(DefectCodeEntity::getStatus, "active")
                        .orderByAsc(DefectCodeEntity::getId)
                        .last("LIMIT 1"));
        return first != null ? first.getId() : null;
    }
}