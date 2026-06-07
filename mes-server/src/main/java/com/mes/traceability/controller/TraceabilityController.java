package com.mes.traceability.controller;

import com.mes.common.response.R;
import com.mes.traceability.service.TraceabilityService;
import com.mes.workorder.domain.entity.WorkOrderEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 追溯查询接口
 */
@RestController
@RequestMapping("/api/v1/traceability")
@RequiredArgsConstructor
public class TraceabilityController {

    private final TraceabilityService traceabilityService;

    @GetMapping("/{workOrderNo}")
    @PreAuthorize("hasAuthority('trace:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> chain(@PathVariable String workOrderNo) {
        return R.ok(traceabilityService.traceByWorkOrderNo(workOrderNo));
    }

    @GetMapping("/serial/{serialNo}")
    @PreAuthorize("hasAuthority('trace:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> bySerial(@PathVariable String serialNo) {
        return R.ok(traceabilityService.traceBySerial(serialNo));
    }

    @GetMapping("/product/{productId}")
    @PreAuthorize("hasAuthority('trace:view') or hasAuthority('*:*:*')")
    public R<List<WorkOrderEntity>> byProduct(@PathVariable Long productId) {
        return R.ok(traceabilityService.traceByProduct(productId));
    }
}
