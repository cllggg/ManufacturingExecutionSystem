package com.mes.serialnumber.controller;

import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.serialnumber.domain.SerialNumberDTOs;
import com.mes.serialnumber.domain.entity.SerialNumberEntity;
import com.mes.serialnumber.service.SerialNumberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/serial-numbers")
@RequiredArgsConstructor
public class SerialNumberController {

    private final SerialNumberService service;

    @PostMapping
    @PreAuthorize("hasAuthority('report:edit') or hasAuthority('*:*:*')")
    public R<Long> create(@Valid @RequestBody SerialNumberDTOs.CreateRequest req) {
        return R.ok(service.create(req));
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAuthority('report:edit') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> batchCreate(@Valid @RequestBody SerialNumberDTOs.BatchCreateRequest req) {
        int ok = service.batchCreate(req);
        Map<String, Object> ret = new HashMap<>();
        ret.put("inserted", ok);
        ret.put("total", req.getSerialNos() == null ? 0 : req.getSerialNos().size());
        return R.ok(ret);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('report:view') or hasAuthority('*:*:*') or hasAuthority('trace:view')")
    public R<PageResult<SerialNumberEntity>> page(SerialNumberDTOs.QueryRequest req) {
        return R.ok(service.page(req));
    }

    @GetMapping("/by-no/{serialNo}")
    @PreAuthorize("hasAuthority('report:view') or hasAuthority('*:*:*') or hasAuthority('trace:view')")
    public R<SerialNumberEntity> byNo(@PathVariable String serialNo) {
        return R.ok(service.findByNo(serialNo));
    }

    @GetMapping("/by-work-order/{workOrderId}")
    @PreAuthorize("hasAuthority('report:view') or hasAuthority('*:*:*') or hasAuthority('trace:view')")
    public R<List<SerialNumberEntity>> byWorkOrder(@PathVariable Long workOrderId) {
        return R.ok(service.findByWorkOrder(workOrderId));
    }

    @GetMapping("/by-lot/{lotNo}")
    @PreAuthorize("hasAuthority('report:view') or hasAuthority('*:*:*') or hasAuthority('trace:view')")
    public R<List<SerialNumberEntity>> byLot(@PathVariable String lotNo) {
        return R.ok(service.findByLot(lotNo));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('report:edit') or hasAuthority('*:*:*')")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam(required = false) String status,
                                @RequestParam(required = false) String qualityStatus) {
        service.updateStatus(id, status, qualityStatus);
        return R.ok();
    }

    @PutMapping("/batch-mark-by-lot")
    @PreAuthorize("hasAuthority('recall:edit') or hasAuthority('*:*:*')")
    public R<Integer> batchMarkByLot(@RequestParam String lotNo, @RequestParam String status,
                                     @RequestParam(required = false) String qualityStatus) {
        return R.ok(service.batchMarkByLot(lotNo, status, qualityStatus));
    }
}
