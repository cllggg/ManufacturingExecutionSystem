package com.mes.report.controller;

import com.mes.common.aspect.AuditLog;
import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.report.domain.ProductionReportCreateDTO;
import com.mes.report.domain.ProductionReportVO;
import com.mes.report.service.ProductionReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ProductionReportController {

    private final ProductionReportService reportService;

    @GetMapping
    @PreAuthorize("hasAuthority('report:view') or hasAuthority('*:*:*')")
    public R<PageResult<ProductionReportVO>> page(@RequestParam(defaultValue = "1") int pageNo,
                                                   @RequestParam(defaultValue = "20") int pageSize,
                                                   @RequestParam(required = false) Long workOrderId,
                                                   @RequestParam(required = false) Long employeeId,
                                                   @RequestParam(required = false) Long operationId,
                                                   @RequestParam(required = false) Long equipmentId,
                                                   @RequestParam(required = false) String lotNo) {
        return R.ok(reportService.pageReports(pageNo, pageSize, workOrderId, employeeId, operationId, equipmentId, lotNo));
    }

    @AuditLog(module = "报工管理", action = "提交报工", businessType = "SUBMIT")
    @PostMapping
    @PreAuthorize("hasAuthority('report:create') or hasAuthority('*:*:*')")
    public R<ProductionReportVO> submit(@Valid @RequestBody ProductionReportCreateDTO dto) {
        return R.ok(reportService.submitReport(dto));
    }

    @AuditLog(module = "报工管理", action = "删除报工", businessType = "DELETE")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('report:revoke') or hasAuthority('*:*:*')")
    public R<Void> delete(@PathVariable Long id) {
        reportService.deleteReport(id);
        return R.ok();
    }
}
