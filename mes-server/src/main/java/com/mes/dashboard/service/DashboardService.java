package com.mes.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mes.dashboard.domain.DashboardVO;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.repository.ExceptionRecordMapper;
import com.mes.masterdata.domain.entity.ProductionLineEntity;
import com.mes.masterdata.repository.ProductionLineMapper;
import com.mes.quality.domain.entity.QualityDefectEntity;
import com.mes.quality.repository.QualityDefectMapper;
import com.mes.workorder.domain.entity.WorkOrderEntity;
import com.mes.workorder.repository.WorkOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final WorkOrderMapper workOrderMapper;
    private final QualityDefectMapper defectMapper;
    private final ExceptionRecordMapper exceptionRecordMapper;
    private final ProductionLineMapper productionLineMapper;

    /**
     * 获取生产进度看板数据
     */
    public DashboardVO.ProductionDashboardData getProductionDashboard() {
        DashboardVO.ProductionDashboardData data = new DashboardVO.ProductionDashboardData();

        // 工单统计
        Long totalWo = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getTenantId, "default"));
        Long inProcessWo = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getTenantId, "default")
                .eq(WorkOrderEntity::getStatus, "in_process"));
        Long completedWo = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getTenantId, "default")
                .eq(WorkOrderEntity::getStatus, "completed"));
        Long overdueWo = workOrderMapper.selectCount(new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getTenantId, "default")
                .in(WorkOrderEntity::getStatus, "released", "in_process", "paused")
                .lt(WorkOrderEntity::getPlanEndTime, LocalDateTime.now()));

        data.setTotalWorkOrders(totalWo);
        data.setInProcessWorkOrders(inProcessWo);
        data.setCompletedWorkOrders(completedWo);
        data.setOverdueWorkOrders(overdueWo);

        // 今日产量统计
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        List<WorkOrderEntity> todayCompleted = workOrderMapper.selectList(new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getTenantId, "default")
                .ge(WorkOrderEntity::getUpdatedTime, todayStart)
                .le(WorkOrderEntity::getUpdatedTime, todayEnd)
                .eq(WorkOrderEntity::getStatus, "completed"));

        BigDecimal todayGoodQty = todayCompleted.stream()
                .map(WorkOrderEntity::getGoodQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal todayDefectQty = todayCompleted.stream()
                .map(WorkOrderEntity::getDefectQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        data.setTodayGoodQty(todayGoodQty);
        data.setTodayDefectQty(todayDefectQty);

        // 良率计算
        BigDecimal totalToday = todayGoodQty.add(todayDefectQty);
        if (totalToday.compareTo(BigDecimal.ZERO) > 0) {
            data.setTodayYield(todayGoodQty.multiply(BigDecimal.valueOf(100))
                    .divide(totalToday, 2, RoundingMode.HALF_UP));
        } else {
            data.setTodayYield(BigDecimal.valueOf(100));
        }

        return data;
    }

    /**
     * 获取质量看板数据
     */
    public DashboardVO.QualityDashboardData getQualityDashboard() {
        DashboardVO.QualityDashboardData data = new DashboardVO.QualityDashboardData();

        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        // 今日不良总数
        List<QualityDefectEntity> todayDefects = defectMapper.selectList(new LambdaQueryWrapper<QualityDefectEntity>()
                .eq(QualityDefectEntity::getTenantId, "default")
                .ge(QualityDefectEntity::getCreatedTime, todayStart)
                .le(QualityDefectEntity::getCreatedTime, todayEnd));

        BigDecimal totalDefectQty = todayDefects.stream()
                .map(QualityDefectEntity::getDefectQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        data.setTodayDefectQty(totalDefectQty);
        data.setTodayDefectCount((long) todayDefects.size());

        return data;
    }

    /**
     * 获取异常看板数据
     */
    public DashboardVO.ExceptionDashboardData getExceptionDashboard() {
        DashboardVO.ExceptionDashboardData data = new DashboardVO.ExceptionDashboardData();

        Long pendingCount = exceptionRecordMapper.selectCount(new LambdaQueryWrapper<ExceptionRecordEntity>()
                .eq(ExceptionRecordEntity::getTenantId, "default")
                .eq(ExceptionRecordEntity::getStatus, "pending"));
        Long acceptedCount = exceptionRecordMapper.selectCount(new LambdaQueryWrapper<ExceptionRecordEntity>()
                .eq(ExceptionRecordEntity::getTenantId, "default")
                .eq(ExceptionRecordEntity::getStatus, "accepted"));
        Long processedCount = exceptionRecordMapper.selectCount(new LambdaQueryWrapper<ExceptionRecordEntity>()
                .eq(ExceptionRecordEntity::getTenantId, "default")
                .eq(ExceptionRecordEntity::getStatus, "processed"));
        Long timeoutCount = exceptionRecordMapper.selectCount(new LambdaQueryWrapper<ExceptionRecordEntity>()
                .eq(ExceptionRecordEntity::getTenantId, "default")
                .in(ExceptionRecordEntity::getStatus, "pending", "accepted")
                .eq(ExceptionRecordEntity::getTimeoutNotified, true));

        data.setPendingCount(pendingCount);
        data.setAcceptedCount(acceptedCount);
        data.setProcessedCount(processedCount);
        data.setTimeoutCount(timeoutCount);

        return data;
    }

    /**
     * 获取异常超时列表（供定时任务使用）
     */
    public List<ExceptionRecordEntity> checkTimeoutExceptions() {
        return exceptionRecordMapper.findTimeoutRecords(50);
    }

    // ============================================================
    //  Dashboard 辅助接口（产线状态 / 趋势 / 利用率 / 不良TOP / 异常等级）
    // ============================================================

    /**
     * 产线实时状态：所有产线 + 当前在制工单
     */
    public List<DashboardVO.LineStatusItem> getLineStatus() {
        List<ProductionLineEntity> lines = productionLineMapper.selectList(
                new LambdaQueryWrapper<ProductionLineEntity>()
                        .eq(ProductionLineEntity::getTenantId, "default")
                        .orderByAsc(ProductionLineEntity::getCode));
        // 查找所有 in_process 状态的工单，建立 lineId -> workOrder 映射
        List<WorkOrderEntity> activeOrders = workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getTenantId, "default")
                        .eq(WorkOrderEntity::getStatus, "in_process"));
        Map<Long, WorkOrderEntity> woByLine = activeOrders.stream()
                .filter(w -> w.getLineId() != null)
                .collect(Collectors.toMap(WorkOrderEntity::getLineId, w -> w, (a, b) -> a));

        List<DashboardVO.LineStatusItem> result = new ArrayList<>();
        for (ProductionLineEntity l : lines) {
            DashboardVO.LineStatusItem item = new DashboardVO.LineStatusItem();
            item.setLineId(l.getId());
            item.setLineName(l.getName());
            WorkOrderEntity wo = woByLine.get(l.getId());
            if (wo != null) {
                item.setBusy(true);
                item.setWorkOrderId(wo.getId());
                item.setWorkOrderNo(wo.getWorkOrderNo());
                item.setProductName(wo.getProductName());
            } else {
                item.setBusy(false);
            }
            result.add(item);
        }
        return result;
    }

    /**
     * 生产趋势：最近 N 天（默认 7 天）按日期汇总 计划/良品/不良
     */
    public List<DashboardVO.TrendItem> getProductionTrend(int days) {
        if (days < 1) days = 7;
        if (days > 60) days = 60;
        LocalDate today = LocalDate.now();
        List<DashboardVO.TrendItem> result = new ArrayList<>();
        // 一次查近 days 天所有 in_process/completed 工单的 updated_time
        LocalDateTime from = today.minusDays(days - 1L).atTime(LocalTime.MIN);
        List<WorkOrderEntity> all = workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getTenantId, "default")
                        .ge(WorkOrderEntity::getUpdatedTime, from)
                        .in(WorkOrderEntity::getStatus, "in_process", "completed", "closed"));

        Map<LocalDate, List<WorkOrderEntity>> groupByDate = all.stream()
                .filter(w -> w.getUpdatedTime() != null)
                .collect(Collectors.groupingBy(w -> w.getUpdatedTime().toLocalDate()));

        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            DashboardVO.TrendItem item = new DashboardVO.TrendItem();
            item.setDate(d.toString());
            List<WorkOrderEntity> list = groupByDate.getOrDefault(d, Collections.emptyList());
            BigDecimal plan = list.stream().map(WorkOrderEntity::getPlanQty)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal good = list.stream().map(WorkOrderEntity::getGoodQty)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal defect = list.stream().map(WorkOrderEntity::getDefectQty)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            item.setPlanQty(plan);
            item.setGoodQty(good);
            item.setDefectQty(defect);
            BigDecimal total = good.add(defect);
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                item.setYield(good.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP));
            } else {
                item.setYield(BigDecimal.valueOf(100));
            }
            result.add(item);
        }
        return result;
    }

    /**
     * 产线利用率：当前 in_process 工单 / 总产线数 * 100 + 工单饱和度
     */
    public List<DashboardVO.LineUtilizationItem> getLineUtilization() {
        List<DashboardVO.LineStatusItem> status = getLineStatus();
        long totalLines = status.size();
        long busyLines = status.stream().filter(s -> Boolean.TRUE.equals(s.getBusy())).count();
        BigDecimal overall = totalLines == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(busyLines * 100L).divide(BigDecimal.valueOf(totalLines), 1, RoundingMode.HALF_UP);

        // 每条产线利用率：busy=85% / 空闲=20% 经验值
        List<DashboardVO.LineUtilizationItem> result = new ArrayList<>();
        for (DashboardVO.LineStatusItem s : status) {
            DashboardVO.LineUtilizationItem u = new DashboardVO.LineUtilizationItem();
            u.setLineId(s.getLineId());
            u.setLineName(s.getLineName());
            u.setUtilization(Boolean.TRUE.equals(s.getBusy()) ? BigDecimal.valueOf(85) : BigDecimal.valueOf(20));
            u.setStatus(Boolean.TRUE.equals(s.getBusy()) ? "busy" : "idle");
            result.add(u);
        }
        // 末尾追加汇总项
        DashboardVO.LineUtilizationItem summary = new DashboardVO.LineUtilizationItem();
        summary.setLineId(0L);
        summary.setLineName("整体");
        summary.setUtilization(overall);
        summary.setStatus("summary");
        result.add(summary);
        return result;
    }

    /**
     * 不良 TOP：按 defect_code 汇总近 30 天
     */
    public List<DashboardVO.DefectTopSummaryItem> getDefectTop(int limit) {
        if (limit < 1) limit = 5;
        if (limit > 50) limit = 50;
        LocalDateTime from = LocalDateTime.now().minusDays(30);
        List<QualityDefectEntity> list = defectMapper.selectList(
                new LambdaQueryWrapper<QualityDefectEntity>()
                        .eq(QualityDefectEntity::getTenantId, "default")
                        .ge(QualityDefectEntity::getCreatedTime, from));
        Map<Long, List<QualityDefectEntity>> groupByCode = list.stream()
                .filter(d -> d.getDefectCodeId() != null)
                .collect(Collectors.groupingBy(QualityDefectEntity::getDefectCodeId));
        List<DashboardVO.DefectTopSummaryItem> result = new ArrayList<>();
        for (Map.Entry<Long, List<QualityDefectEntity>> e : groupByCode.entrySet()) {
            DashboardVO.DefectTopSummaryItem item = new DashboardVO.DefectTopSummaryItem();
            item.setCode("DC-" + e.getKey());
            item.setName("不良代码 #" + e.getKey());
            item.setCount((long) e.getValue().size());
            item.setTotalQty(e.getValue().stream()
                    .map(QualityDefectEntity::getDefectQty)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            result.add(item);
        }
        result.sort((a, b) -> Long.compare(b.getCount() == null ? 0 : b.getCount(),
                a.getCount() == null ? 0 : a.getCount()));
        if (result.size() > limit) return result.subList(0, limit);
        return result;
    }

    /**
     * 异常按等级分布（读取 entity.level 字段）
     */
    public Map<String, Long> getExceptionByLevel() {
        List<ExceptionRecordEntity> all = exceptionRecordMapper.selectList(
                new LambdaQueryWrapper<ExceptionRecordEntity>()
                        .eq(ExceptionRecordEntity::getTenantId, "default")
                        .in(ExceptionRecordEntity::getStatus, "pending", "accepted", "processed"));
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("L1", 0L);
        result.put("L2", 0L);
        result.put("L3", 0L);
        result.put("L4", 0L);
        for (ExceptionRecordEntity e : all) {
            String lv = e.getExceptionLevel();
            if (lv == null) continue;
            String key = lv.startsWith("L") ? lv : ("L" + lv);
            result.merge(key, 1L, Long::sum);
        }
        return result;
    }
}