package com.mes.quality.controller;

import com.mes.common.aspect.AuditLog;
import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.quality.domain.QualityDefectCreateDTO;
import com.mes.quality.domain.entity.QualityDefectEntity;
import com.mes.quality.service.QualityDefectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/defects")
@RequiredArgsConstructor
public class QualityDefectController {

    private final QualityDefectService defectService;

    @GetMapping
    @PreAuthorize("hasAuthority('quality:view') or hasAuthority('*:*:*')")
    public R<PageResult<QualityDefectEntity>> page(@RequestParam(defaultValue = "1") int pageNo,
                                                    @RequestParam(defaultValue = "20") int pageSize,
                                                    @RequestParam(required = false) Long workOrderId,
                                                    @RequestParam(required = false) Long defectCodeId,
                                                    @RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) String responsibilityType,
                                                    @RequestParam(required = false) String disposition,
                                                    @RequestParam(required = false) String startDate,
                                                    @RequestParam(required = false) String endDate) {
        return R.ok(defectService.pageDefects(pageNo, pageSize, workOrderId, defectCodeId,
                keyword, responsibilityType, disposition, startDate, endDate));
    }

    @AuditLog(module = "质量管理", action = "创建不良记录", businessType = "CREATE")
    @PostMapping
    @PreAuthorize("hasAuthority('quality:create') or hasAuthority('*:*:*')")
    public R<QualityDefectEntity> create(@Valid @RequestBody QualityDefectCreateDTO dto) {
        return R.ok(defectService.createDefect(dto));
    }

    /**
     * V3.3 - 不良返工闭环:复检
     * disposition=rework 的不良,记录复检结果
     * @param defectId 不良ID
     * @param status  复检状态 in_progress/completed/failed
     * @param result  复检结论
     */
    @AuditLog(module = "质量管理", action = "不良返工复检", businessType = "REWORK")
    @PutMapping("/{defectId}/rework")
    @PreAuthorize("hasAuthority('quality:rework') or hasAuthority('*:*:*')")
    public R<QualityDefectEntity> closeRework(@PathVariable Long defectId,
                                              @RequestParam String status,
                                              @RequestParam(required = false) String result) {
        return R.ok(defectService.closeRework(defectId, status, result, null));
    }

    @GetMapping("/top")
    @PreAuthorize("hasAuthority('quality:view') or hasAuthority('*:*:*')")
    public R<List<Map<String, Object>>> getTop(@RequestParam(defaultValue = "10") int topN) {
        return R.ok(defectService.getDefectTop(topN));
    }

    /**
     * 不良记录聚合统计（不受分页影响，按筛选条件返回全量聚合）
     * 供列表页 KPI 卡片使用：避免「总数 / 不良件数 / 待返工 / 已报废」只统计当前页
     */
    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('quality:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> stats(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) String responsibilityType,
                                        @RequestParam(required = false) String disposition,
                                        @RequestParam(required = false) String startDate,
                                        @RequestParam(required = false) String endDate) {
        return R.ok(defectService.statsDefects(keyword, responsibilityType, disposition, startDate, endDate));
    }
}