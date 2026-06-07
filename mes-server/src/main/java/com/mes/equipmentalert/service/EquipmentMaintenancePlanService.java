package com.mes.equipmentalert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.PageResult;
import com.mes.equipmentalert.domain.entity.EquipmentAlertEvent;
import com.mes.equipmentalert.domain.entity.EquipmentMaintenancePlan;
import com.mes.equipmentalert.repository.EquipmentAlertEventMapper;
import com.mes.equipmentalert.repository.EquipmentMaintenancePlanMapper;
import com.mes.masterdata.domain.entity.EquipmentEntity;
import com.mes.masterdata.repository.EquipmentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class EquipmentMaintenancePlanService {

    private final EquipmentMaintenancePlanMapper planMapper;
    private final EquipmentAlertEventMapper alertMapper;
    private final EquipmentMapper equipmentMapper;

    public PageResult<EquipmentMaintenancePlan> page(Long equipmentId, String planType, String status,
                                                     int pageNum, int pageSize) {
        LambdaQueryWrapper<EquipmentMaintenancePlan> w = new LambdaQueryWrapper<>();
        if (equipmentId != null) w.eq(EquipmentMaintenancePlan::getEquipmentId, equipmentId);
        if (planType != null && !planType.isBlank()) w.eq(EquipmentMaintenancePlan::getPlanType, planType);
        if (status != null && !status.isBlank()) w.eq(EquipmentMaintenancePlan::getStatus, status);
        w.orderByAsc(EquipmentMaintenancePlan::getNextDueTime);
        Page<EquipmentMaintenancePlan> p = planMapper.selectPage(Page.of(pageNum, pageSize), w);
        return PageResult.of(p.getRecords(), p.getTotal(), (int) p.getCurrent(), (int) p.getSize());
    }

    @Transactional
    public Long create(EquipmentMaintenancePlan req) {
        if (req.getEquipmentId() == null) throw new BizException(ErrorCode.PARAM_INVALID, "设备不能为空");
        if (req.getPlanName() == null || req.getPlanName().isBlank()) throw new BizException(ErrorCode.PARAM_INVALID, "计划名称不能为空");
        EquipmentEntity eqp = equipmentMapper.selectById(req.getEquipmentId());
        if (eqp == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "设备不存在");
        req.setId(null);
        if (req.getStatus() == null) req.setStatus("active");
        if (req.getNotifyBeforeMin() == null) req.setNotifyBeforeMin(60);
        if (req.getNextDueTime() == null && req.getCycleDays() != null) {
            req.setNextDueTime(LocalDateTime.now().plusDays(req.getCycleDays()));
        }
        planMapper.insert(req);
        return req.getId();
    }

    @Transactional
    public void update(EquipmentMaintenancePlan req) {
        if (req.getId() == null) throw new BizException(ErrorCode.PARAM_INVALID, "ID 必填");
        EquipmentMaintenancePlan old = planMapper.selectById(req.getId());
        if (old == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "计划不存在");
        if (req.getPlanName() != null) old.setPlanName(req.getPlanName());
        if (req.getPlanType() != null) old.setPlanType(req.getPlanType());
        if (req.getDescription() != null) old.setDescription(req.getDescription());
        if (req.getCycleDays() != null) old.setCycleDays(req.getCycleDays());
        if (req.getNotifyBeforeMin() != null) old.setNotifyBeforeMin(req.getNotifyBeforeMin());
        if (req.getStatus() != null) old.setStatus(req.getStatus());
        if (req.getNextDueTime() != null) old.setNextDueTime(req.getNextDueTime());
        old.setUpdatedTime(LocalDateTime.now());
        planMapper.updateById(old);
    }

    @Transactional
    public void delete(Long id) {
        planMapper.deleteById(id);
    }

    /**
     * 标记完成:把 lastDoneTime 设为 now,把 nextDueTime 顺延 cycleDays
     * 同时联动写一条 maintenance_done 的 info 预警(便于在预警列表里看到历史)
     */
    @Transactional
    public void markDone(Long id, Long userId) {
        EquipmentMaintenancePlan p = planMapper.selectById(id);
        if (p == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "计划不存在");
        LocalDateTime now = LocalDateTime.now();
        p.setLastDoneTime(now);
        if (p.getCycleDays() != null && p.getCycleDays() > 0) {
            p.setNextDueTime(now.plusDays(p.getCycleDays()));
        }
        p.setUpdatedBy(userId);
        p.setUpdatedTime(now);
        planMapper.updateById(p);

        EquipmentAlertEvent e = new EquipmentAlertEvent();
        e.setEquipmentId(p.getEquipmentId());
        e.setAlertType("maintenance_done");
        e.setSeverity("info");
        e.setTitle("设备维护完成");
        e.setContent("计划「" + p.getPlanName() + "」已执行,下次到期:"
                + (p.getNextDueTime() == null ? "—" : p.getNextDueTime().toString()));
        e.setStatus("resolved");
        e.setTriggeredAt(now);
        e.setResolvedAt(now);
        e.setResolvedBy(userId);
        e.setTenantId("default");
        alertMapper.insert(e);
    }

    /**
     * 维护到期扫描:从 active + 提前通知窗口内 写预警
     */
    public int scanDue() {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<EquipmentMaintenancePlan> w = new LambdaQueryWrapper<>();
        w.eq(EquipmentMaintenancePlan::getStatus, "active")
                .isNotNull(EquipmentMaintenancePlan::getNextDueTime);
        List<EquipmentMaintenancePlan> all = planMapper.selectList(w);
        int created = 0;
        for (EquipmentMaintenancePlan p : all) {
            if (p.getNextDueTime() == null) continue;
            int beforeMin = p.getNotifyBeforeMin() == null ? 60 : p.getNotifyBeforeMin();
            LocalDateTime notifyAt = p.getNextDueTime().minusMinutes(beforeMin);
            if (now.isBefore(notifyAt)) continue;
            // 同计划 12h 内不重复触发
            long openCnt = alertMapper.selectCount(
                    new LambdaQueryWrapper<EquipmentAlertEvent>()
                            .eq(EquipmentAlertEvent::getEquipmentId, p.getEquipmentId())
                            .eq(EquipmentAlertEvent::getAlertType, "maintenance_due")
                            .eq(EquipmentAlertEvent::getStatus, "open")
                            .ge(EquipmentAlertEvent::getTriggeredAt, now.minusHours(12)));
            if (openCnt > 0) continue;
            Map<String, Object> titleExtras = new HashMap<>();
            EquipmentEntity eqp = equipmentMapper.selectById(p.getEquipmentId());
            String eqName = eqp == null ? "#" + p.getEquipmentId() : eqp.getName();
            EquipmentAlertEvent e = new EquipmentAlertEvent();
            e.setEquipmentId(p.getEquipmentId());
            e.setAlertType("maintenance_due");
            e.setSeverity("warn");
            e.setTitle("设备「" + eqName + "」需执行「" + p.getPlanName() + "」");
            e.setContent("计划类型:" + p.getPlanType() + ",到期时间:" + p.getNextDueTime());
            e.setStatus("open");
            e.setTriggeredAt(now);
            e.setTenantId("default");
            alertMapper.insert(e);
            created++;
            log.info("[V3.12][maint] due alert created eq={} plan={}", p.getEquipmentId(), p.getPlanName());
        }
        return created;
    }
}
