package com.mes.equipmentalert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mes.equipmentalert.domain.entity.EquipmentAlertEvent;
import com.mes.equipmentalert.repository.EquipmentAlertEventMapper;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.repository.ExceptionRecordMapper;
import com.mes.masterdata.domain.entity.EquipmentEntity;
import com.mes.masterdata.repository.EquipmentMapper;
import com.mes.report.domain.entity.ProductionReportEntity;
import com.mes.report.repository.ProductionReportMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * V3.11 - 设备健康度预警服务
 * 1) 维护到期:按 cycle_days 判断是否到点;连续 3 天 OEE 同比下滑也预警
 * 2) OEE 下滑:本周均 OEE 较上周均 OEE 下滑 > 15% 触发
 * 3) 异常爆发:单设备 24h 内 ≥ 3 条异常触发 error 级别预警
 * 4) 写入 equipment_alert_event 表,前端 /equipment-oee 页可读
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class EquipmentAlertService {

    private final EquipmentAlertEventMapper alertMapper;
    private final EquipmentMapper equipmentMapper;
    private final ProductionReportMapper reportMapper;
    private final ExceptionRecordMapper exceptionRecordMapper;
    private final EquipmentMaintenancePlanService maintenancePlanService;

    /**
     * V3.11 - 定时任务,每小时跑一次
     * cron: 每小时第 5 分钟
     */
    @Scheduled(cron = "0 5 * * * *")
    public void scan() {
        try {
            scanMaintenanceDue();
            scanOEEDecline();
            scanExceptionBurst();
        } catch (Exception e) {
            log.error("Equipment alert scan failed", e);
        }
    }

    private void scanMaintenanceDue() {
        // V3.12 - 维护计划到期扫描(由 maintenancePlanService 写预警事件)
        try {
            int n = maintenancePlanService.scanDue();
            if (n > 0) log.info("[V3.12][alert] maintenance-due generated {} alerts", n);
        } catch (Exception e) {
            log.warn("scanMaintenanceDue failed: {}", e.getMessage());
        }
    }

    private void scanOEEDecline() {
        // 拉所有设备,比较「过去 7 天」和「再往前 7 天」的总 OEE
        List<EquipmentEntity> all = equipmentMapper.selectList(null);
        if (all.isEmpty()) return;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime thisWeekStart = now.minusDays(7);
        LocalDateTime lastWeekStart = now.minusDays(14);
        for (EquipmentEntity eqp : all) {
            if (eqp.getId() == null) continue;
            BigDecimal thisScore = avgOee(eqp.getId(), thisWeekStart, now);
            BigDecimal lastScore = avgOee(eqp.getId(), lastWeekStart, thisWeekStart);
            if (lastScore.compareTo(BigDecimal.ZERO) <= 0) continue;
            if (thisScore.compareTo(BigDecimal.ZERO) <= 0) continue;
            BigDecimal delta = lastScore.subtract(thisScore)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(lastScore, 2, RoundingMode.HALF_UP);
            if (delta.compareTo(BigDecimal.valueOf(15)) > 0) {
                if (existsOpenAlert(eqp.getId(), "oee_decline", LocalDateTime.now().minusDays(1))) continue;
                createAlert(eqp.getId(), "oee_decline", "warn",
                        "设备「" + eqp.getName() + "」OEE 同比下滑 " + delta + "%",
                        "本周均 OEE=" + thisScore + ",上周均 OEE=" + lastScore);
            }
        }
    }

    private void scanExceptionBurst() {
        LocalDateTime since = LocalDateTime.now().minusHours(24);
        List<ExceptionRecordEntity> recent = exceptionRecordMapper.selectList(
                new LambdaQueryWrapper<ExceptionRecordEntity>().ge(ExceptionRecordEntity::getReportedTime, since));
        if (recent.isEmpty()) return;
        Map<Long, Integer> cnt = new HashMap<>();
        for (ExceptionRecordEntity e : recent) {
            if (e.getEquipmentId() == null) continue;
            cnt.merge(e.getEquipmentId(), 1, Integer::sum);
        }
        for (Map.Entry<Long, Integer> e : cnt.entrySet()) {
            if (e.getValue() < 3) continue;
            if (existsOpenAlert(e.getKey(), "exception_burst", LocalDateTime.now().minusHours(6))) continue;
            EquipmentEntity eqp = equipmentMapper.selectById(e.getKey());
            String name = eqp == null ? "#" + e.getKey() : eqp.getName();
            createAlert(e.getKey(), "exception_burst", "error",
                    "设备「" + name + "」24h 内爆发 " + e.getValue() + " 条异常",
                    "请尽快排查设备状态,查看异常详情");
        }
    }

    private BigDecimal avgOee(Long equipmentId, LocalDateTime from, LocalDateTime to) {
        List<ProductionReportEntity> list = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .eq(ProductionReportEntity::getEquipmentId, equipmentId)
                        .ge(ProductionReportEntity::getReportTime, from)
                        .lt(ProductionReportEntity::getReportTime, to));
        if (list.isEmpty()) return BigDecimal.ZERO;
        BigDecimal totalReport = BigDecimal.ZERO;
        BigDecimal totalGood = BigDecimal.ZERO;
        for (ProductionReportEntity r : list) {
            totalReport = totalReport.add(r.getReportQty() == null ? BigDecimal.ZERO : r.getReportQty());
            totalGood = totalGood.add(r.getGoodQty() == null ? BigDecimal.ZERO : r.getGoodQty());
        }
        if (totalReport.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return totalGood.multiply(BigDecimal.valueOf(100)).divide(totalReport, 2, RoundingMode.HALF_UP);
    }

    private boolean existsOpenAlert(Long equipmentId, String alertType, LocalDateTime since) {
        return alertMapper.selectCount(
                new LambdaQueryWrapper<EquipmentAlertEvent>()
                        .eq(EquipmentAlertEvent::getEquipmentId, equipmentId)
                        .eq(EquipmentAlertEvent::getAlertType, alertType)
                        .eq(EquipmentAlertEvent::getStatus, "open")
                        .ge(EquipmentAlertEvent::getTriggeredAt, since)) > 0;
    }

    private void createAlert(Long equipmentId, String alertType, String severity, String title, String content) {
        EquipmentAlertEvent e = new EquipmentAlertEvent();
        e.setEquipmentId(equipmentId);
        e.setAlertType(alertType);
        e.setSeverity(severity);
        e.setTitle(title);
        e.setContent(content);
        e.setStatus("open");
        e.setTriggeredAt(LocalDateTime.now());
        e.setTenantId("default");
        alertMapper.insert(e);
        log.info("[V3.11][alert] created type={} eq={} title={}", alertType, equipmentId, title);
    }
}
