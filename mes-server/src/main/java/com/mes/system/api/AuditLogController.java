package com.mes.system.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mes.system.domain.entity.AuditLogEntity;
import com.mes.common.aspect.AuditLogMapper;
import com.mes.common.exception.BizException;
import com.mes.common.exception.ErrorCode;
import com.mes.common.response.R;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 操作审计日志：查询 / 详情
 * 写日志入口在 AuditLogAspect（@AuditLog 注解），本 Controller 只读不写
 */
@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogMapper auditLogMapper;

    @GetMapping
    @PreAuthorize("hasAuthority('audit:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {

        Page<AuditLogEntity> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<AuditLogEntity> qw = new LambdaQueryWrapper<>();
        qw.eq(StringUtils.hasText(module),   AuditLogEntity::getModule,   module)
          .eq(StringUtils.hasText(action),   AuditLogEntity::getAction,   action)
          .eq(StringUtils.hasText(result),   AuditLogEntity::getResult,   result)
          .like(StringUtils.hasText(username), AuditLogEntity::getUsername, username)
          .and(StringUtils.hasText(keyword), w -> w
                  .like(AuditLogEntity::getBusinessNo, keyword)
                  .or().like(AuditLogEntity::getDetail,    keyword)
                  .or().like(AuditLogEntity::getUsername,  keyword))
          .ge(StringUtils.hasText(startTime), AuditLogEntity::getCreatedTime, startTime)
          .le(StringUtils.hasText(endTime),   AuditLogEntity::getCreatedTime, endTime)
          .orderByDesc(AuditLogEntity::getCreatedTime);

        Page<AuditLogEntity> resultPage = auditLogMapper.selectPage(page, qw);

        List<Map<String, Object>> records = resultPage.getRecords().stream()
                .map(this::toVO)
                .toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", records);
        data.put("total", resultPage.getTotal());
        data.put("pageNo", pageNo);
        data.put("pageSize", pageSize);
        return R.ok(data);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('audit:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        AuditLogEntity e = auditLogMapper.selectById(id);
        if (e == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "审计日志不存在");
        return R.ok(toVO(e));
    }

    /**
     * 审计日志聚合统计（不随分页变化），供列表页 KPI / 快捷筛选 / 模块分布使用
     * 接受与 page 接口相同的筛选条件，返回 todayTotal / successTotal / failTotal / activeOperators / topOperators / moduleDist
     */
    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('audit:view') or hasAuthority('*:*:*')")
    public R<Map<String, Object>> stats(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {

        // 1) 公共筛选 wrapper
        java.util.function.Function<LambdaQueryWrapper<AuditLogEntity>, LambdaQueryWrapper<AuditLogEntity>> apply = qw -> {
            qw.eq(StringUtils.hasText(module),  AuditLogEntity::getModule,    module)
              .eq(StringUtils.hasText(action),  AuditLogEntity::getAction,    action)
              .eq(StringUtils.hasText(result),  AuditLogEntity::getResult,    result)
              .like(StringUtils.hasText(username), AuditLogEntity::getUsername, username)
              .and(StringUtils.hasText(keyword), w -> w
                      .like(AuditLogEntity::getBusinessNo, keyword)
                      .or().like(AuditLogEntity::getDetail,    keyword)
                      .or().like(AuditLogEntity::getUsername,  keyword))
              .ge(StringUtils.hasText(startTime), AuditLogEntity::getCreatedTime, startTime)
              .le(StringUtils.hasText(endTime),   AuditLogEntity::getCreatedTime, endTime);
            return qw;
        };

        // 今日 0 点起
        java.time.LocalDateTime todayStart = java.time.LocalDate.now().atStartOfDay();

        // 2) KPI 4 项（全量基于筛选后）
        long todayTotal   = auditLogMapper.selectCount(apply.apply(new LambdaQueryWrapper<AuditLogEntity>())
                .ge(AuditLogEntity::getCreatedTime, todayStart));
        long successTotal = auditLogMapper.selectCount(apply.apply(new LambdaQueryWrapper<AuditLogEntity>())
                .eq(AuditLogEntity::getResult, "success")
                .ge(AuditLogEntity::getCreatedTime, todayStart));
        long failTotal    = auditLogMapper.selectCount(apply.apply(new LambdaQueryWrapper<AuditLogEntity>())
                .eq(AuditLogEntity::getResult, "fail")
                .ge(AuditLogEntity::getCreatedTime, todayStart));
        // 24h 内活跃操作员（按 username 去重）
        java.time.LocalDateTime h24 = java.time.LocalDateTime.now().minusHours(24);
        LambdaQueryWrapper<AuditLogEntity> activeQw = apply.apply(new LambdaQueryWrapper<AuditLogEntity>())
                .ge(AuditLogEntity::getCreatedTime, h24)
                .select(AuditLogEntity::getUsername);
        java.util.Set<String> activeSet = auditLogMapper.selectList(activeQw).stream()
                .map(AuditLogEntity::getUsername)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        int activeOperatorCount = activeSet.size();

        // 3) TOP5 高频操作员（全量基于筛选后）
        LambdaQueryWrapper<AuditLogEntity> topQw = apply.apply(new LambdaQueryWrapper<AuditLogEntity>());
        topQw.isNotNull(AuditLogEntity::getUsername)
             .ne(AuditLogEntity::getUsername, "")
             .select(AuditLogEntity::getUsername);
        java.util.Map<String, Long> opCount = auditLogMapper.selectList(topQw).stream()
                .filter(e -> e.getUsername() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        AuditLogEntity::getUsername, java.util.stream.Collectors.counting()));
        java.util.List<Map<String, Object>> topOperators = opCount.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(5)
                .map(en -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", en.getKey());
                    m.put("count", en.getValue());
                    return m;
                })
                .toList();

        // 4) 模块分布（全量基于筛选后）
        LambdaQueryWrapper<AuditLogEntity> modQw = apply.apply(new LambdaQueryWrapper<AuditLogEntity>());
        modQw.isNotNull(AuditLogEntity::getModule).select(AuditLogEntity::getModule);
        java.util.Map<String, Long> modCount = auditLogMapper.selectList(modQw).stream()
                .filter(e -> e.getModule() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        AuditLogEntity::getModule, java.util.stream.Collectors.counting()));
        java.util.List<Map<String, Object>> moduleDist = modCount.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(en -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("module", en.getKey());
                    m.put("count", en.getValue());
                    return m;
                })
                .toList();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("todayTotal",      todayTotal);
        data.put("successTotal",    successTotal);
        data.put("failTotal",       failTotal);
        data.put("activeOperators", activeOperatorCount);
        data.put("topOperators",    topOperators);
        data.put("moduleDist",      moduleDist);
        return R.ok(data);
    }

    /** 实体 → 前端 VO 映射 */
    private Map<String, Object> toVO(AuditLogEntity e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("module",       e.getModule());
        m.put("action",       e.getAction());
        m.put("targetType",   e.getBusinessType());
        m.put("targetId",     e.getBusinessId());
        m.put("targetNo",     e.getBusinessNo());
        m.put("operatorId",   e.getUserId());
        m.put("operatorName", e.getUsername());
        m.put("ip",           e.getIpAddress());
        m.put("costMs",       0);
        m.put("status",       "success".equalsIgnoreCase(e.getResult()) ? "SUCCESS" : "FAIL");
        m.put("errorMsg",     e.getErrorMessage());
        m.put("detail",       e.getDetail());
        m.put("createdTime",  e.getCreatedTime());
        m.put("userAgent",    e.getUserAgent());
        m.put("tenantId",     e.getTenantId());
        return m;
    }
}
