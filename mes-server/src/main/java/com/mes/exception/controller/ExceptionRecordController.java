package com.mes.exception.controller;

import com.mes.common.aspect.AuditLog;
import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.exception.domain.ExceptionCreateDTO;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.service.ExceptionRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/exceptions")
@RequiredArgsConstructor
public class ExceptionRecordController {

    private final ExceptionRecordService exceptionService;

    @GetMapping
    @PreAuthorize("hasAuthority('exception:view') or hasAuthority('*:*:*')")
    public R<PageResult<ExceptionRecordEntity>> page(@RequestParam(defaultValue = "1") int pageNo,
                                                      @RequestParam(defaultValue = "20") int pageSize,
                                                      @RequestParam(required = false) String status,
                                                      @RequestParam(required = false) Long workOrderId) {
        return R.ok(exceptionService.pageExceptions(pageNo, pageSize, status, workOrderId));
    }

    @AuditLog(module = "异常管理", action = "上报异常", businessType = "CREATE")
    @PostMapping
    @PreAuthorize("hasAuthority('exception:create') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> create(@Valid @RequestBody ExceptionCreateDTO dto) {
        return R.ok(exceptionService.createException(dto));
    }

    @AuditLog(module = "异常管理", action = "受理异常", businessType = "ACCEPT")
    @PutMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('exception:accept') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> accept(@PathVariable Long id) {
        return R.ok(exceptionService.acceptException(id));
    }

    @AuditLog(module = "异常管理", action = "处理异常", businessType = "PROCESS")
    @PutMapping("/{id}/process")
    @PreAuthorize("hasAuthority('exception:process') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> process(@PathVariable Long id, @RequestParam String result,
                                             @RequestParam(defaultValue = "false") boolean resumeWorkOrder) {
        return R.ok(exceptionService.processException(id, result, resumeWorkOrder));
    }

    @AuditLog(module = "异常管理", action = "关闭异常", businessType = "CLOSE")
    @PutMapping("/{id}/close")
    @PreAuthorize("hasAuthority('exception:close') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> close(@PathVariable Long id) {
        return R.ok(exceptionService.closeException(id));
    }

    /**
     * V3.3 - 异常升级(自动调度或手动触发)
     * 升级链: L1 -> L2 -> L3 -> L4(厂级)
     */
    @AuditLog(module = "异常管理", action = "异常升级", businessType = "ESCALATE")
    @PutMapping("/{id}/escalate")
    @PreAuthorize("hasAuthority('exception:escalate') or hasAuthority('*:*:*')")
    public R<Boolean> escalate(@PathVariable Long id) {
        return R.ok(exceptionService.escalateException(id));
    }
}
