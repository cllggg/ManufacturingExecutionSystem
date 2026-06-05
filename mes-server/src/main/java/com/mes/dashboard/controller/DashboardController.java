package com.mes.dashboard.controller;

import com.mes.common.response.R;
import com.mes.dashboard.domain.DashboardVO;
import com.mes.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/production")
    @PreAuthorize("hasAuthority('dashboard:view') or hasAuthority('*:*:*')")
    public R<DashboardVO.ProductionDashboardData> productionDashboard() {
        return R.ok(dashboardService.getProductionDashboard());
    }

    @GetMapping("/quality")
    @PreAuthorize("hasAuthority('dashboard:view') or hasAuthority('*:*:*')")
    public R<DashboardVO.QualityDashboardData> qualityDashboard() {
        return R.ok(dashboardService.getQualityDashboard());
    }

    @GetMapping("/exception")
    @PreAuthorize("hasAuthority('exception:view') or hasAuthority('*:*:*')")
    public R<DashboardVO.ExceptionDashboardData> exceptionDashboard() {
        return R.ok(dashboardService.getExceptionDashboard());
    }

    /**
     * 产线实时状态列表
     */
    @GetMapping("/line-status")
    public R<List<DashboardVO.LineStatusItem>> lineStatus() {
        return R.ok(dashboardService.getLineStatus());
    }

    /**
     * 生产趋势（最近 N 天）
     */
    @GetMapping("/production-trend")
    public R<List<DashboardVO.TrendItem>> productionTrend(@RequestParam(defaultValue = "7") int days) {
        return R.ok(dashboardService.getProductionTrend(days));
    }

    /**
     * 产线利用率
     */
    @GetMapping("/line-utilization")
    public R<List<DashboardVO.LineUtilizationItem>> lineUtilization() {
        return R.ok(dashboardService.getLineUtilization());
    }

    /**
     * 不良 TOP
     */
    @GetMapping("/defect-top")
    public R<List<DashboardVO.DefectTopSummaryItem>> defectTop(@RequestParam(defaultValue = "5") int limit) {
        return R.ok(dashboardService.getDefectTop(limit));
    }

    /**
     * 异常按等级分布
     */
    @GetMapping("/exception-by-level")
    public R<Map<String, Long>> exceptionByLevel() {
        return R.ok(dashboardService.getExceptionByLevel());
    }
}