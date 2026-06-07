package com.mes.equipmentalert.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mes.common.response.R;
import com.mes.equipmentalert.domain.entity.EquipmentAlertEvent;
import com.mes.equipmentalert.repository.EquipmentAlertEventMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/equipment-alerts")
@RequiredArgsConstructor
public class EquipmentAlertController {

    private final EquipmentAlertEventMapper alertMapper;

    /**
     * 列出某设备的预警事件(默认仅 open)
     */
    @GetMapping
    @PreAuthorize("hasAuthority('equipment:view') or hasAuthority('*:*:*')")
    public R<List<EquipmentAlertEvent>> list(
            @RequestParam(required = false) Long equipmentId,
            @RequestParam(required = false, defaultValue = "open") String status) {
        LambdaQueryWrapper<EquipmentAlertEvent> w = new LambdaQueryWrapper<>();
        if (equipmentId != null) w.eq(EquipmentAlertEvent::getEquipmentId, equipmentId);
        w.eq(EquipmentAlertEvent::getStatus, status);
        w.orderByDesc(EquipmentAlertEvent::getTriggeredAt);
        w.last("LIMIT 50");
        return R.ok(alertMapper.selectList(w));
    }

    /**
     * 统计 open / acknowledged / resolved 数量
     */
    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('equipment:view') or hasAuthority('*:*:*')")
    public R<Map<String, Long>> stats() {
        Map<String, Long> out = new HashMap<>();
        out.put("open", count("open"));
        out.put("acknowledged", count("acknowledged"));
        out.put("resolved", count("resolved"));
        out.put("total", alertMapper.selectCount(null));
        return R.ok(out);
    }

    @PostMapping("/{id}/ack")
    @PreAuthorize("hasAuthority('equipment:edit') or hasAuthority('*:*:*')")
    public R<Void> ack(@PathVariable Long id) {
        EquipmentAlertEvent e = alertMapper.selectById(id);
        if (e == null) return R.ok();
        e.setStatus("acknowledged");
        alertMapper.updateById(e);
        return R.ok();
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAuthority('equipment:edit') or hasAuthority('*:*:*')")
    public R<Void> resolve(@PathVariable Long id, @RequestParam(required = false) Long userId) {
        EquipmentAlertEvent e = alertMapper.selectById(id);
        if (e == null) return R.ok();
        e.setStatus("resolved");
        e.setResolvedAt(LocalDateTime.now());
        e.setResolvedBy(userId);
        alertMapper.updateById(e);
        return R.ok();
    }

    private long count(String status) {
        return alertMapper.selectCount(new LambdaQueryWrapper<EquipmentAlertEvent>().eq(EquipmentAlertEvent::getStatus, status));
    }
}
