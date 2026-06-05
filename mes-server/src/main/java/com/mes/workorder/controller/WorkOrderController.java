package com.mes.workorder.controller;

import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.workorder.domain.WorkOrderCreateDTO;
import com.mes.workorder.domain.WorkOrderUpdateDTO;
import com.mes.workorder.domain.WorkOrderVO;
import com.mes.workorder.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    @GetMapping
    @PreAuthorize("hasAuthority('workOrder:view') or hasAuthority('*:*:*')")
    public R<PageResult<WorkOrderVO>> page(@RequestParam(defaultValue = "1") int pageNo,
                                            @RequestParam(defaultValue = "20") int pageSize,
                                            @RequestParam(required = false) String status,
                                            @RequestParam(required = false) Long lineId,
                                            @RequestParam(required = false) String keyword) {
        return R.ok(workOrderService.pageWorkOrders(pageNo, pageSize, status, lineId, keyword));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('workOrder:view') or hasAuthority('*:*:*')")
    public R<java.util.Map<String, Long>> stats() {
        return R.ok(workOrderService.countByStatus());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('workOrder:view') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> getById(@PathVariable Long id) {
        return R.ok(workOrderService.getWorkOrder(id));
    }

    @GetMapping("/no/{workOrderNo}")
    @PreAuthorize("hasAuthority('workOrder:view') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> getByNo(@PathVariable String workOrderNo) {
        return R.ok(workOrderService.getWorkOrderByNo(workOrderNo));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('workOrder:create') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> create(@Valid @RequestBody WorkOrderCreateDTO dto) {
        return R.ok(workOrderService.createWorkOrder(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> update(@PathVariable Long id, @Valid @RequestBody WorkOrderUpdateDTO dto) {
        return R.ok(workOrderService.updateWorkOrder(id, dto));
    }

    @PutMapping("/{id}/release")
    @PreAuthorize("hasAuthority('workOrder:release') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> release(@PathVariable Long id) {
        return R.ok(workOrderService.releaseWorkOrder(id));
    }

    @PutMapping("/{id}/start")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> start(@PathVariable Long id) {
        return R.ok(workOrderService.startWorkOrder(id));
    }

    @PutMapping("/{id}/pause")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> pause(@PathVariable Long id, @RequestParam String reason) {
        return R.ok(workOrderService.pauseWorkOrder(id, reason));
    }

    @PutMapping("/{id}/resume")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> resume(@PathVariable Long id) {
        return R.ok(workOrderService.resumeWorkOrder(id));
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> complete(@PathVariable Long id) {
        return R.ok(workOrderService.completeWorkOrder(id));
    }

    @PutMapping("/{id}/close")
    @PreAuthorize("hasAuthority('workOrder:close') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> close(@PathVariable Long id) {
        return R.ok(workOrderService.closeWorkOrder(id));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('workOrder:close') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> cancel(@PathVariable Long id, @RequestParam String reason) {
        return R.ok(workOrderService.cancelWorkOrder(id, reason));
    }
}
