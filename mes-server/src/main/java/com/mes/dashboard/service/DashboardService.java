package com.mes.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mes.dashboard.domain.DashboardVO;
import com.mes.exception.domain.entity.ExceptionRecordEntity;
import com.mes.exception.repository.ExceptionRecordMapper;
import com.mes.masterdata.domain.entity.OperationEntity;
import com.mes.masterdata.domain.entity.ProductionLineEntity;
import com.mes.masterdata.repository.EquipmentMapper;
import com.mes.masterdata.repository.OperationMapper;
import com.mes.masterdata.repository.ProductionLineMapper;
import com.mes.masterdata.domain.entity.EquipmentEntity;
import com.mes.exceptiontype.repository.ExceptionTypeMapper;
import com.mes.quality.domain.entity.QualityDefectEntity;
import com.mes.quality.repository.QualityDefectMapper;
import com.mes.report.domain.entity.ProductionReportEntity;
import com.mes.report.repository.ProductionReportMapper;
import com.mes.workorder.domain.entity.WorkOrderEntity;
import com.mes.workorder.repository.WorkOrderMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    // V3.12 - 缓存 key 前缀带 schema 版本：升级反序列化方式后自动废弃旧 cache
    private static final String CK = "v12:dashboard:";

    private final WorkOrderMapper workOrderMapper;
    private final QualityDefectMapper defectMapper;
    private final ExceptionRecordMapper exceptionRecordMapper;
    private final ProductionLineMapper productionLineMapper;
    private final OperationMapper operationMapper;
    /** V3.7 工序维度聚合用 */
    private final ProductionReportMapper reportMapper;
    /** V3.9 设备 OEE 聚合用 */
    private final EquipmentMapper equipmentMapper;
    /** V3.11 设备 OEE 深钻 - 解析异常类型名 */
    private final ExceptionTypeMapper exceptionTypeMapper;
    /** V3.11 仪表板缓存 */
    private final DashboardCache cache;
    private final ObjectMapper objectMapper;

    /**
     * 获取生产进度看板数据
     */
    public DashboardVO.ProductionDashboardData getProductionDashboard() {
        return cache.computeOrGet(CK + "prod:default", Duration.ofSeconds(30), this::buildProductionDashboard,
                objectMapper, DashboardVO.ProductionDashboardData.class);
    }

    private DashboardVO.ProductionDashboardData buildProductionDashboard() {
        DashboardVO.ProductionDashboardData data = new DashboardVO.ProductionDashboardData();

        // 工单统计 - 一次聚合查询替代多次 selectCount
        Map<String, Long> statusCounts = new HashMap<>();
        for (Map<String, Object> row : workOrderMapper.countByStatus("default")) {
            String status = (String) row.get("status");
            Object cnt = row.get("cnt");
            statusCounts.put(status, cnt instanceof Number ? ((Number) cnt).longValue() : 0L);
        }
        long totalWo = statusCounts.values().stream().mapToLong(Long::longValue).sum();
        long inProcessWo = statusCounts.getOrDefault("in_process", 0L)
                + statusCounts.getOrDefault("first_piece_pending", 0L);
        long completedWo = statusCounts.getOrDefault("completed", 0L);

        // V4.0 今日产出：基于报工记录 report_time 而非工单 updated_time
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        List<ProductionReportEntity> todayReports = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .ge(ProductionReportEntity::getReportTime, todayStart)
                        .le(ProductionReportEntity::getReportTime, todayEnd));

        BigDecimal todayGoodQty = todayReports.stream()
                .map(ProductionReportEntity::getGoodQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal todayDefectQty = todayReports.stream()
                .map(ProductionReportEntity::getDefectQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 超期工单查询
        long overdueWo = workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getTenantId, "default")
                        .in(WorkOrderEntity::getStatus, "released", "first_piece_pending", "in_process", "paused")
                        .lt(WorkOrderEntity::getPlanEndTime, LocalDateTime.now()));

        data.setTotalWorkOrders(totalWo);
        data.setInProcessWorkOrders(inProcessWo);
        data.setCompletedWorkOrders(completedWo);
        data.setOverdueWorkOrders(overdueWo);
        data.setTodayGoodQty(todayGoodQty);
        data.setTodayDefectQty(todayDefectQty);

        // V4.1 今日计划 = 所有非完成/非关闭工单的计划产量之和
        BigDecimal todayPlanQty = BigDecimal.ZERO;
        try {
            todayPlanQty = workOrderMapper.selectList(
                    new LambdaQueryWrapper<WorkOrderEntity>()
                            .eq(WorkOrderEntity::getTenantId, "default")
                            .in(WorkOrderEntity::getStatus, "released", "first_piece_pending", "in_process", "paused"))
                    .stream()
                    .map(WorkOrderEntity::getPlanQty)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        } catch (Exception e) {
            log.warn("Failed to calculate todayPlanQty", e);
        }
        data.setTodayPlanQty(todayPlanQty);

        // V4.1 今日开工工单数（actualStartTime 在今天）
        long todayStartCount = workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getTenantId, "default")
                        .ge(WorkOrderEntity::getActualStartTime, todayStart)
                        .le(WorkOrderEntity::getActualStartTime, todayEnd));
        data.setTodayStartCount(todayStartCount);

        // V4.1 今日完工工单数（actualEndTime 在今天）
        long todayCompleteCount = workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getTenantId, "default")
                        .eq(WorkOrderEntity::getStatus, "completed")
                        .ge(WorkOrderEntity::getActualEndTime, todayStart)
                        .le(WorkOrderEntity::getActualEndTime, todayEnd));
        data.setTodayCompleteCount(todayCompleteCount);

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
        return cache.computeOrGet(CK + "qual:default", Duration.ofSeconds(30), this::buildQualityDashboard,
                objectMapper, DashboardVO.QualityDashboardData.class);
    }

    private DashboardVO.QualityDashboardData buildQualityDashboard() {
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

        // V4.1 返工率/报废率（基于本月缺陷数据）
        LocalDateTime monthStart = LocalDateTime.of(LocalDate.now().withDayOfMonth(1), LocalTime.MIN);
        List<QualityDefectEntity> monthDefects = defectMapper.selectList(
                new LambdaQueryWrapper<QualityDefectEntity>()
                        .eq(QualityDefectEntity::getTenantId, "default")
                        .ge(QualityDefectEntity::getCreatedTime, monthStart));
        BigDecimal monthTotalDefect = monthDefects.stream()
                .map(QualityDefectEntity::getDefectQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal monthRework = monthDefects.stream()
                .filter(d -> "rework".equals(d.getDisposition()))
                .map(QualityDefectEntity::getDefectQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal monthScrap = monthDefects.stream()
                .filter(d -> "scrap".equals(d.getDisposition()))
                .map(QualityDefectEntity::getDefectQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (monthTotalDefect.compareTo(BigDecimal.ZERO) > 0) {
            data.setReworkRate(monthRework.multiply(BigDecimal.valueOf(100))
                    .divide(monthTotalDefect, 2, RoundingMode.HALF_UP));
            data.setScrapRate(monthScrap.multiply(BigDecimal.valueOf(100))
                    .divide(monthTotalDefect, 2, RoundingMode.HALF_UP));
        } else {
            data.setReworkRate(BigDecimal.ZERO);
            data.setScrapRate(BigDecimal.ZERO);
        }
        // V4.1 平均工时：基于本月报工记录的时间跨度估算
        try {
            BigDecimal avgHours = reportMapper.calcAvgWorkHoursMonth("default", monthStart);
            data.setAvgWorkHours(avgHours != null ? avgHours : BigDecimal.ZERO);
        } catch (Exception e) {
            data.setAvgWorkHours(BigDecimal.ZERO);
        }

        return data;
    }

    /**
     * 获取异常看板数据
     */
    public DashboardVO.ExceptionDashboardData getExceptionDashboard() {
        return cache.computeOrGet(CK + "exc:default", Duration.ofSeconds(30), this::buildExceptionDashboard,
                objectMapper, DashboardVO.ExceptionDashboardData.class);
    }

    private DashboardVO.ExceptionDashboardData buildExceptionDashboard() {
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

        // V4.1 异常准时关闭率（本月已关闭且未超时的异常占比）
        try {
            LocalDateTime monthStart = LocalDateTime.of(LocalDate.now().withDayOfMonth(1), LocalTime.MIN);
            Long monthClosedTotal = exceptionRecordMapper.selectCount(
                    new LambdaQueryWrapper<ExceptionRecordEntity>()
                            .eq(ExceptionRecordEntity::getTenantId, "default")
                            .eq(ExceptionRecordEntity::getStatus, "closed")
                            .ge(ExceptionRecordEntity::getClosedTime, monthStart));
            Long monthClosedOnTime = exceptionRecordMapper.selectCount(
                    new LambdaQueryWrapper<ExceptionRecordEntity>()
                            .eq(ExceptionRecordEntity::getTenantId, "default")
                            .eq(ExceptionRecordEntity::getStatus, "closed")
                            .ge(ExceptionRecordEntity::getClosedTime, monthStart)
                            .apply("(timeout_at IS NULL OR closed_time <= timeout_at)"));
            if (monthClosedTotal != null && monthClosedTotal > 0) {
                data.setOnTimeCloseRate(BigDecimal.valueOf(monthClosedOnTime)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(monthClosedTotal), 2, RoundingMode.HALF_UP));
            } else {
                data.setOnTimeCloseRate(BigDecimal.valueOf(100));
            }
        } catch (Exception e) {
            log.warn("Failed to calculate onTimeCloseRate", e);
            data.setOnTimeCloseRate(BigDecimal.valueOf(100));
        }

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
        List<DashboardVO.LineStatusItem> out = cache.computeOrGet(
                CK + "line-status:default", Duration.ofSeconds(20),
                this::buildLineStatus, objectMapper,
                new TypeReference<List<DashboardVO.LineStatusItem>>() {});
        return out == null ? Collections.emptyList() : out;
    }

    private List<DashboardVO.LineStatusItem> buildLineStatus() {
        List<ProductionLineEntity> lines = productionLineMapper.selectList(
                new LambdaQueryWrapper<ProductionLineEntity>()
                        .eq(ProductionLineEntity::getTenantId, "default")
                        .orderByAsc(ProductionLineEntity::getCode));
        // V4.0 查找所有 first_piece_pending / in_process 状态的工单
        List<WorkOrderEntity> activeOrders = workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getTenantId, "default")
                        .in(WorkOrderEntity::getStatus, "first_piece_pending", "in_process"));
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
        final int d = days;
        List<DashboardVO.TrendItem> out = cache.computeOrGet(
                CK + "prod-trend:" + d, Duration.ofSeconds(30),
                () -> buildProductionTrend(d), objectMapper,
                new TypeReference<List<DashboardVO.TrendItem>>() {});
        return out == null ? Collections.emptyList() : out;
    }

    private List<DashboardVO.TrendItem> buildProductionTrend(int days) {
        if (days < 1) days = 7;
        if (days > 60) days = 60;
        LocalDate today = LocalDate.now();
        List<DashboardVO.TrendItem> result = new ArrayList<>();

        // V4.0 数据口径修正：基于报工记录 report_time 聚合，而非工单 updated_time
        LocalDateTime from = today.minusDays(days - 1L).atTime(LocalTime.MIN);
        LocalDateTime to = today.plusDays(1).atTime(LocalTime.MIN);
        List<Map<String, Object>> aggRows = reportMapper.aggregateByDate("default", from, to);

        Map<LocalDate, Map<String, Object>> aggByDate = new HashMap<>();
        for (Map<String, Object> row : aggRows) {
            Object dateObj = row.get("report_date");
            if (dateObj != null) {
                LocalDate date = dateObj instanceof java.sql.Date
                        ? ((java.sql.Date) dateObj).toLocalDate()
                        : LocalDate.parse(dateObj.toString());
                aggByDate.put(date, row);
            }
        }

        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            DashboardVO.TrendItem item = new DashboardVO.TrendItem();
            item.setDate(d.toString());
            Map<String, Object> row = aggByDate.get(d);
            BigDecimal planQty = BigDecimal.ZERO; // 计划从工单维度获取
            BigDecimal goodQty = BigDecimal.ZERO;
            BigDecimal defectQty = BigDecimal.ZERO;
            if (row != null) {
                Object good = row.get("good_qty");
                Object defect = row.get("defect_qty");
                goodQty = good instanceof BigDecimal ? (BigDecimal) good : (good != null ? new BigDecimal(good.toString()) : BigDecimal.ZERO);
                defectQty = defect instanceof BigDecimal ? (BigDecimal) defect : (defect != null ? new BigDecimal(defect.toString()) : BigDecimal.ZERO);
            }
            item.setPlanQty(planQty);
            item.setGoodQty(goodQty);
            item.setDefectQty(defectQty);
            BigDecimal total = goodQty.add(defectQty);
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                item.setYield(goodQty.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP));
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
        List<DashboardVO.LineUtilizationItem> out = cache.computeOrGet(
                CK + "line-util:default", Duration.ofSeconds(20),
                this::buildLineUtilization, objectMapper,
                new TypeReference<List<DashboardVO.LineUtilizationItem>>() {});
        return out == null ? Collections.emptyList() : out;
    }

    private List<DashboardVO.LineUtilizationItem> buildLineUtilization() {
        // 走 buildLineStatus() 而非 getLineStatus()，避免命中 Redis 缓存后
        // Jackson 把元素反序列化为 LinkedHashMap、导致后续 getter 调用 ClassCastException
        List<DashboardVO.LineStatusItem> status = buildLineStatus();
        long totalLines = status.size();
        long busyLines = status.stream().filter(s -> Boolean.TRUE.equals(s.getBusy())).count();
        BigDecimal overall = totalLines == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(busyLines * 100L).divide(BigDecimal.valueOf(totalLines), 1, RoundingMode.HALF_UP);

        // V4.0 产线利用率基于实际工单进度：reportedQty / planQty * 100
        List<DashboardVO.LineUtilizationItem> result = new ArrayList<>();
        for (DashboardVO.LineStatusItem s : status) {
            DashboardVO.LineUtilizationItem u = new DashboardVO.LineUtilizationItem();
            u.setLineId(s.getLineId());
            u.setLineName(s.getLineName());
            if (Boolean.TRUE.equals(s.getBusy())) {
                // 查询该产线当前工单的实际进度
                WorkOrderEntity wo = workOrderMapper.selectById(s.getWorkOrderId());
                if (wo != null && wo.getPlanQty().compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal progress = wo.getReportedQty()
                            .multiply(BigDecimal.valueOf(100))
                            .divide(wo.getPlanQty(), 1, RoundingMode.HALF_UP);
                    u.setUtilization(progress.compareTo(BigDecimal.valueOf(10)) < 0
                            ? BigDecimal.valueOf(10) : progress); // 最低 10%
                } else {
                    u.setUtilization(BigDecimal.valueOf(30));
                }
                u.setStatus("busy");
            } else {
                u.setUtilization(BigDecimal.ZERO);
                u.setStatus("idle");
            }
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
        int l = limit;
        List<DashboardVO.DefectTopSummaryItem> out = cache.computeOrGet(
                CK + "defect-top:" + l, Duration.ofSeconds(60),
                () -> buildDefectTop(l), objectMapper,
                new TypeReference<List<DashboardVO.DefectTopSummaryItem>>() {});
        return out == null ? Collections.emptyList() : out;
    }

    private List<DashboardVO.DefectTopSummaryItem> buildDefectTop(int limit) {
        if (limit < 1) limit = 5;
        if (limit > 50) limit = 50;
        LocalDateTime from = LocalDateTime.now().minusDays(30);
        List<Map<String, Object>> rows = defectMapper.selectDefectTopSince("default", from, limit);
        List<DashboardVO.DefectTopSummaryItem> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            DashboardVO.DefectTopSummaryItem item = new DashboardVO.DefectTopSummaryItem();
            item.setCode(String.valueOf(row.getOrDefault("defectCode", "")));
            item.setName(String.valueOf(row.getOrDefault("defectName", "")));
            item.setCount(row.get("defectCount") instanceof Number ? ((Number) row.get("defectCount")).longValue() : 0L);
            Object qty = row.get("totalDefectQty");
            item.setTotalQty(qty instanceof BigDecimal ? (BigDecimal) qty : (qty != null ? new BigDecimal(String.valueOf(qty)) : BigDecimal.ZERO));
            result.add(item);
        }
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

    /**
     * V3.7 - 工序维度良率/产量统计(用于 Dashboard 工序良率柱图)
     * 聚合最近 30 天的 production_report,按 operation_id 分组,取良品率/报工量/不良数。
     * 没数据的工序不会出现在结果中(避免空表干扰)。
     */
    public List<DashboardVO.OperationQualityItem> getOperationQuality(int days) {
        int d = Math.max(1, days);
        List<DashboardVO.OperationQualityItem> out = cache.computeOrGet(
                CK + "op-quality:" + d, Duration.ofSeconds(45),
                () -> buildOperationQuality(d), objectMapper,
                new TypeReference<List<DashboardVO.OperationQualityItem>>() {});
        return out == null ? Collections.emptyList() : out;
    }

    private List<DashboardVO.OperationQualityItem> buildOperationQuality(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(Math.max(1, days));
        // 一次拉取所有有工序的报工
        List<ProductionReportEntity> all = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .isNotNull(ProductionReportEntity::getOperationId)
                        .ge(ProductionReportEntity::getReportTime, since));
        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        // 内存聚合
        Map<Long, BigDecimal[]> agg = new LinkedHashMap<>();   // opId -> [report, good, defect]
        Map<Long, Long> counts = new HashMap<>();
        for (ProductionReportEntity r : all) {
            Long opId = r.getOperationId();
            if (opId == null) continue;
            BigDecimal[] stat = agg.computeIfAbsent(opId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            stat[0] = stat[0].add(r.getReportQty() == null ? BigDecimal.ZERO : r.getReportQty());
            stat[1] = stat[1].add(r.getGoodQty() == null ? BigDecimal.ZERO : r.getGoodQty());
            stat[2] = stat[2].add(r.getDefectQty() == null ? BigDecimal.ZERO : r.getDefectQty());
            counts.merge(opId, 1L, Long::sum);
        }

        // 批量加载工序名(避免 N+1)
        Map<Long, OperationEntity> opMap = new HashMap<>();
        if (!agg.isEmpty()) {
            List<OperationEntity> ops = operationMapper.selectBatchIds(agg.keySet());
            for (OperationEntity o : ops) {
                opMap.put(o.getId(), o);
            }
        }

        List<DashboardVO.OperationQualityItem> out = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal[]> e : agg.entrySet()) {
            DashboardVO.OperationQualityItem item = new DashboardVO.OperationQualityItem();
            item.setOperationId(e.getKey());
            OperationEntity op = opMap.get(e.getKey());
            if (op != null) {
                item.setOperationCode(op.getCode());
                item.setOperationName(op.getName());
            } else {
                item.setOperationName("工序#" + e.getKey());
            }
            item.setReportQty(e.getValue()[0]);
            item.setGoodQty(e.getValue()[1]);
            item.setDefectQty(e.getValue()[2]);
            BigDecimal report = e.getValue()[0];
            BigDecimal yield = report.compareTo(BigDecimal.ZERO) > 0
                    ? e.getValue()[1].multiply(BigDecimal.valueOf(100))
                        .divide(report, 2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(100);
            item.setYieldRate(yield);
            item.setReportCount(counts.getOrDefault(e.getKey(), 0L));
            out.add(item);
        }
        // 按报工量降序,前 10
        out.sort((a, b) -> b.getReportQty().compareTo(a.getReportQty()));
        if (out.size() > 10) {
            return out.subList(0, 10);
        }
        return out;
    }

    /**
     * V3.9 - 设备 OEE 排行 Top10
     * 简版公式: OEE = 质量(%) × 利用率得分(0-1) × 100
     * - 质量 = goodQty / reportQty
     * - 利用率 = 该设备日均报工数 / 全部设备日均报工数中位数, 封顶 1.0
     * 排名按 OEE 降序
     */
    public List<DashboardVO.EquipmentOEEItem> getEquipmentOEE(int days) {
        int d = Math.max(1, days);
        String key = CK + "oee:" + d;
        List<DashboardVO.EquipmentOEEItem> cached = cache.computeOrGet(key, Duration.ofSeconds(45),
                () -> buildEquipmentOEE(d),
                objectMapper,
                new TypeReference<List<DashboardVO.EquipmentOEEItem>>() {});
        if (cached == null) return Collections.emptyList();
        return cached;
    }

    private List<DashboardVO.EquipmentOEEItem> buildEquipmentOEE(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        List<ProductionReportEntity> all = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .isNotNull(ProductionReportEntity::getEquipmentId)
                        .ge(ProductionReportEntity::getReportTime, since));
        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        // 设备维度的报工/良品/不良/天数/天数对应日数
        Map<Long, BigDecimal[]> agg = new LinkedHashMap<>();   // eqId -> [report, good, defect]
        Map<Long, Long> counts = new HashMap<>();
        Map<Long, Set<LocalDate>> daySets = new HashMap<>();
        for (ProductionReportEntity r : all) {
            Long eqId = r.getEquipmentId();
            if (eqId == null) continue;
            BigDecimal[] stat = agg.computeIfAbsent(eqId, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            stat[0] = stat[0].add(r.getReportQty() == null ? BigDecimal.ZERO : r.getReportQty());
            stat[1] = stat[1].add(r.getGoodQty() == null ? BigDecimal.ZERO : r.getGoodQty());
            stat[2] = stat[2].add(r.getDefectQty() == null ? BigDecimal.ZERO : r.getDefectQty());
            counts.merge(eqId, 1L, Long::sum);
            if (r.getReportTime() != null) {
                daySets.computeIfAbsent(eqId, k -> new HashSet<>())
                        .add(r.getReportTime().toLocalDate());
            }
        }

        if (agg.isEmpty()) return Collections.emptyList();

        // 计算日均报工数, 取中位数作为基准
        List<BigDecimal> dailyAverages = new ArrayList<>();
        for (Map.Entry<Long, Set<LocalDate>> e : daySets.entrySet()) {
            Long eqId = e.getKey();
            int dayCount = Math.max(1, e.getValue().size());
            BigDecimal[] stat = agg.get(eqId);
            if (stat == null) continue;
            BigDecimal avg = stat[0].divide(BigDecimal.valueOf(dayCount), 4, RoundingMode.HALF_UP);
            dailyAverages.add(avg);
        }
        Collections.sort(dailyAverages);
        BigDecimal benchmark = dailyAverages.isEmpty()
                ? BigDecimal.ONE
                : dailyAverages.get(dailyAverages.size() / 2);
        if (benchmark.compareTo(BigDecimal.ZERO) <= 0) benchmark = BigDecimal.ONE;

        // 加载设备主数据(避免 N+1)
        List<com.mes.masterdata.domain.entity.EquipmentEntity> eqps = equipmentMapper.selectBatchIds(agg.keySet());
        Map<Long, com.mes.masterdata.domain.entity.EquipmentEntity> eqpMap = new HashMap<>();
        for (com.mes.masterdata.domain.entity.EquipmentEntity e : eqps) {
            eqpMap.put(e.getId(), e);
        }
        // 加载产线名
        Set<Long> lineIds = eqps.stream().map(com.mes.masterdata.domain.entity.EquipmentEntity::getLineId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> lineNameMap = new HashMap<>();
        if (!lineIds.isEmpty()) {
            for (ProductionLineEntity l : productionLineMapper.selectBatchIds(lineIds)) {
                lineNameMap.put(l.getId(), l.getName());
            }
        }

        List<DashboardVO.EquipmentOEEItem> out = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal[]> e : agg.entrySet()) {
            Long eqId = e.getKey();
            DashboardVO.EquipmentOEEItem item = new DashboardVO.EquipmentOEEItem();
            item.setEquipmentId(eqId);
            com.mes.masterdata.domain.entity.EquipmentEntity eqp = eqpMap.get(eqId);
            if (eqp != null) {
                item.setEquipmentCode(eqp.getCode());
                item.setEquipmentName(eqp.getName());
                item.setLineId(eqp.getLineId());
                if (eqp.getLineId() != null) {
                    item.setLineName(lineNameMap.get(eqp.getLineId()));
                }
            } else {
                item.setEquipmentName("设备#" + eqId);
            }
            item.setReportQty(e.getValue()[0]);
            item.setGoodQty(e.getValue()[1]);
            item.setDefectQty(e.getValue()[2]);
            item.setReportCount(counts.getOrDefault(eqId, 0L));
            item.setActiveDays((long) (daySets.getOrDefault(eqId, Collections.emptySet()).size()));

            BigDecimal report = e.getValue()[0];
            BigDecimal quality = report.compareTo(BigDecimal.ZERO) > 0
                    ? e.getValue()[1].multiply(BigDecimal.valueOf(100))
                        .divide(report, 2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(100);
            item.setQualityRate(quality);

            int dayCount = Math.max(1, daySets.getOrDefault(eqId, Collections.emptySet()).size());
            BigDecimal avg = report.divide(BigDecimal.valueOf(dayCount), 4, RoundingMode.HALF_UP);
            BigDecimal util = avg.divide(benchmark, 4, RoundingMode.HALF_UP);
            if (util.compareTo(BigDecimal.ONE) > 0) util = BigDecimal.ONE;
            item.setUtilization(util);

            BigDecimal oee = quality.multiply(util).setScale(2, RoundingMode.HALF_UP);
            item.setOeeScore(oee);
            out.add(item);
        }
        out.sort((a, b) -> b.getOeeScore().compareTo(a.getOeeScore()));
        if (out.size() > 10) return out.subList(0, 10);
        return out;
    }

    /**
     * V3.11 - 单设备 OEE 深钻
     * 把 V3.9 「设备排行」单点拆开,返回:
     *  - 设备基础信息
     *  - 时间窗内日报工趋势(每日 OEE/质量/产量)
     *  - 期间异常 / 不良计数
     *  - 最近 5 条异常
     * 用于设备 OEE 详情页 (EquipmentOEE.vue)
     */
    public DashboardVO.EquipmentOEEDetail getEquipmentOEEDetail(Long equipmentId, int days) {
        int d = Math.max(1, Math.min(90, days));
        LocalDateTime since = LocalDateTime.now().minusDays(d);
        DashboardVO.EquipmentOEEDetail detail = new DashboardVO.EquipmentOEEDetail();
        detail.setDays(d);

        // 1. 设备本体
        EquipmentEntity eqp = equipmentMapper.selectById(equipmentId);
        if (eqp == null) {
            return detail;
        }
        detail.setEquipmentId(eqp.getId());
        detail.setEquipmentCode(eqp.getCode());
        detail.setEquipmentName(eqp.getName());
        detail.setLineId(eqp.getLineId());
        detail.setStatus(eqp.getStatus());
        // V3.11 - EquipmentEntity 用 model/description,无 spec
        detail.setSpec(eqp.getModel() + (eqp.getDescription() != null ? " · " + eqp.getDescription() : ""));
        if (eqp.getLineId() != null) {
            ProductionLineEntity line = productionLineMapper.selectById(eqp.getLineId());
            if (line != null) detail.setLineName(line.getName());
        }

        // 2. 期间报工
        List<ProductionReportEntity> reports = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .eq(ProductionReportEntity::getEquipmentId, equipmentId)
                        .ge(ProductionReportEntity::getReportTime, since));
        BigDecimal totalReport = BigDecimal.ZERO;
        BigDecimal totalGood = BigDecimal.ZERO;
        BigDecimal totalDefect = BigDecimal.ZERO;
        Map<LocalDate, BigDecimal[]> daily = new TreeMap<>();
        Set<LocalDate> activeDays = new TreeSet<>();
        for (ProductionReportEntity r : reports) {
            BigDecimal reportQty = r.getReportQty() == null ? BigDecimal.ZERO : r.getReportQty();
            BigDecimal goodQty = r.getGoodQty() == null ? BigDecimal.ZERO : r.getGoodQty();
            BigDecimal defectQty = r.getDefectQty() == null ? BigDecimal.ZERO : r.getDefectQty();
            totalReport = totalReport.add(reportQty);
            totalGood = totalGood.add(goodQty);
            totalDefect = totalDefect.add(defectQty);
            LocalDate day = r.getReportTime() == null ? LocalDate.now() : r.getReportTime().toLocalDate();
            activeDays.add(day);
            BigDecimal[] stat = daily.computeIfAbsent(day, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            stat[0] = stat[0].add(reportQty);
            stat[1] = stat[1].add(goodQty);
            stat[2] = stat[2].add(defectQty);
        }
        detail.setTotalReportQty(totalReport);
        detail.setTotalGoodQty(totalGood);
        detail.setTotalDefectQty(totalDefect);
        detail.setReportCount((long) reports.size());
        detail.setActiveDays((long) activeDays.size());
        BigDecimal quality = totalReport.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : totalGood.multiply(BigDecimal.valueOf(100)).divide(totalReport, 2, RoundingMode.HALF_UP);
        detail.setQualityRate(quality);
        // V3.11 - 利用率按 activeDays/d 计算,直观表达
        BigDecimal util = activeDays.isEmpty()
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(activeDays.size())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(d), 2, RoundingMode.HALF_UP);
        detail.setUtilization(util);
        detail.setOeeScore(quality.multiply(util).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));

        // 3. 每日趋势
        List<DashboardVO.EquipmentOEETrendPoint> trend = new ArrayList<>();
        for (Map.Entry<LocalDate, BigDecimal[]> e : daily.entrySet()) {
            DashboardVO.EquipmentOEETrendPoint p = new DashboardVO.EquipmentOEETrendPoint();
            p.setDate(e.getKey().toString());
            p.setReportQty(e.getValue()[0]);
            p.setGoodQty(e.getValue()[1]);
            p.setDefectQty(e.getValue()[2]);
            BigDecimal dailyQuality = e.getValue()[0].compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : e.getValue()[1].multiply(BigDecimal.valueOf(100))
                        .divide(e.getValue()[0], 2, RoundingMode.HALF_UP);
            p.setQualityRate(dailyQuality);
            // 趋势 OEE 简化为: 质量 × (当日是否活跃) × 100
            p.setOeeScore(dailyQuality);
            trend.add(p);
        }
        detail.setTrend(trend);

        // 4. 期间异常 / 不良计数
        Long excCount = exceptionRecordMapper.selectCount(
                new LambdaQueryWrapper<ExceptionRecordEntity>()
                        .eq(ExceptionRecordEntity::getEquipmentId, equipmentId)
                        .ge(ExceptionRecordEntity::getReportedTime, since));
        detail.setExceptionCount(excCount);
        Long defectCount = defectMapper.selectCount(
                new LambdaQueryWrapper<QualityDefectEntity>()
                        .eq(QualityDefectEntity::getEquipmentId, equipmentId)
                        .ge(QualityDefectEntity::getCreatedTime, since));
        detail.setDefectCount(defectCount);

        // 5. 最近 5 条异常
        List<ExceptionRecordEntity> recentEx = exceptionRecordMapper.selectList(
                new LambdaQueryWrapper<ExceptionRecordEntity>()
                        .eq(ExceptionRecordEntity::getEquipmentId, equipmentId)
                        .orderByDesc(ExceptionRecordEntity::getReportedTime)
                        .last("LIMIT 5"));
        // 一次性查类型名,避免 N+1
        Set<Long> typeIds = recentEx.stream().map(ExceptionRecordEntity::getExceptionTypeId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> typeNameMap = new HashMap<>();
        if (!typeIds.isEmpty()) {
            exceptionTypeMapper.selectBatchIds(typeIds).forEach(t -> typeNameMap.put(t.getId(), t.getName()));
        }
        List<DashboardVO.EquipmentOEEException> recent = new ArrayList<>();
        for (ExceptionRecordEntity er : recentEx) {
            DashboardVO.EquipmentOEEException e = new DashboardVO.EquipmentOEEException();
            e.setId(er.getId());
            e.setExceptionNo(er.getExceptionNo());
            // V3.11 - 显示当前等级(随升级变化),类型名按 typeId 反查
            e.setLevel(er.getCurrentLevel() != null ? er.getCurrentLevel() : er.getExceptionLevel());
            e.setStatus(er.getStatus());
            e.setCreatedTime(er.getReportedTime());
            e.setTypeName(er.getExceptionTypeId() != null ? typeNameMap.getOrDefault(er.getExceptionTypeId(), "类型#" + er.getExceptionTypeId()) : "—");
            recent.add(e);
        }
        detail.setRecentExceptions(recent);

        // V3.12 - 同比/环比对比:上一窗口 [since-d, since) 的 OEE / 良品率 / 报工数
        LocalDateTime prevStart = since.minusDays(d);
        List<ProductionReportEntity> prevReports = reportMapper.selectList(
                new LambdaQueryWrapper<ProductionReportEntity>()
                        .eq(ProductionReportEntity::getEquipmentId, equipmentId)
                        .ge(ProductionReportEntity::getReportTime, prevStart)
                        .lt(ProductionReportEntity::getReportTime, since));
        if (!prevReports.isEmpty()) {
            BigDecimal pReport = BigDecimal.ZERO;
            BigDecimal pGood = BigDecimal.ZERO;
            for (ProductionReportEntity r : prevReports) {
                pReport = pReport.add(r.getReportQty() == null ? BigDecimal.ZERO : r.getReportQty());
                pGood = pGood.add(r.getGoodQty() == null ? BigDecimal.ZERO : r.getGoodQty());
            }
            BigDecimal prevOee = pReport.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : pGood.multiply(BigDecimal.valueOf(100))
                            .divide(pReport, 2, RoundingMode.HALF_UP);
            BigDecimal prevQual = prevOee;  // 简版 OEE = 良品率
            detail.setPrevOeeScore(prevOee);
            detail.setPrevQualityRate(prevQual);
            detail.setPrevReportCount((long) prevReports.size());
            if (detail.getOeeScore() != null) {
                detail.setOeeDelta(detail.getOeeScore().subtract(prevOee));
            }
            if (detail.getQualityRate() != null) {
                detail.setQualityDelta(detail.getQualityRate().subtract(prevQual));
            }
        } else {
            detail.setPrevOeeScore(BigDecimal.ZERO);
            detail.setPrevQualityRate(BigDecimal.ZERO);
            detail.setPrevReportCount(0L);
            detail.setOeeDelta(BigDecimal.ZERO);
            detail.setQualityDelta(BigDecimal.ZERO);
        }

        return detail;
    }
}