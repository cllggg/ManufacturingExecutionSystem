package com.mes.recall.controller;

import com.mes.common.response.PageResult;
import com.mes.common.response.R;
import com.mes.recall.domain.LotTraceVO;
import com.mes.recall.domain.RecallCreateDTO;
import com.mes.recall.domain.RecallDetailVO;
import com.mes.recall.domain.entity.RecallRecordEntity;
import com.mes.recall.service.RecallService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 批次追溯与召回 - V3.4
 * 提供 4 个核心接口：
 * 1. POST /api/v1/recalls/trace  →  按批次号反查四类单据（向导第 2 步）
 * 2. POST /api/v1/recalls        →  创建召回单（向导第 5 步提交）
 * 3. GET  /api/v1/recalls        →  召回单列表（管理台 + 仪表盘）
 * 4. GET  /api/v1/recalls/{id}   →  召回单详情
 * 5. PUT  /api/v1/recalls/{id}/status →  状态推进（draft→in_progress→completed→closed）
 */
@RestController
@RequestMapping("/api/v1/recalls")
@RequiredArgsConstructor
public class RecallController {

    private final RecallService recallService;

    /** 批次追溯（不创建单据，纯查询） */
    @PostMapping("/trace")
    @PreAuthorize("hasAuthority('recall:trace') or hasAuthority('*:*:*')")
    public R<LotTraceVO> trace(@RequestParam String lotNo) {
        return R.ok(recallService.trace(lotNo));
    }

    /** 创建召回单 */
    @PostMapping
    @PreAuthorize("hasAuthority('recall:create') or hasAuthority('*:*:*')")
    public R<RecallRecordEntity> create(@Valid @RequestBody RecallCreateDTO dto) {
        return R.ok(recallService.createRecall(dto));
    }

    /** 召回单列表 */
    @GetMapping
    @PreAuthorize("hasAuthority('recall:view') or hasAuthority('*:*:*')")
    public R<PageResult<RecallRecordEntity>> page(@RequestParam(defaultValue = "1") int pageNo,
                                                   @RequestParam(defaultValue = "20") int pageSize,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String level,
                                                   @RequestParam(required = false) String lotNo) {
        return R.ok(recallService.pageRecalls(pageNo, pageSize, status, level, lotNo));
    }

    /** 召回单详情（含明细 + 进度） */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('recall:view') or hasAuthority('*:*:*')")
    public R<RecallDetailVO> detail(@PathVariable Long id) {
        return R.ok(recallService.getDetail(id));
    }

    /** 状态推进 */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('recall:update') or hasAuthority('*:*:*')")
    public R<RecallRecordEntity> updateStatus(@PathVariable Long id,
                                               @RequestParam String status,
                                               @RequestParam(required = false) String resultNote) {
        return R.ok(recallService.updateStatus(id, status, resultNote));
    }
}
