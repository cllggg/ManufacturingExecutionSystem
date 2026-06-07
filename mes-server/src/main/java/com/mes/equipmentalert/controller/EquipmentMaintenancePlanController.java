package com.mes.equipmentalert.controller;

import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.equipmentalert.domain.entity.EquipmentMaintenancePlan;
import com.mes.equipmentalert.service.EquipmentMaintenancePlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/equipment-maintenance-plans")
@RequiredArgsConstructor
public class EquipmentMaintenancePlanController {

    private final EquipmentMaintenancePlanService service;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('equipment:view') or hasAuthority('*:*:*')")
    public R<PageResult<EquipmentMaintenancePlan>> page(
            @RequestParam(required = false) Long equipmentId,
            @RequestParam(required = false) String planType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return R.ok(service.page(equipmentId, planType, status, pageNum, pageSize));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('equipment:edit') or hasAuthority('*:*:*')")
    public R<Long> create(@RequestBody EquipmentMaintenancePlan req) {
        return R.ok(service.create(req));
    }

    @PutMapping
    @PreAuthorize("hasAuthority('equipment:edit') or hasAuthority('*:*:*')")
    public R<Void> update(@RequestBody EquipmentMaintenancePlan req) {
        service.update(req);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('equipment:edit') or hasAuthority('*:*:*')")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    @PostMapping("/{id}/done")
    @PreAuthorize("hasAuthority('equipment:edit') or hasAuthority('*:*:*')")
    public R<Void> markDone(@PathVariable Long id, @RequestParam(required = false) Long userId) {
        service.markDone(id, userId);
        return R.ok();
    }
}
