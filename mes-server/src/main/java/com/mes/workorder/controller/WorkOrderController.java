package com.mes.workorder.controller;

import com.mes.common.aspect.AuditLog;
import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.workorder.domain.RoutingProgressVO;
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
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String lotNo,
                                            @RequestParam(required = false, defaultValue = "false") boolean withRoutingProgress) {
        return R.ok(workOrderService.pageWorkOrders(pageNo, pageSize, status, lineId, keyword, lotNo, withRoutingProgress));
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

    /**
     * V3.6: 加载工单的工艺路线进度(各工序累计报工 + 当前应进行的工序)
     * 用于报工时自动加载路线、显示进度、推荐下一道工序
     */
    @GetMapping("/{id}/routing-progress")
    @PreAuthorize("hasAuthority('workOrder:view') or hasAuthority('*:*:*') or hasAuthority('report:view')")
    public R<RoutingProgressVO> getRoutingProgress(@PathVariable Long id) {
        return R.ok(workOrderService.getRoutingProgress(id));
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

    @AuditLog(module = "工单管理", action = "工单下发", businessType = "RELEASE")
    @PutMapping("/{id}/release")
    @PreAuthorize("hasAuthority('workOrder:release') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> release(@PathVariable Long id) {
        return R.ok(workOrderService.releaseWorkOrder(id));
    }

    @AuditLog(module = "工单管理", action = "工单开工", businessType = "START")
    @PutMapping("/{id}/start")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> start(@PathVariable Long id) {
        return R.ok(workOrderService.startWorkOrder(id));
    }

    @AuditLog(module = "工单管理", action = "首件确认通过", businessType = "FIRST_PIECE_APPROVE")
    @PutMapping("/{id}/first-piece/approve")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> approveFirstPiece(@PathVariable Long id) {
        return R.ok(workOrderService.approveFirstPiece(id));
    }

    @AuditLog(module = "工单管理", action = "首件确认驳回", businessType = "FIRST_PIECE_REJECT")
    @PutMapping("/{id}/first-piece/reject")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> rejectFirstPiece(@PathVariable Long id, @RequestParam String reason) {
        return R.ok(workOrderService.rejectFirstPiece(id, reason));
    }

    @AuditLog(module = "工单管理", action = "工单暂停", businessType = "PAUSE")
    @PutMapping("/{id}/pause")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> pause(@PathVariable Long id, @RequestParam String reason
            , @RequestParam(required = false) String pauseType) {
        return R.ok(workOrderService.pauseWorkOrder(id, reason, pauseType));
    }

    @AuditLog(module = "工单管理", action = "工单恢复", businessType = "RESUME")
    @PutMapping("/{id}/resume")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> resume(@PathVariable Long id) {
        return R.ok(workOrderService.resumeWorkOrder(id));
    }

    @AuditLog(module = "工单管理", action = "工单完工", businessType = "COMPLETE")
    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('workOrder:update') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> complete(@PathVariable Long id) {
        return R.ok(workOrderService.completeWorkOrder(id));
    }

    @AuditLog(module = "工单管理", action = "工单关闭", businessType = "CLOSE")
    @PutMapping("/{id}/close")
    @PreAuthorize("hasAuthority('workOrder:close') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> close(@PathVariable Long id) {
        return R.ok(workOrderService.closeWorkOrder(id));
    }

    @AuditLog(module = "工单管理", action = "工单取消", businessType = "CANCEL")
    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('workOrder:close') or hasAuthority('*:*:*')")
    public R<WorkOrderVO> cancel(@PathVariable Long id, @RequestParam String reason) {
        return R.ok(workOrderService.cancelWorkOrder(id, reason));
    }
}
