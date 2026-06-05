package com.mes.exception.controller;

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

    @PostMapping
    @PreAuthorize("hasAuthority('exception:create') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> create(@Valid @RequestBody ExceptionCreateDTO dto) {
        return R.ok(exceptionService.createException(dto));
    }

    @PutMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('exception:accept') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> accept(@PathVariable Long id) {
        return R.ok(exceptionService.acceptException(id));
    }

    @PutMapping("/{id}/process")
    @PreAuthorize("hasAuthority('exception:process') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> process(@PathVariable Long id, @RequestParam String result) {
        return R.ok(exceptionService.processException(id, result));
    }

    @PutMapping("/{id}/close")
    @PreAuthorize("hasAuthority('exception:close') or hasAuthority('*:*:*')")
    public R<ExceptionRecordEntity> close(@PathVariable Long id) {
        return R.ok(exceptionService.closeException(id));
    }

    /**
     * V3.3 - 异常升级(自动调度或手动触发)
     * 升级链: L1 -> L2 -> L3 -> L4(厂级)
     */
    @PutMapping("/{id}/escalate")
    @PreAuthorize("hasAuthority('exception:escalate') or hasAuthority('*:*:*')")
    public R<Boolean> escalate(@PathVariable Long id) {
        return R.ok(exceptionService.escalateException(id));
    }
}
